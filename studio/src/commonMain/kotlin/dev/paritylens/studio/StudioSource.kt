package dev.paritylens.studio

import dev.paritylens.core.DeviceSession
import kotlinx.coroutines.flow.StateFlow

/** Backed by the embedded server on desktop and by [RemoteStudio] in the web viewer. */
interface StudioSource {
    val sessions: StateFlow<Map<String, DeviceSession>>

    fun requestCaptureAll(): Int

    /** [version] comes from [DeviceSession.imageVersions] and is safe to cache on. */
    suspend fun image(deviceId: String, screen: String, version: Long): ByteArray?
}

fun Map<String, DeviceSession>.screens(): List<String> = values.flatMap { it.snapshots.keys }.distinct()
