package dev.paritylens.studio.i18n

import dev.paritylens.core.DiffKind
import dev.paritylens.core.Difference
import dev.paritylens.core.HAlign
import dev.paritylens.core.Platform
import dev.paritylens.core.Severity
import kotlin.math.abs

object EnglishStrings : Strings {
    override val language = Language.EN

    override val badgeStudio = "Studio"
    override val badgeWebViewer = "Web viewer"
    override val badgeWebViewerOffline = "Web viewer · offline"
    override val sideBySide = "Side by side"
    override val overlay = "Overlay"
    override val captureAll = "Capture all"
    override val offline = "offline"
    override val languageMenu = "Language"

    override val waitingForDevices = "Waiting for devices…"
    override fun lookingForHost(host: String) = "Looking for the Studio host at $host…"
    override val emptyHint = "Run an app that wraps its UI in ParityProbe { … }."
    override val demoLabel = "The demo:"
    override val probesConnectTo = "Probes connect to"

    override val screensHeader = "SCREENS"
    override val noCapturesYet = "No captures yet. Press Capture all."
    override val oneSideOnly = "one side"
    override val matches = "match"

    override val noScreen = "No screen"
    override val parityScore = "Parity score"
    override val onlyOneDevice = "Only one device has captured this screen. Open it on another device, or press Capture all."
    override val noScreenshot = "No screenshot (layout only)"
    override val overlayOpacity = "B opacity"
    override fun notRendered(tag: String) = "$tag — not rendered"
    override fun screenshotOf(screen: String, device: String) = "Screenshot of $screen on $device"

    override val differences = "Differences"
    override fun foundAndMatching(found: Int, matching: Int) = "$found found · $matching match"
    override val pickTwoDevices = "Pick two devices that both captured this screen."
    override val noDifferences = "No differences. Every tagged element lines up on both platforms."
    override val copyJsonReport = "Copy JSON report"
    override fun explainTitle(number: Int) = "Explain #$number"
    override fun asking(model: String) = "Asking $model…"
    override val askAi = "Ask AI"
    override val askAgain = "Ask again"
    override val aiFailed = "The AI request failed."
    override val aiKeyHint = "Set ANTHROPIC_API_KEY before starting Studio to get AI explanations."

    override fun platform(platform: Platform) = when (platform) {
        Platform.ANDROID -> "Android"
        Platform.IOS -> "iOS"
        Platform.DESKTOP -> "Desktop"
        Platform.WEB -> "Web"
    }

    override fun kind(kind: DiffKind) = when (kind) {
        DiffKind.MISSING -> "missing"
        DiffKind.ORDER -> "order"
        DiffKind.OFFSET -> "offset"
        DiffKind.SIZE -> "size"
        DiffKind.TEXT_WRAP -> "text wrap"
        DiffKind.ALIGNMENT -> "alignment"
    }

    override fun severity(severity: Severity) = when (severity) {
        Severity.MAJOR -> "major"
        Severity.MINOR -> "minor"
    }

    override fun alignment(align: HAlign) = when (align) {
        HAlign.START -> "to the start"
        HAlign.CENTER -> "centered"
        HAlign.END -> "to the end"
        HAlign.STRETCH -> "full width"
    }

    override fun hint(kind: DiffKind) = when (kind) {
        DiffKind.MISSING ->
            "Something skips this composable on one target. Look for an expect/actual value, a platform check " +
                "or a window-size branch that hides it, or a resource missing in that source set."
        DiffKind.ORDER ->
            "The layout itself differs. A common cause is a Row on large windows and a Column on phones, " +
                "or a platform branch that emits children in another order."
        DiffKind.OFFSET ->
            "The spacing above this element differs. Check for a Spacer or padding in a platform source set, " +
                "insets applied on one target only, or minimum touch targets. Prefer Arrangement.spacedBy(...) in commonMain."
        DiffKind.SIZE ->
            "The element measures differently. Fixed sizes, platform default fonts and line heights, and " +
                "minimum touch targets are the usual suspects."
        DiffKind.TEXT_WRAP ->
            "The text has a different amount of room. That is often fine on a narrow phone, but decide on " +
                "purpose: set maxLines and overflow, shorten the copy, or scale the font with the width."
        DiffKind.ALIGNMENT ->
            "Horizontal alignment differs. Check horizontalAlignment, contentAlignment, Modifier.align and " +
                "fillMaxWidth for platform-specific values."
    }

    override fun describe(difference: Difference, baseline: String, other: String): String = with(difference) {
        when (kind) {
            DiffKind.MISSING ->
                if (presentOnBaseline != false) "Missing on $other (only on $baseline)." else "Missing on $baseline (only on $other)."
            DiffKind.ORDER -> "Appears above `$relativeTo` on $other but below it on $baseline."
            DiffKind.OFFSET -> {
                val direction = if (delta() > 0) "lower" else "higher"
                val from = relativeTo?.let { "`$it`" } ?: "the top of the content"
                "Sits ${dp(abs(delta()))} dp $direction on $other, measured from $from " +
                    "(gap ${dp(baselineValue)} dp on $baseline vs ${dp(otherValue)} dp on $other)."
            }
            DiffKind.TEXT_WRAP -> {
                val (a, b) = lines()
                "Wraps to ${lines(a)} on $baseline and ${lines(b)} on $other."
            }
            DiffKind.SIZE ->
                "${if (isHeight()) "Height" else "Width"} is ${dp(baselineValue)} dp on $baseline vs ${dp(otherValue)} dp on $other."
            DiffKind.ALIGNMENT ->
                "Aligned ${alignment(baselineAlign ?: HAlign.START)} on $baseline but ${alignment(otherAlign ?: HAlign.START)} on $other."
        }
    }

    private fun lines(n: Int) = if (n == 1) "1 line" else "$n lines"
}
