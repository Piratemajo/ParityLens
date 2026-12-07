package dev.paritylens.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DiffEngineTest {

    private val desktop = DeviceInfo("d1", Platform.DESKTOP, "MacBook")
    private val android = DeviceInfo("a1", Platform.ANDROID, "Pixel 8")

    private fun snapshot(device: DeviceInfo, width: Float, vararg nodes: NodeSnapshot) =
        ScreenSnapshot("Login", device, width, 800f, nodes.toList(), capturedAtMillis = 0)

    private fun node(tag: String, x: Float, y: Float, w: Float, h: Float, lines: Int? = null) =
        NodeSnapshot(tag, Bounds(x, y, w, h), lines)

    private val desktopLogin = snapshot(
        desktop, 520f,
        node("title", 32f, 40f, 456f, 34f, lines = 1),
        node("email_field", 32f, 120f, 456f, 48f),
        node("password_field", 32f, 184f, 456f, 48f),
        node("login_button", 32f, 248f, 456f, 52f),
        node("forgot_link", 200f, 316f, 120f, 20f),
    )

    private val androidLogin = snapshot(
        android, 360f,
        node("title", 28f, 40f, 304f, 68f, lines = 2),
        node("email_field", 28f, 154f, 304f, 48f),
        node("password_field", 28f, 218f, 304f, 48f),
        node("login_button", 28f, 294f, 304f, 52f),
        node("forgot_link", 120f, 362f, 120f, 20f),
        node("promo_banner", 28f, 700f, 304f, 60f),
    )

    @Test
    fun identicalScreensHaveFullParity() {
        val report = DiffEngine.compare(desktopLogin, desktopLogin.copy(device = android))
        assertTrue(report.differences.isEmpty(), "Expected no differences, got ${report.differences}")
        assertEquals(1f, report.parityScore)
    }

    @Test
    fun findsTheThreeDemoBugs() {
        val report = DiffEngine.compare(desktopLogin, androidLogin)
        val byTag = report.differences.associateBy { it.tag }

        assertEquals(setOf("promo_banner", "title", "login_button"), byTag.keys)
        assertEquals(DiffKind.MISSING, byTag.getValue("promo_banner").kind)
        assertEquals(DiffKind.TEXT_WRAP, byTag.getValue("title").kind)

        val offset = byTag.getValue("login_button")
        assertEquals(DiffKind.OFFSET, offset.kind)
        assertEquals("password_field", offset.relativeTo)
        assertEquals(16f, offset.baselineValue)
        assertEquals(28f, offset.otherValue)
        assertEquals(Severity.MAJOR, offset.severity)
        assertTrue("12 dp lower" in offset.message, offset.message)

        // Wrapping pushes everything down, but relative gaps don't change.
        assertEquals(listOf("email_field", "password_field", "forgot_link"), report.matchingTags)
        assertEquals(50, report.parityPercent)
    }

    @Test
    fun differentScreenWidthsAloneAreNotDifferences() {
        val narrow = snapshot(android, 360f, node("button", 16f, 100f, 328f, 48f), node("chip", 140f, 160f, 80f, 32f))
        val wide = snapshot(desktop, 1200f, node("button", 16f, 100f, 1168f, 48f), node("chip", 560f, 160f, 80f, 32f))
        val report = DiffEngine.compare(narrow, wide)
        assertTrue(report.differences.isEmpty(), report.differences.toString())
    }

    @Test
    fun centredDesktopColumnMatchesFullWidthPhone() {
        val wide = snapshot(
            desktop, 1000f,
            node("title", 268f, 60f, 464f, 34f), node("button", 268f, 110f, 464f, 52f), node("link", 440f, 178f, 120f, 20f),
        )
        val phone = snapshot(
            android, 360f,
            node("title", 28f, 24f, 304f, 34f), node("button", 28f, 74f, 304f, 52f), node("link", 120f, 142f, 120f, 20f),
        )
        assertTrue(DiffEngine.compare(wide, phone).differences.isEmpty())
    }

    @Test
    fun smallDifferencesUnderToleranceAreIgnored() {
        val a = snapshot(desktop, 400f, node("a", 0f, 0f, 400f, 40f), node("b", 0f, 50f, 400f, 40f))
        val b = snapshot(android, 400f, node("a", 0f, 0f, 400f, 42f), node("b", 0f, 55f, 400f, 41f))
        assertTrue(DiffEngine.compare(a, b).differences.isEmpty())
    }

    @Test
    fun detectsAlignmentChange() {
        val a = snapshot(desktop, 400f, node("link", 150f, 10f, 100f, 20f))
        val b = snapshot(android, 400f, node("link", 290f, 10f, 100f, 20f))
        val diff = DiffEngine.compare(a, b).differences.single()
        assertEquals(DiffKind.ALIGNMENT, diff.kind)
        assertTrue("center" in diff.message && "end" in diff.message, diff.message)
    }

    @Test
    fun detectsOrderSwap() {
        val a = snapshot(desktop, 400f, node("header", 0f, 0f, 400f, 40f), node("body", 0f, 60f, 400f, 200f))
        val b = snapshot(android, 400f, node("body", 0f, 0f, 400f, 200f), node("header", 0f, 220f, 400f, 40f))
        val order = DiffEngine.compare(a, b).differences.single { it.kind == DiffKind.ORDER }
        assertEquals("body", order.tag)
        assertEquals("header", order.relativeTo)
    }

    @Test
    fun alignmentClassification() {
        assertEquals(HAlign.STRETCH, DiffEngine.alignmentOf(Bounds(0f, 0f, 380f, 10f), 400f))
        assertEquals(HAlign.CENTER, DiffEngine.alignmentOf(Bounds(150f, 0f, 100f, 10f), 400f))
        assertEquals(HAlign.START, DiffEngine.alignmentOf(Bounds(16f, 0f, 100f, 10f), 400f))
        assertEquals(HAlign.END, DiffEngine.alignmentOf(Bounds(284f, 0f, 100f, 10f), 400f))
    }

    @Test
    fun formatsNumbers() {
        assertEquals("12", DiffEngine.fmt(12f))
        assertEquals("12.5", DiffEngine.fmt(12.49f))
        assertEquals("0.3", DiffEngine.fmt(0.3f))
    }
}
