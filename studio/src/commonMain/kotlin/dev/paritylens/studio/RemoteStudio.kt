package dev.paritylens.studio

import dev.paritylens.core.DeviceSession
import dev.paritylens.core.HostMessage
import dev.paritylens.core.IMAGE_PATH
import dev.paritylens.core.VIEWER_PATH
import dev.paritylens.core.ViewerJson
import dev.paritylens.core.ViewerMessage
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Layout over the `/viewer` socket, screenshots over HTTP when shown. [host] is `name:port`. */
class RemoteStudio(val host: String) : StudioSource {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val http = createHttpClient()
    private val commands = Channel<ViewerMessage>(Channel.CONFLATED)
    private val _sessions = MutableStateFlow<Map<String, DeviceSession>>(emptyMap())
    private val _connected = MutableStateFlow(false)
    private val cacheLock = Mutex()
    private val imageCache = LinkedHashMap<String, ByteArray>()
    private var job: Job? = null

    override val sessions: StateFlow<Map<String, DeviceSession>> = _sessions.asStateFlow()
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    fun start() {
        if (job != null) return
        job = scope.launch {
            while (isActive) {
                try {
                    http.webSocket("ws://$host$VIEWER_PATH") {
                        _connected.value = true
                        val writer = launch {
                            for (command in commands) send(Frame.Text(ViewerJson.encode(command)))
                        }
                        try {
                            for (frame in incoming) {
                                if (frame !is Frame.Text) continue
                                when (val message = runCatching { ViewerJson.decodeHost(frame.readText()) }.getOrNull()) {
                                    is HostMessage.Sessions -> _sessions.value = message.sessions.associateBy { it.info.id }
                                    null -> Unit
                                }
                            }
                        } finally {
                            writer.cancel()
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
                _connected.value = false
                delay(RETRY_MILLIS)
            }
        }
    }

    override fun requestCaptureAll(): Int {
        commands.trySend(ViewerMessage.CaptureAll)
        return sessions.value.values.count { it.online }
    }

    override suspend fun image(deviceId: String, screen: String, version: Long): ByteArray? {
        val key = "$deviceId/$screen@$version"
        cacheLock.withLock { imageCache[key] }?.let { return it }
        val bytes = try {
            val response = http.get("http://$host$IMAGE_PATH/${deviceId.encodeURLPathPart()}/${screen.encodeURLPathPart()}") {
                parameter("v", version)
            }
            if (response.status.isSuccess()) response.bodyAsBytes() else null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } ?: return null
        cacheLock.withLock {
            imageCache[key] = bytes
            while (imageCache.size > MAX_CACHED_IMAGES) imageCache.remove(imageCache.keys.first())
        }
        return bytes
    }

    fun stop() {
        scope.cancel()
        http.close()
    }

    private companion object {
        const val RETRY_MILLIS = 1_500L
        const val MAX_CACHED_IMAGES = 48
    }
}
