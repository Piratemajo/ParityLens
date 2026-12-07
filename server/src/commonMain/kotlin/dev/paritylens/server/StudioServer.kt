package dev.paritylens.server

import dev.paritylens.core.DEFAULT_STUDIO_PORT
import dev.paritylens.core.HostMessage
import dev.paritylens.core.IMAGE_PATH
import dev.paritylens.core.PROBE_PATH
import dev.paritylens.core.PROTOCOL_VERSION
import dev.paritylens.core.ParityJson
import dev.paritylens.core.ProbeMessage
import dev.paritylens.core.ScreenSnapshot
import dev.paritylens.core.StudioMessage
import dev.paritylens.core.VIEWER_PATH
import dev.paritylens.core.ViewerJson
import dev.paritylens.core.ViewerMessage
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.pingPeriod
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.CloseReason
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/**
 * - `/probe`: JSON frames from apps. A snapshot with `imageFollows` is followed by a binary PNG.
 * - `/viewer`: layout-only session updates for remote UIs.
 * - `/api/image`, `/api/report`, `/api/devices`
 */
fun Application.studioModule(state: StudioState) {
    install(WebSockets) {
        pingPeriod = 15.seconds
        maxFrameSize = 64L * 1024 * 1024
    }
    install(ContentNegotiation) { json(ParityJson.json) }
    // The web viewer runs on another origin.
    install(CORS) {
        anyHost()
        allowMethod(HttpMethod.Get)
    }

    routing {
        webSocket(PROBE_PATH) {
            val outbox = Channel<StudioMessage>(Channel.BUFFERED)
            var deviceId: String? = null
            var awaitingImage: ScreenSnapshot? = null
            val writer = launch {
                for (message in outbox) send(Frame.Text(ParityJson.encode(message)))
            }
            try {
                for (frame in incoming) {
                    when (frame) {
                        is Frame.Text -> {
                            // Announced PNG never came.
                            awaitingImage?.let { state.onSnapshot(it) }
                            awaitingImage = null
                            when (val message = runCatching { ParityJson.decodeProbe(frame.readText()) }.getOrNull()) {
                                is ProbeMessage.Hello -> {
                                    if (message.protocolVersion > PROTOCOL_VERSION) {
                                        close(CloseReason(CloseReason.Codes.CANNOT_ACCEPT, "Studio is older than this probe: update Studio"))
                                        return@webSocket
                                    }
                                    deviceId = message.device.id
                                    state.onHello(message.device, outbox)
                                }
                                is ProbeMessage.Snapshot ->
                                    if (message.imageFollows) awaitingImage = message.snapshot else state.onSnapshot(message.snapshot)
                                null -> Unit
                            }
                        }
                        is Frame.Binary -> {
                            val snapshot = awaitingImage ?: continue
                            state.onSnapshot(snapshot, frame.data)
                            awaitingImage = null
                        }
                        else -> Unit
                    }
                }
            } finally {
                awaitingImage?.let { state.onSnapshot(it) }
                deviceId?.let { state.onDisconnect(it, outbox) }
                outbox.close()
                writer.cancel()
            }
        }

        webSocket(VIEWER_PATH) {
            val pusher = launch {
                state.sessions.collect { sessions ->
                    send(Frame.Text(ViewerJson.encode(HostMessage.Sessions(sessions.values.toList()))))
                }
            }
            try {
                for (frame in incoming) {
                    if (frame !is Frame.Text) continue
                    when (runCatching { ViewerJson.decodeViewer(frame.readText()) }.getOrNull()) {
                        ViewerMessage.CaptureAll -> state.requestCaptureAll()
                        null -> Unit
                    }
                }
            } finally {
                pusher.cancel()
            }
        }

        get("$IMAGE_PATH/{device}/{screen}") {
            val device = call.parameters["device"].orEmpty()
            val screen = call.parameters["screen"].orEmpty()
            val png = state.image(device, screen)
            if (png == null) {
                call.respond(HttpStatusCode.NotFound)
            } else {
                // URLs are versioned (?v=), so the content behind one never changes.
                call.response.header(HttpHeaders.CacheControl, "public, max-age=31536000, immutable")
                call.respondBytes(png, ContentType.Image.PNG)
            }
        }
        get("/") {
            call.respondText("ParityLens Studio is running. Probes connect to ws://<this machine>:<port>$PROBE_PATH")
        }
        get("/api/devices") {
            call.respond(state.sessions.value.values.map { it.info })
        }
        get("/api/report") {
            call.respond(state.reports())
        }
    }
}

fun startStudioServer(
    state: StudioState,
    port: Int = DEFAULT_STUDIO_PORT,
    host: String = "0.0.0.0",
): EmbeddedServer<*, *> =
    embeddedServer(CIO, port = port, host = host) { studioModule(state) }.start(wait = false)
