package dev.paritylens.studio

import dev.paritylens.core.Bounds
import dev.paritylens.core.DeviceInfo
import dev.paritylens.core.NodeSnapshot
import dev.paritylens.core.PROBE_PATH
import dev.paritylens.core.ParityJson
import dev.paritylens.core.Platform
import dev.paritylens.core.ProbeMessage
import dev.paritylens.core.ScreenSnapshot
import dev.paritylens.server.StudioState
import dev.paritylens.server.startStudioServer
import dev.paritylens.core.StudioMessage
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.net.ServerSocket
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RemoteStudioTest {

    private val phone = DeviceInfo("phone-1", Platform.ANDROID, "Pixel 8")

    private fun snapshot(capturedAt: Long) = ScreenSnapshot(
        screen = "Login",
        device = phone,
        rootWidth = 360f,
        rootHeight = 800f,
        nodes = listOf(NodeSnapshot("title", Bounds(0f, 0f, 360f, 40f))),
        capturedAtMillis = capturedAt,
    )

    @Test
    fun viewerMirrorsHostAndCanTriggerCaptures() = runBlocking {
        val port = ServerSocket(0).use { it.localPort }
        val state = StudioState()
        val server = startStudioServer(state, port)
        val viewer = RemoteStudio("localhost:$port")
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 42)
        val probeClient = HttpClient(CIO) { install(WebSockets) }
        val recaptured = CompletableDeferred<Unit>()
        try {
            viewer.start()
            withTimeout(10_000) { while (!viewer.connected.value) delay(20) }

            val probe = launch {
                probeClient.webSocket("ws://localhost:$port$PROBE_PATH") {
                    send(Frame.Text(ParityJson.encode(ProbeMessage.Hello(phone))))
                    send(Frame.Text(ParityJson.encode(ProbeMessage.Snapshot(snapshot(capturedAt = 1)))))
                    val request = ParityJson.decodeStudio((incoming.receive() as Frame.Text).readText())
                    assertEquals(StudioMessage.Capture, request)
                    send(Frame.Text(ParityJson.encode(ProbeMessage.Snapshot(snapshot(capturedAt = 2), imageFollows = true))))
                    send(Frame.Binary(true, png))
                    recaptured.complete(Unit)
                    delay(300)
                }
            }

            withTimeout(10_000) {
                while (viewer.sessions.value[phone.id]?.snapshots?.get("Login") == null) delay(20)
            }
            assertEquals(1, viewer.requestCaptureAll())
            withTimeout(10_000) { recaptured.await() }
            withTimeout(10_000) {
                while (viewer.sessions.value[phone.id]?.snapshots?.get("Login")?.capturedAtMillis != 2L) delay(20)
            }

            val session = viewer.sessions.value.getValue(phone.id)
            assertNull(session.snapshots.getValue("Login").imagePngBase64)
            val version = session.imageVersions.getValue("Login")
            assertEquals(2L, version)
            assertContentEquals(png, viewer.image(phone.id, "Login", version))
            assertNull(viewer.image(phone.id, "Home", version))

            probe.join()
            withTimeout(10_000) { while (viewer.sessions.value[phone.id]?.online != false) delay(20) }
        } finally {
            viewer.stop()
            probeClient.close()
            server.stop(100, 500)
        }
    }
}
