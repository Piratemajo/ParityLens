package dev.paritylens.server

import dev.paritylens.core.Bounds
import dev.paritylens.core.DeviceInfo
import dev.paritylens.core.DiffKind
import dev.paritylens.core.DiffReport
import dev.paritylens.core.IMAGE_PATH
import dev.paritylens.core.NodeSnapshot
import dev.paritylens.core.PROBE_PATH
import dev.paritylens.core.ParityJson
import dev.paritylens.core.Platform
import dev.paritylens.core.ProbeMessage
import dev.paritylens.core.ScreenSnapshot
import dev.paritylens.core.StudioMessage
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.builtins.ListSerializer
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StudioServerTest {

    private val android = DeviceInfo("android-1", Platform.ANDROID, "Pixel 8")
    private val desktop = DeviceInfo("desktop-1", Platform.DESKTOP, "Linux")

    private fun login(device: DeviceInfo, buttonY: Float, withBanner: Boolean, capturedAt: Long) = ScreenSnapshot(
        screen = "Login",
        device = device,
        rootWidth = 360f,
        rootHeight = 800f,
        nodes = buildList {
            add(NodeSnapshot("title", Bounds(28f, 40f, 304f, 34f)))
            add(NodeSnapshot("password_field", Bounds(28f, 100f, 304f, 48f)))
            add(NodeSnapshot("login_button", Bounds(28f, buttonY, 304f, 52f)))
            if (withBanner) add(NodeSnapshot("promo_banner", Bounds(28f, 600f, 304f, 50f)))
        },
        capturedAtMillis = capturedAt,
    )

    private suspend fun eventually(what: String, condition: () -> Boolean) = withContext(Dispatchers.Default) {
        withTimeout(10_000) { while (!condition()) delay(20) }
    }.also { assertTrue(condition(), what) }

    @Test
    fun probesConnectCaptureOnRequestAndProduceAReport() = testApplication {
        val state = StudioState()
        application { studioModule(state) }
        val client = createClient { install(WebSockets) }
        val captureAnswered = CompletableDeferred<Unit>()
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 1, 2, 3)
        coroutineScope {
            val androidJob = launch {
                client.webSocket(PROBE_PATH) {
                    send(Frame.Text(ParityJson.encode(ProbeMessage.Hello(android))))
                    send(Frame.Text(ParityJson.encode(ProbeMessage.Snapshot(login(android, 176f, withBanner = true, capturedAt = 1)))))
                    val request = ParityJson.decodeStudio((incoming.receive() as Frame.Text).readText())
                    assertEquals(StudioMessage.Capture, request)
                    send(Frame.Text(ParityJson.encode(ProbeMessage.Snapshot(login(android, 176f, withBanner = true, capturedAt = 2), imageFollows = true))))
                    send(Frame.Binary(true, png))
                    captureAnswered.complete(Unit)
                    delay(200)
                }
            }
            // Android must be the baseline.
            eventually("android connected") { android.id in state.sessions.value }
            val desktopJob = launch {
                client.webSocket(PROBE_PATH) {
                    send(Frame.Text(ParityJson.encode(ProbeMessage.Hello(desktop))))
                    send(Frame.Text(ParityJson.encode(ProbeMessage.Snapshot(login(desktop, 164f, withBanner = false, capturedAt = 1)))))
                    incoming.receive()
                    delay(200)
                }
            }

            eventually("both devices connected with a snapshot") {
                state.sessions.value.values.count { it.online && "Login" in it.snapshots } == 2
            }
            assertEquals(2, state.requestCaptureAll())
            withContext(Dispatchers.Default) { withTimeout(10_000) { captureAnswered.await() } }
            eventually("fresh Android snapshot stored") {
                state.sessions.value[android.id]?.snapshots?.get("Login")?.capturedAtMillis == 2L
            }

            eventually("screenshot stored") { state.image(android.id, "Login") != null }
            assertEquals(2L, state.sessions.value.getValue(android.id).imageVersions["Login"])
            val image = client.get("$IMAGE_PATH/${android.id}/Login?v=2")
            assertEquals(HttpStatusCode.OK, image.status)
            assertEquals("image/png", image.headers["Content-Type"])
            assertContentEquals(png, image.bodyAsBytes())
            assertEquals(HttpStatusCode.NotFound, client.get("$IMAGE_PATH/${desktop.id}/Login").status)

            val body = client.get("/api/report").bodyAsText()
            val reports = ParityJson.json.decodeFromString(ListSerializer(DiffReport.serializer()), body)
            val report = reports.single()
            assertEquals("Login", report.screen)
            assertEquals(android.id, report.baseline.id)
            assertEquals(
                setOf("login_button" to DiffKind.OFFSET, "promo_banner" to DiffKind.MISSING),
                report.differences.map { it.tag to it.kind }.toSet(),
            )

            androidJob.join()
            desktopJob.join()
            eventually("devices marked offline after closing") { state.sessions.value.values.none { it.online } }
            assertEquals(1, state.screens().size)
        }
    }

}
