package dev.paritylens.probe

import dev.paritylens.core.DEFAULT_STUDIO_PORT
import dev.paritylens.core.PROBE_PATH

/**
 * @param studioUrls tried in order until one connects.
 * @param enabled pass false in release builds; the probe then just renders its content.
 * @param autoCaptureDelayMillis lets layout settle after a screen change.
 */
data class ParityConfig(
    val studioUrls: List<String> = defaultStudioUrls(),
    val enabled: Boolean = true,
    val captureScreenshots: Boolean = true,
    val autoCaptureDelayMillis: Long = 600,
    val showBadge: Boolean = true,
)

fun studioUrl(host: String, port: Int = DEFAULT_STUDIO_PORT): String = "ws://$host:$port$PROBE_PATH"

expect fun defaultStudioUrls(): List<String>
