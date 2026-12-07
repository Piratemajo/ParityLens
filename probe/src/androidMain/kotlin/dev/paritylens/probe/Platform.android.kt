package dev.paritylens.probe

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import dev.paritylens.core.Platform
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.websocket.WebSockets
import java.io.ByteArrayOutputStream

internal actual val currentPlatform: Platform = Platform.ANDROID

internal actual fun deviceName(): String =
    if (Build.MODEL.startsWith(Build.MANUFACTURER, ignoreCase = true)) {
        Build.MODEL
    } else {
        "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
    }

internal actual fun createProbeHttpClient(): HttpClient = HttpClient(OkHttp) { install(WebSockets) }

internal actual fun ImageBitmap.encodeToPng(): ByteArray? {
    var bitmap = asAndroidBitmap()
    // GraphicsLayer may hand back a hardware bitmap, which can't be compressed.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE) {
        bitmap = bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: return null
    }
    val out = ByteArrayOutputStream()
    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) return null
    return out.toByteArray()
}

internal actual fun nowMillis(): Long = System.currentTimeMillis()

// 10.0.2.2 is the host from the emulator; localhost works after `adb reverse`.
actual fun defaultStudioUrls(): List<String> = listOf(studioUrl("10.0.2.2"), studioUrl("localhost"))
