package dev.paritylens.probe

import dev.paritylens.core.DeviceInfo
import dev.paritylens.core.ParityJson
import dev.paritylens.core.ProbeMessage
import dev.paritylens.core.StudioMessage
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface ProbeStatus {
    data object Connecting : ProbeStatus
    data class Connected(val url: String) : ProbeStatus
}

/** Reconnects with backoff, cycling through [urls]. Keeps the last few messages while offline. */
internal class ProbeClient(
    private val urls: List<String>,
    private val device: DeviceInfo,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val http = createProbeHttpClient()
    private val pendingMessages = Channel<Outgoing>(capacity = 4, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    private val _requests = MutableSharedFlow<StudioMessage>(extraBufferCapacity = 8)
    private val _status = MutableStateFlow<ProbeStatus>(ProbeStatus.Connecting)
    private var job: Job? = null

    val requests: SharedFlow<StudioMessage> = _requests
    val status: StateFlow<ProbeStatus> = _status

    fun start() {
        if (job != null || urls.isEmpty()) return
        job = scope.launch {
            var attempt = 0
            var backoff = INITIAL_BACKOFF
            while (isActive) {
                val url = urls[attempt % urls.size]
                try {
                    http.webSocket(url) {
                        _status.value = ProbeStatus.Connected(url)
                        backoff = INITIAL_BACKOFF
                        send(Frame.Text(ParityJson.encode(ProbeMessage.Hello(device))))
                        val writer = launch {
                            for ((message, image) in pendingMessages) {
                                send(Frame.Text(ParityJson.encode(message)))
                                if (image != null) send(Frame.Binary(true, image))
                            }
                        }
                        try {
                            for (frame in incoming) {
                                if (frame !is Frame.Text) continue
                                runCatching { ParityJson.decodeStudio(frame.readText()) }
                                    .onSuccess { _requests.emit(it) }
                            }
                        } finally {
                            writer.cancel()
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Studio not up yet.
                }
                _status.value = ProbeStatus.Connecting
                attempt++
                delay(backoff)
                backoff = (backoff * 2).coerceAtMost(MAX_BACKOFF)
            }
        }
    }

    fun send(message: ProbeMessage, image: ByteArray? = null) {
        pendingMessages.trySend(Outgoing(message, image))
    }

    private data class Outgoing(val message: ProbeMessage, val image: ByteArray?)

    fun stop() {
        scope.cancel()
        http.close()
    }

    private companion object {
        const val INITIAL_BACKOFF = 500L
        const val MAX_BACKOFF = 4_000L
    }
}
