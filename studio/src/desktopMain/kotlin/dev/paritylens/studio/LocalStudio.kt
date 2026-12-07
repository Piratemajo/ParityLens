package dev.paritylens.studio

import dev.paritylens.core.DeviceSession
import dev.paritylens.server.StudioState
import kotlinx.coroutines.flow.StateFlow

class LocalStudio(private val state: StudioState) : StudioSource {
    override val sessions: StateFlow<Map<String, DeviceSession>> get() = state.sessions
    override fun requestCaptureAll(): Int = state.requestCaptureAll()
    override suspend fun image(deviceId: String, screen: String, version: Long): ByteArray? = state.image(deviceId, screen)
}
