package dev.paritylens.server

import dev.paritylens.core.DeviceInfo
import dev.paritylens.core.DeviceSession
import dev.paritylens.core.DiffEngine
import dev.paritylens.core.DiffReport
import dev.paritylens.core.ScreenSnapshot
import dev.paritylens.core.StudioMessage
import dev.paritylens.core.decodeBase64
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Host-side state. Screenshots live apart from [sessions] so session updates sent to viewers
 * stay small.
 */
class StudioState {
    private val _sessions = MutableStateFlow<Map<String, DeviceSession>>(emptyMap())
    private val outboxes = MutableStateFlow<Map<String, SendChannel<StudioMessage>>>(emptyMap())
    private val images = MutableStateFlow<Map<String, ByteArray>>(emptyMap())

    val sessions: StateFlow<Map<String, DeviceSession>> = _sessions.asStateFlow()

    fun onHello(device: DeviceInfo, outbox: SendChannel<StudioMessage>) {
        outboxes.update { it + (device.id to outbox) }
        _sessions.update { sessions ->
            val existing = sessions[device.id]
            sessions + (device.id to (existing?.copy(info = device, online = true) ?: DeviceSession(device, true, emptyMap())))
        }
    }

    /** [image] comes as a binary frame in protocol 2; protocol 1 inlines it as Base64. */
    fun onSnapshot(snapshot: ScreenSnapshot, image: ByteArray? = null) {
        val png = image ?: snapshot.imagePngBase64?.let { runCatching { it.decodeBase64() }.getOrNull() }
        val deviceId = snapshot.device.id
        val key = imageKey(deviceId, snapshot.screen)
        // Pixels first, so a viewer never sees a version it can't fetch yet.
        images.update { if (png != null) it + (key to png) else it - key }
        _sessions.update { sessions ->
            val session = sessions[deviceId] ?: DeviceSession(snapshot.device, true, emptyMap())
            sessions + (
                deviceId to session.copy(
                    snapshots = session.snapshots + (snapshot.screen to snapshot.copy(imagePngBase64 = null)),
                    imageVersions = if (png != null) {
                        session.imageVersions + (snapshot.screen to snapshot.capturedAtMillis)
                    } else {
                        session.imageVersions - snapshot.screen
                    },
                )
            )
        }
    }

    fun image(deviceId: String, screen: String): ByteArray? = images.value[imageKey(deviceId, screen)]

    /** Ignored if the device already reconnected on a newer socket. */
    fun onDisconnect(deviceId: String, outbox: SendChannel<StudioMessage>) {
        var removed = false
        outboxes.update { current ->
            removed = current[deviceId] === outbox
            if (removed) current - deviceId else current
        }
        if (!removed) return
        _sessions.update { sessions ->
            val session = sessions[deviceId] ?: return@update sessions
            sessions + (deviceId to session.copy(online = false))
        }
    }

    fun forget(deviceId: String) {
        outboxes.update { it - deviceId }
        _sessions.update { it - deviceId }
        images.update { all -> all.filterKeys { !it.startsWith("$deviceId/") } }
    }

    /** Returns how many devices were asked. */
    fun requestCaptureAll(): Int =
        outboxes.value.values.count { it.trySend(StudioMessage.Capture).isSuccess }

    fun screens(): List<String> = sessions.value.values.flatMap { it.snapshots.keys }.distinct()

    fun report(screen: String, baselineId: String, otherId: String): DiffReport? {
        val sessions = sessions.value
        val baseline = sessions[baselineId]?.snapshots?.get(screen) ?: return null
        val other = sessions[otherId]?.snapshots?.get(screen) ?: return null
        return DiffEngine.compare(baseline, other)
    }

    /** Per screen: first device to connect (baseline) vs each other device. */
    fun reports(): List<DiffReport> {
        val sessions = sessions.value
        return screens().flatMap { screen ->
            val captured = sessions.values.mapNotNull { it.snapshots[screen] }
            val baseline = captured.firstOrNull() ?: return@flatMap emptyList()
            captured.drop(1).map { DiffEngine.compare(baseline, it) }
        }
    }

    private fun imageKey(deviceId: String, screen: String) = "$deviceId/$screen"
}
