package dev.paritylens.studio.ui

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Image

internal actual fun decodePng(bytes: ByteArray): ImageBitmap = Image.makeFromEncoded(bytes).toComposeImageBitmap()

internal actual fun copyToClipboard(text: String) = writeClipboard(text)

private fun writeClipboard(text: String): Unit =
    js("(() => { navigator.clipboard.writeText(text).catch(() => {}); })()")
