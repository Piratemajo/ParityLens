package dev.paritylens.studio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.paritylens.core.Severity

internal object StudioColors {
    val Background = Color(0xFF0E1014)
    val Surface = Color(0xFF12151B)
    val Raised = Color(0xFF1C2029)
    val Border = Color(0xFF262B36)
    val BorderStrong = Color(0xFF2F3542)
    val Text = Color(0xFFE7E9EE)
    val TextSoft = Color(0xFFC9CED8)
    val Muted = Color(0xFF9AA3B2)
    val Accent = Color(0xFF8B6CFF)
    val AccentSoft = Color(0xFFB7A4FF)
    val AiSurface = Color(0xFF191630)
    val Major = Color(0xFFF5A524)
    val Minor = Color(0xFF5AA9FF)
    val OnBadge = Color(0xFF0E1014)
}

internal fun severityColor(severity: Severity): Color =
    if (severity == Severity.MAJOR) StudioColors.Major else StudioColors.Minor

internal fun textStyle(
    size: TextUnit = 14.sp,
    color: Color = StudioColors.Text,
    weight: FontWeight = FontWeight.Normal,
    mono: Boolean = false,
    lineHeight: TextUnit = TextUnit.Unspecified,
) = TextStyle(
    color = color,
    fontSize = size,
    fontWeight = weight,
    fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
    lineHeight = lineHeight,
)

@Composable
internal fun StudioButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    selected: Boolean = false,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(8.dp)
    val background = when {
        primary -> if (enabled) StudioColors.Accent else StudioColors.BorderStrong
        selected -> StudioColors.Raised
        else -> Color.Transparent
    }
    val textColor = when {
        primary -> StudioColors.OnBadge
        selected -> StudioColors.Text
        else -> StudioColors.Muted
    }
    Box(
        modifier
            .height(36.dp)
            .background(background, shape)
            .then(if (primary) Modifier else Modifier.border(1.dp, StudioColors.BorderStrong, shape))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = textStyle(13.sp, textColor, if (primary) FontWeight.SemiBold else FontWeight.Medium))
    }
}

@Composable
internal fun NumberBadge(number: Int, color: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).background(color, CircleShape), contentAlignment = Alignment.Center) {
        BasicText(number.toString(), style = textStyle(12.sp, StudioColors.OnBadge, FontWeight.Bold))
    }
}

internal fun Modifier.dashedBorder(color: Color, width: Dp = 2.dp, radius: Dp = 4.dp): Modifier = drawBehind {
    val stroke = width.toPx()
    drawRoundRect(
        color = color,
        cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))),
    )
}
