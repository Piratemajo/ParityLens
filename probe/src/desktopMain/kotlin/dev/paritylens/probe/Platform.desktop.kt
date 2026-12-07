package dev.paritylens.probe

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import dev.paritylens.core.Platform
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.websocket.WebSockets
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

internal actual val currentPlatform: Platform = Platform.DESKTOP

internal actual fun deviceName(): String = System.getProperty("os.name") ?: "Desktop"

internal actual fun createProbeHttpClient(): HttpClient = HttpClient(CIO) { install(WebSockets) }

internal actual fun ImageBitmap.encodeToPng(): ByteArray? =
    Image.makeFromBitmap(asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)?.bytes

internal actual fun nowMillis(): Long = System.currentTimeMillis()

actual fun defaultStudioUrls(): List<String> =
    listOf(studioUrl(System.getenv("PARITY_STUDIO_HOST") ?: "localhost"))
