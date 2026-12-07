package dev.paritylens.core

/** Canned advice per [DiffKind], used when no AI key is configured. */
object Hints {

    fun forDifference(difference: Difference): String = when (difference.kind) {
        DiffKind.MISSING ->
            "Something skips this composable on one target. Look for an `expect`/`actual` value, a " +
                "platform check or a window-size branch that hides it, or a resource that is missing in " +
                "that source set so the element measures to zero."

        DiffKind.ORDER ->
            "The layout itself differs. A common cause is choosing a Row on large windows and a Column " +
                "on phones, or a platform branch that emits children in another order."

        DiffKind.OFFSET ->
            "The spacing above this element differs. Check for a Spacer or padding defined in a " +
                "platform source set, insets (status or navigation bars) applied on one target only, or " +
                "Material's minimum touch target on Android. Prefer `Arrangement.spacedBy(...)` in commonMain."

        DiffKind.SIZE ->
            "The element measures differently. Fixed sizes, platform default fonts and line heights, " +
                "and minimum touch targets are the usual suspects. Compare the modifiers on each target."

        DiffKind.TEXT_WRAP ->
            "The text has a different amount of room. That is often expected on a narrow phone, but " +
                "decide on purpose: set `maxLines` and `overflow`, shorten the copy, or scale the font " +
                "with the available width."

        DiffKind.ALIGNMENT ->
            "Horizontal alignment differs. Check `horizontalAlignment`, `contentAlignment`, `Modifier.align` " +
                "and `fillMaxWidth` for platform-specific values."
    }

    fun promptFor(report: DiffReport, focus: Difference? = null, answerLanguage: String = "English"): String = buildString {
        appendLine("You are helping a Kotlin Multiplatform developer fix UI differences between platforms.")
        appendLine("The app uses Compose Multiplatform. ParityLens compared the screen \"${report.screen}\"")
        appendLine("on ${report.baseline.label} (baseline) and ${report.other.label}. Measurements are in dp.")
        appendLine()
        appendLine("Differences:")
        report.differences.forEachIndexed { i, d ->
            val marker = if (d == focus) "  <-- focus" else ""
            appendLine("${i + 1}. [${d.kind} · ${d.severity}] `${d.tag}`: ${d.message}$marker")
        }
        appendLine()
        appendLine("Elements that match: ${report.matchingTags.joinToString().ifEmpty { "none" }}.")
        appendLine()
        if (focus != null) {
            appendLine("Explain the most likely cause of the focused difference and how to fix it in shared code.")
        } else {
            appendLine("Explain the most likely cause of each difference and how to fix it in shared code.")
        }
        appendLine("Be concise: at most 120 words, and include one short Kotlin snippet when it helps.")
        appendLine("Answer in $answerLanguage.")
    }
}
