package dev.paritylens.probe

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.paritylens.core.DeviceInfo
import dev.paritylens.core.ProbeMessage
import dev.paritylens.core.ScreenSnapshot
import dev.paritylens.core.StudioMessage
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Measures every `parityTag` inside [content] and sends it, with a screenshot, to Studio when
 * [screen] or [captureKey] changes and whenever Studio asks.
 */
@Composable
fun ParityProbe(
    screen: String,
    modifier: Modifier = Modifier,
    config: ParityConfig = ParityConfig(),
    captureKey: Any? = null,
    content: @Composable () -> Unit,
) {
    if (!config.enabled) {
        Box(modifier) { content() }
        return
    }

    val registry = remember { ParityRegistry() }
    val layer = rememberGraphicsLayer()
    val density = LocalDensity.current
    val device = remember { DeviceInfo(id = randomId(), platform = currentPlatform, name = deviceName()) }
    val client = remember(config.studioUrls) { ProbeClient(config.studioUrls, device) }
    val currentScreen by rememberUpdatedState(screen)
    val currentDensity by rememberUpdatedState(density)

    DisposableEffect(client) {
        client.start()
        onDispose { client.stop() }
    }

    LaunchedEffect(client) {
        client.requests.collect { request ->
            when (request) {
                StudioMessage.Capture ->
                    capture(currentScreen, device, registry, layer, currentDensity, config)?.let { client.sendCapture(it) }
            }
        }
    }

    // Give layout a moment to settle.
    LaunchedEffect(client, screen, captureKey) {
        delay(config.autoCaptureDelayMillis)
        capture(screen, device, registry, layer, density, config)?.let { client.sendCapture(it) }
    }

    Box(modifier) {
        CompositionLocalProvider(LocalParityRegistry provides registry) {
            Box(
                Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { registry.root = it }
                    .drawWithContent {
                        layer.record { this@drawWithContent.drawContent() }
                        drawLayer(layer)
                    },
            ) {
                content()
            }
        }
        if (config.showBadge) {
            val status by client.status.collectAsState()
            ProbeBadge(status, Modifier.align(Alignment.BottomEnd).padding(8.dp))
        }
    }
}

private class Capture(val snapshot: ScreenSnapshot, val png: ByteArray?)

private fun ProbeClient.sendCapture(capture: Capture) =
    send(ProbeMessage.Snapshot(capture.snapshot, imageFollows = capture.png != null), capture.png)

private suspend fun capture(
    screen: String,
    device: DeviceInfo,
    registry: ParityRegistry,
    layer: GraphicsLayer,
    density: Density,
    config: ParityConfig,
): Capture? {
    val (width, height) = registry.rootSizeDp(density) ?: return null
    val nodes = registry.snapshotNodes(density)
    val png = if (config.captureScreenshots) {
        runCatching { layer.toImageBitmap().encodeToPng() }.getOrNull()
    } else {
        null
    }
    return Capture(
        snapshot = ScreenSnapshot(
            screen = screen,
            device = device,
            rootWidth = width,
            rootHeight = height,
            nodes = nodes,
            capturedAtMillis = nowMillis(),
        ),
        png = png,
    )
}

@Composable
private fun ProbeBadge(status: ProbeStatus, modifier: Modifier = Modifier) {
    val connected = status is ProbeStatus.Connected
    Row(
        modifier
            .background(Color(0xE612151B), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(7.dp)
                .background(if (connected) Color(0xFF5AA9FF) else Color(0xFF9AA3B2), CircleShape),
        )
        Spacer(Modifier.width(6.dp))
        BasicText(
            text = if (connected) "ParityLens · connected" else "ParityLens · looking for Studio…",
            style = TextStyle(color = Color(0xFFE7E9EE), fontSize = 11.sp),
        )
    }
}

private fun randomId(): String = Random.nextLong().toULong().toString(16)
