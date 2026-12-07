package dev.paritylens.probe

import androidx.compose.ui.graphics.ImageBitmap
import dev.paritylens.core.Platform
import io.ktor.client.HttpClient

internal expect val currentPlatform: Platform

internal expect fun deviceName(): String

internal expect fun createProbeHttpClient(): HttpClient

internal expect fun ImageBitmap.encodeToPng(): ByteArray?

internal expect fun nowMillis(): Long
