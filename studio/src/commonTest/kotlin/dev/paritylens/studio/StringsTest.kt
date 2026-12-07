package dev.paritylens.studio

import dev.paritylens.core.Bounds
import dev.paritylens.core.DeviceInfo
import dev.paritylens.core.DiffEngine
import dev.paritylens.core.DiffKind
import dev.paritylens.core.Difference
import dev.paritylens.core.HAlign
import dev.paritylens.core.Measure
import dev.paritylens.core.NodeSnapshot
import dev.paritylens.core.Platform
import dev.paritylens.core.ScreenSnapshot
import dev.paritylens.core.Severity
import dev.paritylens.studio.i18n.EnglishStrings
import dev.paritylens.studio.i18n.Language
import dev.paritylens.studio.i18n.PolishStrings
import dev.paritylens.studio.i18n.SpanishStrings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StringsTest {

    private val samples = listOf(
        Difference("promo", DiffKind.MISSING, Severity.MAJOR, "", presentOnBaseline = true),
        Difference("body", DiffKind.ORDER, Severity.MAJOR, "", relativeTo = "header"),
        Difference("button", DiffKind.OFFSET, Severity.MAJOR, "", baselineValue = 16f, otherValue = 28f, relativeTo = "password"),
        Difference("title", DiffKind.TEXT_WRAP, Severity.MAJOR, "", baselineValue = 1f, otherValue = 2f),
        Difference("card", DiffKind.SIZE, Severity.MINOR, "", baselineValue = 48f, otherValue = 56f, measure = Measure.HEIGHT),
        Difference("link", DiffKind.ALIGNMENT, Severity.MINOR, "", baselineAlign = HAlign.CENTER, otherAlign = HAlign.END),
    )

    @Test
    fun everyLanguageDescribesEveryKindWithTheNumbers() {
        for (language in Language.entries) {
            val s = language.strings
            assertEquals(language, s.language)
            for (d in samples) {
                val text = s.describe(d, s.platform(Platform.DESKTOP), s.platform(Platform.ANDROID))
                assertTrue(text.isNotBlank() && text.last() == '.', "$language/${d.kind}: $text")
                assertTrue(s.hint(d.kind).isNotBlank())
                assertTrue(s.kind(d.kind).isNotBlank())
            }
            val offset = s.describe(samples[2], "A", "B")
            assertTrue("12 dp" in offset && "`password`" in offset, "$language: $offset")
        }
    }

    @Test
    fun englishMatchesTheEngineForTheDemoBug() {
        val text = EnglishStrings.describe(samples[2], "Desktop", "Android")
        assertEquals("Sits 12 dp lower on Android, measured from `password` (gap 16 dp on Desktop vs 28 dp on Android).", text)
    }

    @Test
    fun translationsReadNaturally() {
        assertEquals("Ocupa 1 línea en Escritorio y 2 líneas en Android.", SpanishStrings.describe(samples[3], "Escritorio", "Android"))
        assertEquals(
            "Zajmuje 1 linię na platformie Desktop i 2 linie na platformie Android.",
            PolishStrings.describe(samples[3], "Desktop", "Android"),
        )
        assertEquals("Falta en Android (solo está en Escritorio).", SpanishStrings.describe(samples[0], "Escritorio", "Android"))
    }

    @Test
    fun polishPluralsFollowTheRules() {
        fun wrap(lines: Int) = PolishStrings.describe(samples[3].copy(baselineValue = 1f, otherValue = lines.toFloat()), "A", "B")
        assertTrue("2 linie" in wrap(2))
        assertTrue("5 linii" in wrap(5))
        assertTrue("12 linii" in wrap(12))
        assertTrue("22 linie" in wrap(22))
    }

    @Test
    fun languageCodes() {
        assertEquals(Language.PL, Language.fromCode("pl-PL"))
        assertEquals(Language.ES, Language.fromCode("ES"))
        assertNull(Language.fromCode("fr"))
        assertNull(Language.fromCode(null))
        assertEquals(Language.EN, Language.Default)
    }

    @Test
    fun describesWhatTheEngineReallyProduces() {
        val desktop = DeviceInfo("d", Platform.DESKTOP, "Mac")
        val android = DeviceInfo("a", Platform.ANDROID, "Pixel")
        fun snap(device: DeviceInfo, link: Float) = ScreenSnapshot(
            "Login", device, 400f, 800f,
            listOf(NodeSnapshot("field", Bounds(0f, 0f, 400f, 48f)), NodeSnapshot("link", Bounds(link, 60f, 100f, 20f))),
            capturedAtMillis = 0,
        )
        val report = DiffEngine.compare(snap(desktop, 150f), snap(android, 300f))
        val alignment = report.differences.single { it.kind == DiffKind.ALIGNMENT }
        assertEquals(
            "Alineado al centro en Escritorio, pero al final en Android.",
            SpanishStrings.describe(alignment, SpanishStrings.platform(Platform.DESKTOP), SpanishStrings.platform(Platform.ANDROID)),
        )
    }
}
