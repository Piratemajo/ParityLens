package dev.paritylens.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

const val VIEWER_PATH: String = "/viewer"

/** `GET /api/image/{deviceId}/{screen}?v={version}` */
const val IMAGE_PATH: String = "/api/image"

/** Layout only. Screenshots are fetched separately, keyed by [imageVersions]. */
@Serializable
data class DeviceSession(
    val info: DeviceInfo,
    val online: Boolean,
    val snapshots: Map<String, ScreenSnapshot>,
    /** Screen to capture time of its stored screenshot. */
    val imageVersions: Map<String, Long> = emptyMap(),
)

@Serializable
sealed interface HostMessage {
    @Serializable
    @SerialName("sessions")
    data class Sessions(val sessions: List<DeviceSession>) : HostMessage
}

@Serializable
sealed interface ViewerMessage {
    @Serializable
    @SerialName("capture_all")
    data object CaptureAll : ViewerMessage
}

object ViewerJson {
    fun encode(message: HostMessage): String = ParityJson.json.encodeToString(HostMessage.serializer(), message)
    fun encode(message: ViewerMessage): String = ParityJson.json.encodeToString(ViewerMessage.serializer(), message)
    fun decodeHost(text: String): HostMessage = ParityJson.json.decodeFromString(HostMessage.serializer(), text)
    fun decodeViewer(text: String): ViewerMessage = ParityJson.json.decodeFromString(ViewerMessage.serializer(), text)
}
