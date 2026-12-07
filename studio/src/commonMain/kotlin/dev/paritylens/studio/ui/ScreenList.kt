package dev.paritylens.studio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun ScreenList(
    screens: List<String>,
    selected: String?,
    issueCounts: Map<String, Int?>,
    probeUrls: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    Row(modifier) {
        Column(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 12.dp, vertical = 20.dp)) {
            BasicText(
                strings.screensHeader,
                style = textStyle(11.sp, StudioColors.Muted, FontWeight.SemiBold),
                modifier = Modifier.padding(start = 10.dp, bottom = 8.dp),
            )
            if (screens.isEmpty()) {
                BasicText(
                    strings.noCapturesYet,
                    style = textStyle(13.sp, StudioColors.Muted),
                    modifier = Modifier.padding(10.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                screens.forEach { screen ->
                    val isSelected = screen == selected
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(if (isSelected) StudioColors.Raised else StudioColors.Background, RoundedCornerShape(8.dp))
                            .clickable(role = Role.Tab, onClick = { onSelect(screen) })
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(
                            screen,
                            style = textStyle(14.sp, if (isSelected) StudioColors.Text else StudioColors.TextSoft, if (isSelected) FontWeight.Medium else FontWeight.Normal),
                            modifier = Modifier.weight(1f),
                        )
                        when (val count = issueCounts[screen]) {
                            null -> BasicText(strings.oneSideOnly, style = textStyle(12.sp, StudioColors.Muted))
                            0 -> BasicText(strings.matches, style = textStyle(12.sp, StudioColors.Muted))
                            else -> BasicText(
                                count.toString(),
                                style = textStyle(12.sp, StudioColors.OnBadge, FontWeight.SemiBold),
                                modifier = Modifier.background(StudioColors.Major, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.fillMaxWidth().padding(vertical = 12.dp).background(StudioColors.Border).padding(top = 1.dp))
            BasicText(strings.probesConnectTo, style = textStyle(12.sp, StudioColors.Muted), modifier = Modifier.padding(horizontal = 10.dp))
            probeUrls.forEach {
                BasicText(it, style = textStyle(11.sp, StudioColors.AccentSoft, mono = true), modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp))
            }
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(StudioColors.Border))
    }
}
