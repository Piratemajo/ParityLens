package dev.paritylens.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * 1: screenshots inline as Base64.
 * 2: screenshots as a binary frame right after the snapshot.
 */
const val PROTOCOL_VERSION: Int = 2

const val DEFAULT_STUDIO_PORT: Int = 8737

const val PROBE_PATH: String = "/probe"

@Serializable
enum class Platform(val displayName: String) {
    ANDROID("Android"),
    IOS("iOS"),
    DESKTOP("Desktop"),
    WEB("Web"),
}

/** One running app instance with the probe installed. */
@Serializable
data class DeviceInfo(
    val id: String,
    val platform: Platform,
    val name: String,
) {
    val label: String get() = "$name · ${platform.displayName}"
}

/** dp, relative to the probe root. */
@Serializable
data class Bounds(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
) {
    val right: Float get() = x + width
    val bottom: Float get() = y + height
}

@Serializable
data class NodeSnapshot(
    val tag: String,
    val bounds: Bounds,
    /** Only set when the app uses `parityTextLayout(tag)`. */
    val lineCount: Int? = null,
)

@Serializable
data class ScreenSnapshot(
    val screen: String,
    val device: DeviceInfo,
    val rootWidth: Float,
    val rootHeight: Float,
    val nodes: List<NodeSnapshot>,
    /** Protocol 1 only. */
    val imagePngBase64: String? = null,
    val capturedAtMillis: Long,
) {
    fun node(tag: String): NodeSnapshot? = nodes.firstOrNull { it.tag == tag }
}

@Serializable
sealed interface ProbeMessage {
    @Serializable
    @SerialName("hello")
    data class Hello(
        val device: DeviceInfo,
        val protocolVersion: Int = PROTOCOL_VERSION,
    ) : ProbeMessage

    /** If [imageFollows], the PNG arrives as the next (binary) frame. */
    @Serializable
    @SerialName("snapshot")
    data class Snapshot(
        val snapshot: ScreenSnapshot,
        val imageFollows: Boolean = false,
    ) : ProbeMessage
}

@Serializable
sealed interface StudioMessage {
    @Serializable
    @SerialName("capture")
    data object Capture : StudioMessage
}

object ParityJson {
    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        classDiscriminator = "type"
    }

    fun encode(message: ProbeMessage): String = json.encodeToString(ProbeMessage.serializer(), message)
    fun encode(message: StudioMessage): String = json.encodeToString(StudioMessage.serializer(), message)
    fun decodeProbe(text: String): ProbeMessage = json.decodeFromString(ProbeMessage.serializer(), text)
    fun decodeStudio(text: String): StudioMessage = json.decodeFromString(StudioMessage.serializer(), text)
}

@OptIn(ExperimentalEncodingApi::class)
fun ByteArray.toBase64(): String = Base64.encode(this)

@OptIn(ExperimentalEncodingApi::class)
fun String.decodeBase64(): ByteArray = Base64.decode(this)
