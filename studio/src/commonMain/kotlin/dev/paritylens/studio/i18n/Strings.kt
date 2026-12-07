package dev.paritylens.studio.i18n

import dev.paritylens.core.DiffKind
import dev.paritylens.core.Difference
import dev.paritylens.core.DiffEngine
import dev.paritylens.core.HAlign
import dev.paritylens.core.Measure
import dev.paritylens.core.Platform
import dev.paritylens.core.Severity

enum class Language(val code: String, val englishName: String) {
    EN("en", "English"),
    ES("es", "Spanish"),
    PL("pl", "Polish");

    val strings: Strings
        get() = when (this) {
            EN -> EnglishStrings
            ES -> SpanishStrings
            PL -> PolishStrings
        }

    companion object {
        val Default = EN

        fun fromCode(code: String?): Language? {
            val prefix = code?.trim()?.take(2)?.lowercase() ?: return null
            return entries.firstOrNull { it.code == prefix }
        }
    }
}

/** One implementation per [Language]. */
interface Strings {
    val language: Language

    // Top bar
    val badgeStudio: String
    val badgeWebViewer: String
    val badgeWebViewerOffline: String
    val sideBySide: String
    val overlay: String
    val captureAll: String
    val offline: String
    val languageMenu: String

    // Empty state
    val waitingForDevices: String
    fun lookingForHost(host: String): String
    val emptyHint: String
    val demoLabel: String
    val probesConnectTo: String

    // Screen list
    val screensHeader: String
    val noCapturesYet: String
    val oneSideOnly: String
    val matches: String

    // Comparison
    val noScreen: String
    val parityScore: String
    val onlyOneDevice: String
    val noScreenshot: String
    val overlayOpacity: String
    fun notRendered(tag: String): String
    fun screenshotOf(screen: String, device: String): String

    // Differences panel
    val differences: String
    fun foundAndMatching(found: Int, matching: Int): String
    val pickTwoDevices: String
    val noDifferences: String
    val copyJsonReport: String
    fun explainTitle(number: Int): String
    fun asking(model: String): String
    val askAi: String
    val askAgain: String
    val aiFailed: String
    val aiKeyHint: String

    // Vocabulary
    fun platform(platform: Platform): String
    fun kind(kind: DiffKind): String
    fun severity(severity: Severity): String
    fun alignment(align: HAlign): String
    fun hint(kind: DiffKind): String

    /** [baseline] and [other] are already-translated platform names. */
    fun describe(difference: Difference, baseline: String, other: String): String
}

internal fun dp(value: Float?): String = DiffEngine.fmt(value ?: 0f)

internal fun Difference.delta(): Float = (otherValue ?: 0f) - (baselineValue ?: 0f)

internal fun Difference.lines(): Pair<Int, Int> = (baselineValue ?: 0f).toInt() to (otherValue ?: 0f).toInt()

internal fun Difference.isHeight(): Boolean = measure != Measure.WIDTH
