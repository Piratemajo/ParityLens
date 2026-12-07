package dev.paritylens.server

import dev.paritylens.core.Bounds
import dev.paritylens.core.DeviceInfo
import dev.paritylens.core.DiffKind
import dev.paritylens.core.NodeSnapshot
import dev.paritylens.core.Platform
import dev.paritylens.core.ScreenSnapshot
import dev.paritylens.core.StudioMessage
import dev.paritylens.core.toBase64
import kotlinx.coroutines.channels.Channel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertContentEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StudioStateTest {

    private val android = DeviceInfo("a", Platform.ANDROID, "Pixel")
    private val desktop = DeviceInfo("d", Platform.DESKTOP, "Mac")

    private fun snapshot(device: DeviceInfo, screen: String = "Login", buttonY: Float = 100f) = ScreenSnapshot(
        screen = screen,
        device = device,
        rootWidth = 360f,
        rootHeight = 800f,
        nodes = listOf(
            NodeSnapshot("field", Bounds(0f, 0f, 360f, 48f)),
            NodeSnapshot("button", Bounds(0f, buttonY, 360f, 48f)),
        ),
        capturedAtMillis = 0,
    )

    @Test
    fun keepsConnectionOrderAndScreens() {
        val state = StudioState()
        state.onHello(android, Channel(1))
        state.onHello(desktop, Channel(1))
        state.onSnapshot(snapshot(desktop, "Home"))
        state.onSnapshot(snapshot(android, "Login"))
        assertEquals(listOf("a", "d"), state.sessions.value.keys.toList())
        assertEquals(listOf("Login", "Home"), state.screens())
    }

    @Test
    fun reportsCompareFirstDeviceWithTheOthers() {
        val state = StudioState()
        state.onSnapshot(snapshot(android, buttonY = 100f))
        state.onSnapshot(snapshot(desktop, buttonY = 70f))
        val report = state.reports().single()
        assertEquals("a", report.baseline.id)
        assertEquals(DiffKind.OFFSET, report.differences.single().kind)
        assertEquals(report, state.report("Login", "a", "d"))
        assertNull(state.report("Missing", "a", "d"))
    }

    @Test
    fun captureRequestsReachOnlineDevices() {
        val state = StudioState()
        val outbox = Channel<StudioMessage>(1)
        state.onHello(android, outbox)
        assertEquals(1, state.requestCaptureAll())
        assertEquals(StudioMessage.Capture, outbox.tryReceive().getOrNull())
    }

    @Test
    fun staleDisconnectDoesNotMarkAReconnectedDeviceOffline() {
        val state = StudioState()
        val first = Channel<StudioMessage>(1)
        val second = Channel<StudioMessage>(1)
        state.onHello(android, first)
        state.onHello(android, second)
        state.onDisconnect(android.id, first)
        assertTrue(state.sessions.value.getValue(android.id).online)
        state.onDisconnect(android.id, second)
        assertFalse(state.sessions.value.getValue(android.id).online)
        assertEquals(0, state.requestCaptureAll())
    }

    @Test
    fun snapshotsSurviveDisconnectAndForgetRemovesThem() {
        val state = StudioState()
        val outbox = Channel<StudioMessage>(1)
        state.onHello(android, outbox)
        state.onSnapshot(snapshot(android))
        state.onDisconnect(android.id, outbox)
        assertEquals(listOf("Login"), state.screens())
        state.forget(android.id)
        assertTrue(state.sessions.value.isEmpty())
    }

    @Test
    fun screenshotsAreStoredApartFromLayoutAndVersioned() {
        val state = StudioState()
        val png = byteArrayOf(1, 2, 3)
        state.onSnapshot(snapshot(android).copy(capturedAtMillis = 42), image = png)
        val session = state.sessions.value.getValue(android.id)
        assertNull(session.snapshots.getValue("Login").imagePngBase64, "pixels must not travel with layout")
        assertEquals(mapOf("Login" to 42L), session.imageVersions)
        assertContentEquals(png, state.image(android.id, "Login"))

        state.onSnapshot(snapshot(android).copy(capturedAtMillis = 43))
        assertTrue(state.sessions.value.getValue(android.id).imageVersions.isEmpty())
        assertNull(state.image(android.id, "Login"))
    }

    @Test
    fun acceptsProtocolOneInlineScreenshots() {
        val state = StudioState()
        val png = byteArrayOf(9, 8, 7)
        state.onSnapshot(snapshot(android).copy(imagePngBase64 = png.toBase64(), capturedAtMillis = 5))
        assertContentEquals(png, state.image(android.id, "Login"))
        assertEquals(5L, state.sessions.value.getValue(android.id).imageVersions["Login"])
    }

    @Test
    fun forgetDropsScreenshotsToo() {
        val state = StudioState()
        state.onSnapshot(snapshot(android), image = byteArrayOf(1))
        state.forget(android.id)
        assertNull(state.image(android.id, "Login"))
    }
}
