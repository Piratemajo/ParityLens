package dev.paritylens.core

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.roundToInt

@Serializable
enum class DiffKind {
    MISSING,

    ORDER,

    /** Gap to the nearest node above differs. */
    OFFSET,

    SIZE,

    TEXT_WRAP,

    ALIGNMENT,
}

@Serializable
enum class Severity { MAJOR, MINOR }

@Serializable
enum class HAlign { START, CENTER, END, STRETCH }

@Serializable
enum class Measure { WIDTH, HEIGHT }

@Serializable
data class Difference(
    val tag: String,
    val kind: DiffKind,
    val severity: Severity,
    val message: String,
    /** dp, or line count for [DiffKind.TEXT_WRAP]. */
    val baselineValue: Float? = null,
    val otherValue: Float? = null,
    /** Anchor node for OFFSET and ORDER. */
    val relativeTo: String? = null,
    /** MISSING only. */
    val presentOnBaseline: Boolean? = null,
    /** SIZE only. */
    val measure: Measure? = null,
    /** ALIGNMENT only. */
    val baselineAlign: HAlign? = null,
    val otherAlign: HAlign? = null,
)

@Serializable
data class DiffReport(
    val screen: String,
    val baseline: DeviceInfo,
    val other: DeviceInfo,
    val differences: List<Difference>,
    val matchingTags: List<String>,
    /** Share of tags that match, 0..1. */
    val parityScore: Float,
) {
    val parityPercent: Int get() = (parityScore * 100).roundToInt()
    fun differencesFor(tag: String): List<Difference> = differences.filter { it.tag == tag }
}

data class DiffOptions(
    /** Anything at or below this is noise (rounding, font hinting). */
    val toleranceDp: Float = 4f,
    val majorThresholdDp: Float = 12f,
    /** Nodes at least this wide, relative to the frame, count as full width. */
    val stretchRatio: Float = 0.75f,
)

/**
 * Compares one screen across two devices.
 *
 * Pixel diffs don't work across screen sizes and densities, so this looks at how tagged nodes
 * relate to each other instead: presence, vertical order, gap to the node above, size and
 * horizontal alignment.
 */
object DiffEngine {

    fun compare(
        baseline: ScreenSnapshot,
        other: ScreenSnapshot,
        options: DiffOptions = DiffOptions(),
    ): DiffReport {
        val a = baseline.nodes.associateBy { it.tag }
        val b = other.nodes.associateBy { it.tag }
        val aName = baseline.device.platform.displayName
        val bName = other.device.platform.displayName
        val differences = mutableListOf<Difference>()

        for (tag in a.keys - b.keys) {
            differences += Difference(tag, DiffKind.MISSING, Severity.MAJOR, "Missing on $bName (only on $aName).", presentOnBaseline = true)
        }
        for (tag in b.keys - a.keys) {
            differences += Difference(tag, DiffKind.MISSING, Severity.MAJOR, "Missing on $aName (only on $bName).", presentOnBaseline = false)
        }

        // Baseline reading order.
        val common = baseline.nodes
            .filter { it.tag in b }
            .sortedWith(compareBy<NodeSnapshot>({ it.bounds.y }, { it.bounds.x }))

        for (i in 1 until common.size) {
            val above = common[i - 1]
            val below = common[i]
            if (!isStackedBelow(above.bounds, below.bounds, options)) continue
            val otherAbove = b.getValue(above.tag).bounds
            val otherBelow = b.getValue(below.tag).bounds
            if (otherBelow.bottom <= otherAbove.y + options.toleranceDp) {
                differences += Difference(
                    tag = below.tag,
                    kind = DiffKind.ORDER,
                    severity = Severity.MAJOR,
                    message = "Appears above `${above.tag}` on $bName but below it on $aName.",
                    relativeTo = above.tag,
                )
            }
        }

        val orderBroken = differences.filter { it.kind == DiffKind.ORDER }.map { it.tag }.toSet()

        // Measure against the content frame, not the window. Otherwise a centred max-width
        // column on desktop never matches a full-width phone layout.
        val frameA = frameOf(common, baseline.rootWidth, baseline.rootHeight)
        val frameB = frameOf(common.map { b.getValue(it.tag) }, other.rootWidth, other.rootHeight)

        for ((index, nodeA) in common.withIndex()) {
            val nodeB = b.getValue(nodeA.tag)
            val tag = nodeA.tag

            if (tag !in orderBroken) {
                val anchor = common.subList(0, index).lastOrNull { isStackedBelow(it.bounds, nodeA.bounds, options) }
                val gapA = nodeA.bounds.y - (anchor?.bounds?.bottom ?: frameA.y)
                val gapB = nodeB.bounds.y - (anchor?.let { b.getValue(it.tag).bounds.bottom } ?: frameB.y)
                val delta = gapB - gapA
                if (abs(delta) > options.toleranceDp) {
                    val direction = if (delta > 0) "lower" else "higher"
                    val reference = anchor?.let { "`${it.tag}`" } ?: "the top of the screen"
                    differences += Difference(
                        tag = tag,
                        kind = DiffKind.OFFSET,
                        severity = severityFor(delta, options),
                        message = "Sits ${fmt(abs(delta))} dp $direction on $bName, measured from $reference " +
                            "(gap ${fmt(gapA)} dp on $aName vs ${fmt(gapB)} dp on $bName).",
                        baselineValue = gapA,
                        otherValue = gapB,
                        relativeTo = anchor?.tag,
                    )
                }
            }

            val linesA = nodeA.lineCount
            val linesB = nodeB.lineCount
            val heightDelta = nodeB.bounds.height - nodeA.bounds.height
            if (linesA != null && linesB != null && linesA != linesB) {
                differences += Difference(
                    tag = tag,
                    kind = DiffKind.TEXT_WRAP,
                    severity = Severity.MAJOR,
                    message = "Wraps to ${lines(linesA)} on $aName and ${lines(linesB)} on $bName.",
                    baselineValue = linesA.toFloat(),
                    otherValue = linesB.toFloat(),
                )
            } else if (abs(heightDelta) > options.toleranceDp) {
                differences += Difference(
                    tag = tag,
                    kind = DiffKind.SIZE,
                    severity = severityFor(heightDelta, options),
                    message = "Height is ${fmt(nodeA.bounds.height)} dp on $aName vs ${fmt(nodeB.bounds.height)} dp on $bName.",
                    baselineValue = nodeA.bounds.height,
                    otherValue = nodeB.bounds.height,
                    measure = Measure.HEIGHT,
                )
            }

            val alignA = alignmentOf(nodeA.bounds, frameA, options)
            val alignB = alignmentOf(nodeB.bounds, frameB, options)
            // Full-width nodes track the window width, so their widths say nothing.
            if (alignA != HAlign.STRETCH && alignB != HAlign.STRETCH) {
                val widthDelta = nodeB.bounds.width - nodeA.bounds.width
                if (abs(widthDelta) > options.toleranceDp && differences.none { it.tag == tag && it.kind == DiffKind.TEXT_WRAP }) {
                    differences += Difference(
                        tag = tag,
                        kind = DiffKind.SIZE,
                        severity = severityFor(widthDelta, options),
                        message = "Width is ${fmt(nodeA.bounds.width)} dp on $aName vs ${fmt(nodeB.bounds.width)} dp on $bName.",
                        baselineValue = nodeA.bounds.width,
                        otherValue = nodeB.bounds.width,
                        measure = Measure.WIDTH,
                    )
                }
            }

            if (alignA != alignB) {
                differences += Difference(
                    tag = tag,
                    kind = DiffKind.ALIGNMENT,
                    severity = Severity.MINOR,
                    message = "Aligned ${alignA.name.lowercase()} on $aName but ${alignB.name.lowercase()} on $bName.",
                    baselineAlign = alignA,
                    otherAlign = alignB,
                )
            }
        }

        val differentTags = differences.map { it.tag }.toSet()
        val allTags = a.keys + b.keys
        val matching = common.map { it.tag }.filter { it !in differentTags }
        val score = if (allTags.isEmpty()) 1f else matching.size.toFloat() / allTags.size

        return DiffReport(
            screen = baseline.screen,
            baseline = baseline.device,
            other = other.device,
            differences = differences.sortedWith(
                compareBy<Difference>({ it.severity.ordinal }, { a[it.tag]?.bounds?.y ?: b[it.tag]?.bounds?.y ?: 0f }),
            ),
            matchingTags = matching,
            parityScore = score,
        )
    }

    fun alignmentOf(bounds: Bounds, rootWidth: Float, options: DiffOptions = DiffOptions()): HAlign =
        alignmentOf(bounds, Bounds(0f, 0f, rootWidth, 0f), options)

    fun alignmentOf(bounds: Bounds, frame: Bounds, options: DiffOptions = DiffOptions()): HAlign {
        if (frame.width <= 0f) return HAlign.START
        if (bounds.width >= frame.width * options.stretchRatio) return HAlign.STRETCH
        val left = bounds.x - frame.x
        val right = frame.right - bounds.right
        return when {
            abs(left - right) <= maxOf(options.toleranceDp * 2, frame.width * 0.04f) -> HAlign.CENTER
            left < right -> HAlign.START
            else -> HAlign.END
        }
    }

    private fun frameOf(nodes: List<NodeSnapshot>, rootWidth: Float, rootHeight: Float): Bounds {
        if (nodes.size < 2) return Bounds(0f, 0f, rootWidth, rootHeight)
        val left = nodes.minOf { it.bounds.x }
        val top = nodes.minOf { it.bounds.y }
        val right = nodes.maxOf { it.bounds.right }
        val bottom = nodes.maxOf { it.bounds.bottom }
        return Bounds(left, top, right - left, bottom - top)
    }

    private fun isStackedBelow(above: Bounds, below: Bounds, options: DiffOptions): Boolean =
        below.y >= above.bottom - options.toleranceDp

    private fun severityFor(delta: Float, options: DiffOptions): Severity =
        if (abs(delta) >= options.majorThresholdDp) Severity.MAJOR else Severity.MINOR

    private fun lines(n: Int) = if (n == 1) "1 line" else "$n lines"

    /** At most one decimal: 12, 12.5. */
    fun fmt(value: Float): String {
        val tenths = (value * 10).roundToInt()
        return if (tenths % 10 == 0) (tenths / 10).toString() else "${tenths / 10}.${abs(tenths % 10)}"
    }
}
