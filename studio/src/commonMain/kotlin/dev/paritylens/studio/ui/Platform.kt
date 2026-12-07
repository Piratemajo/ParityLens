package dev.paritylens.studio.ui

import androidx.compose.ui.graphics.ImageBitmap

internal expect fun decodePng(bytes: ByteArray): ImageBitmap

internal expect fun copyToClipboard(text: String)
