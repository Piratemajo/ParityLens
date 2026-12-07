package dev.paritylens.probe

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import dev.paritylens.core.Bounds
import dev.paritylens.core.NodeSnapshot

/** Layout coordinates of the tagged nodes under one [ParityProbe]. UI thread only. */
class ParityRegistry internal constructor() {
    internal var root: LayoutCoordinates? = null
    private val nodes = LinkedHashMap<String, LayoutCoordinates>()
    private val lineCounts = HashMap<String, Int>()

    internal fun update(tag: String, coordinates: LayoutCoordinates) {
        nodes[tag] = coordinates
    }

    internal fun remove(tag: String, coordinates: LayoutCoordinates?) {
        if (coordinates == null || nodes[tag] === coordinates) {
            nodes.remove(tag)
            lineCounts.remove(tag)
        }
    }

    internal fun setLineCount(tag: String, lines: Int) {
        lineCounts[tag] = lines
    }

    internal fun rootSizeDp(density: Density): Pair<Float, Float>? {
        val r = root?.takeIf { it.isAttached } ?: return null
        return with(density) { r.size.width.toDp().value to r.size.height.toDp().value }
    }

    internal fun snapshotNodes(density: Density): List<NodeSnapshot> {
        val r = root?.takeIf { it.isAttached } ?: return emptyList()
        return nodes.mapNotNull { (tag, coordinates) ->
            if (!coordinates.isAttached) return@mapNotNull null
            val rect = r.localBoundingBoxOf(coordinates, clipBounds = false)
            with(density) {
                NodeSnapshot(
                    tag = tag,
                    bounds = Bounds(
                        x = rect.left.toDp().value,
                        y = rect.top.toDp().value,
                        width = rect.width.toDp().value,
                        height = rect.height.toDp().value,
                    ),
                    lineCount = lineCounts[tag],
                )
            }
        }
    }
}

val LocalParityRegistry = staticCompositionLocalOf<ParityRegistry?> { null }
