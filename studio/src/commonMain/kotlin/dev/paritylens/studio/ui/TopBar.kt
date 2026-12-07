package dev.paritylens.studio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.paritylens.core.DeviceSession
import dev.paritylens.studio.i18n.Language

@Composable
internal fun TopBar(
    sessions: List<DeviceSession>,
    idA: String?,
    idB: String?,
    mode: CompareMode,
    onModeChange: (CompareMode) -> Unit,
    onDeviceClick: (String) -> Unit,
    onCaptureAll: () -> Unit,
    badge: String,
    language: Language,
    onLanguageChange: (Language) -> Unit,
) {
    val strings = LocalStrings.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(StudioColors.Surface)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Logo()
        Spacer(Modifier.width(10.dp))
        BasicText("ParityLens", style = textStyle(16.sp, weight = FontWeight.Bold))
        Spacer(Modifier.width(8.dp))
        BasicText(
            badge,
            style = textStyle(12.sp, StudioColors.Muted),
            modifier = Modifier.border(1.dp, StudioColors.Border, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp),
        )
        Spacer(Modifier.width(24.dp))
        Row(
            Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            sessions.forEach { session ->
                val role = when (session.info.id) {
                    idA -> "A"
                    idB -> "B"
                    else -> null
                }
                DeviceChip(session, role, onClick = { onDeviceClick(session.info.id) })
            }
        }
        Spacer(Modifier.width(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StudioButton(strings.sideBySide, { onModeChange(CompareMode.SideBySide) }, selected = mode == CompareMode.SideBySide)
            StudioButton(strings.overlay, { onModeChange(CompareMode.Overlay) }, selected = mode == CompareMode.Overlay)
            StudioButton(strings.captureAll, onCaptureAll, primary = true, enabled = sessions.any { it.online })
        }
        Spacer(Modifier.width(16.dp))
        LanguagePicker(language, onLanguageChange)
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(StudioColors.Border))
}

@Composable
private fun DeviceChip(session: DeviceSession, role: String?, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Row(
        Modifier
            .height(34.dp)
            .background(if (role != null) StudioColors.Raised else StudioColors.Surface, shape)
            .border(1.dp, if (role != null) StudioColors.BorderStrong else StudioColors.Border, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (role != null) {
            BasicText(role, style = textStyle(12.sp, StudioColors.AccentSoft, FontWeight.Bold))
            Spacer(Modifier.width(8.dp))
        }
        Box(
            Modifier
                .size(8.dp)
                .background(if (session.online) StudioColors.Minor else StudioColors.Border, CircleShape),
        )
        Spacer(Modifier.width(8.dp))
        BasicText(
            session.info.localizedLabel() + if (session.online) "" else " — ${LocalStrings.current.offline}",
            style = textStyle(13.sp, if (role != null) StudioColors.Text else StudioColors.Muted),
        )
    }
}

@Composable
private fun Logo() {
    Canvas(Modifier.size(26.dp)) {
        val r = size.minDimension * 0.27f
        val stroke = Stroke(width = 2.dp.toPx())
        drawCircle(StudioColors.Accent, radius = r, center = Offset(size.width * 0.38f, size.height / 2), style = stroke)
        drawCircle(StudioColors.Minor, radius = r, center = Offset(size.width * 0.62f, size.height / 2), style = stroke)
    }
}

@Composable
private fun LanguagePicker(current: Language, onChange: (Language) -> Unit) {
    val languageLabel = LocalStrings.current.languageMenu
    val shape = RoundedCornerShape(8.dp)
    Row(
        Modifier
            .height(36.dp)
            .border(1.dp, StudioColors.BorderStrong, shape)
            .semantics { contentDescription = languageLabel },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Language.entries.forEach { language ->
            val selected = language == current
            Box(
                Modifier
                    .height(36.dp)
                    .background(if (selected) StudioColors.Raised else StudioColors.Surface, shape)
                    .clickable(role = Role.RadioButton, onClick = { onChange(language) })
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    language.code.uppercase(),
                    style = textStyle(12.sp, if (selected) StudioColors.Text else StudioColors.Muted, if (selected) FontWeight.Bold else FontWeight.Medium),
                )
            }
        }
    }
}
