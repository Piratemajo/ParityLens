package dev.paritylens.studio.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.paritylens.core.DiffKind
import dev.paritylens.core.DiffReport
import dev.paritylens.core.ScreenSnapshot
import dev.paritylens.studio.StudioSource

private val CaptionHeight = 28.dp
private val Gap = 32.dp
private val Inset = 24.dp

@Composable
internal fun CompareArea(
    source: StudioSource,
    screen: String?,
    snapshotA: ScreenSnapshot?,
    snapshotB: ScreenSnapshot?,
    imageVersionA: Long?,
    imageVersionB: Long?,
    report: DiffReport?,
    selectedDiff: Int,
    mode: CompareMode,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    val labelA = snapshotA?.device?.localizedLabel()
    val labelB = snapshotB?.device?.localizedLabel()
    val imageA = snapshotA?.let { rememberSnapshotImage(source, it, imageVersionA) }
    val imageB = snapshotB?.let { rememberSnapshotImage(source, it, imageVersionB) }
    Column(modifier.padding(Inset)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), verticalAlignment = Alignment.Bottom) {
            BasicText(screen ?: strings.noScreen, style = textStyle(20.sp, weight = FontWeight.SemiBold))
            if (labelA != null && labelB != null) {
                BasicText("  ·  $labelA vs $labelB", style = textStyle(16.sp, StudioColors.Muted))
            }
            Box(Modifier.weight(1f))
            if (report != null) {
                BasicText("${strings.parityScore} ", style = textStyle(13.sp, StudioColors.Muted))
                BasicText(
                    "${report.parityPercent}%",
                    style = textStyle(16.sp, if (report.differences.isEmpty()) StudioColors.Minor else StudioColors.Major, FontWeight.Bold),
                )
            }
        }

        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .background(StudioColors.Surface, RoundedCornerShape(14.dp))
                .border(1.dp, StudioColors.Border, RoundedCornerShape(14.dp))
                .padding(Inset),
            contentAlignment = Alignment.TopCenter,
        ) {
            val snapshots = listOfNotNull(snapshotA, snapshotB)
            if (snapshots.isEmpty()) {
                BasicText(
                    strings.onlyOneDevice,
                    style = textStyle(14.sp, StudioColors.Muted),
                    modifier = Modifier.align(Alignment.Center),
                )
                return@BoxWithConstraints
            }
            val tallest = snapshots.maxOf { it.rootHeight }.coerceAtLeast(1f)
            val byHeight = (maxHeight - CaptionHeight).value / tallest
            val byWidth = when (mode) {
                CompareMode.SideBySide -> (maxWidth - Gap).value / snapshots.sumOf { it.rootWidth.toDouble() }.toFloat()
                CompareMode.Overlay -> maxWidth.value / snapshots.maxOf { it.rootWidth }
            }
            // Same scale for both, so dp compare 1:1.
            val scale = minOf(byHeight, byWidth, 1.5f).coerceAtLeast(0.05f)

            when (mode) {
                CompareMode.SideBySide -> Row(horizontalArrangement = Arrangement.spacedBy(Gap), verticalAlignment = Alignment.Top) {
                    snapshotA?.let { CapturedScreen(it, imageA, report, selectedDiff, scale) }
                    snapshotB?.let { CapturedScreen(it, imageB, report, selectedDiff, scale) }
                }
                CompareMode.Overlay -> OverlayView(snapshotA, imageA, snapshotB, imageB, report, selectedDiff, scale)
            }
        }
    }
}

@Composable
private fun CapturedScreen(
    snapshot: ScreenSnapshot,
    image: ImageBitmap?,
    report: DiffReport?,
    selectedDiff: Int,
    scale: Float,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        SnapshotView(snapshot, image, report, selectedDiff, scale)
        BasicText(
            "${snapshot.device.localizedLabel()} · ${snapshot.rootWidth.toInt()} × ${snapshot.rootHeight.toInt()} dp",
            style = textStyle(12.sp, StudioColors.Muted),
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun OverlayView(
    snapshotA: ScreenSnapshot?,
    imageA: ImageBitmap?,
    snapshotB: ScreenSnapshot?,
    imageB: ImageBitmap?,
    report: DiffReport?,
    selectedDiff: Int,
    scale: Float,
) {
    var opacity by remember { mutableStateOf(0.5f) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            snapshotA?.let { SnapshotView(it, imageA, report, selectedDiff, scale, showHighlights = false) }
            snapshotB?.let {
                Box(Modifier.alpha(opacity)) { SnapshotView(it, imageB, report, selectedDiff, scale) }
            }
        }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(LocalStrings.current.overlayOpacity, style = textStyle(12.sp, StudioColors.Muted))
            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { value ->
                StudioButton("${(value * 100).toInt()}%", { opacity = value }, selected = opacity == value)
            }
        }
    }
}

@Composable
private fun SnapshotView(
    snapshot: ScreenSnapshot,
    image: ImageBitmap?,
    report: DiffReport?,
    selectedDiff: Int,
    scale: Float,
    showHighlights: Boolean = true,
) {
    val strings = LocalStrings.current
    val width = (snapshot.rootWidth * scale).dp
    val height = (snapshot.rootHeight * scale).dp
    Box(
        Modifier
            .size(width, height)
            .clipToBounds()
            .background(StudioColors.Raised, RoundedCornerShape(6.dp))
            .border(1.dp, StudioColors.BorderStrong, RoundedCornerShape(6.dp)),
    ) {
        if (image != null) {
            // Transparent pixels: the app painted its background outside the probe.
            Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.White))
            Image(image, contentDescription = strings.screenshotOf(snapshot.screen, snapshot.device.localizedLabel()), contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
        } else {
            BasicText(strings.noScreenshot, style = textStyle(11.sp, StudioColors.Muted), modifier = Modifier.align(Alignment.Center))
            snapshot.nodes.forEach { node ->
                Box(
                    Modifier
                        .offset(node.bounds.x.scaled(scale), node.bounds.y.scaled(scale))
                        .size(node.bounds.width.scaled(scale), node.bounds.height.scaled(scale))
                        .border(1.dp, StudioColors.BorderStrong),
                )
            }
        }
        if (showHighlights && report != null) {
            report.differences.forEachIndexed { index, difference ->
                val node = snapshot.node(difference.tag)
                val color = severityColor(difference.severity)
                val selected = index == selectedDiff
                if (node != null) {
                    val b = node.bounds
                    Box(
                        Modifier
                            .offset((b.x - 3).scaled(scale), (b.y - 3).scaled(scale))
                            .size((b.width + 6).scaled(scale), (b.height + 6).scaled(scale))
                            .then(
                                if (selected) Modifier.border(3.dp, color, RoundedCornerShape(4.dp))
                                else Modifier.dashedBorder(color, 2.dp),
                            ),
                    ) {
                        NumberBadge(index + 1, color, size = 20.dp, modifier = Modifier.align(Alignment.TopEnd).offset(8.dp, (-8).dp))
                    }
                } else if (difference.kind == DiffKind.MISSING) {
                    MissingMarker(index + 1, difference.tag, color, Modifier.align(Alignment.BottomCenter).padding(8.dp))
                }
            }
        }
    }
}

@Composable
private fun MissingMarker(number: Int, tag: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Row(
        modifier
            .background(StudioColors.Background.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
            .dashedBorder(color, 2.dp, 8.dp)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        NumberBadge(number, color, size = 18.dp)
        BasicText(LocalStrings.current.notRendered(tag), style = textStyle(11.sp, StudioColors.Text, mono = true))
    }
}

@Composable
private fun rememberSnapshotImage(source: StudioSource, snapshot: ScreenSnapshot, version: Long?): ImageBitmap? {
    val image by produceState<ImageBitmap?>(null, source, snapshot.device.id, snapshot.screen, version) {
        value = version
            ?.let { source.image(snapshot.device.id, snapshot.screen, it) }
            ?.let { runCatching { decodePng(it) }.getOrNull() }
    }
    return image
}

private fun Float.scaled(scale: Float): Dp = (this * scale).dp
