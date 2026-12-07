package dev.paritylens.studio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.paritylens.core.DiffReport
import dev.paritylens.core.Difference
import dev.paritylens.core.ParityJson
import dev.paritylens.studio.AiExplainer
import kotlinx.coroutines.launch

@Composable
internal fun DiffPanel(
    report: DiffReport?,
    selectedDiff: Int,
    onSelectDiff: (Int) -> Unit,
    ai: AiExplainer?,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    Row(modifier) {
        Box(Modifier.width(1.dp).fillMaxHeight().background(StudioColors.Border))
        Column(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(StudioColors.Surface)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(strings.differences, style = textStyle(15.sp, weight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                if (report != null) {
                    BasicText(
                        strings.foundAndMatching(report.differences.size, report.matchingTags.size),
                        style = textStyle(12.sp, StudioColors.Muted),
                    )
                }
            }

            when {
                report == null -> BasicText(
                    strings.pickTwoDevices,
                    style = textStyle(13.sp, StudioColors.Muted, lineHeight = 20.sp),
                )
                report.differences.isEmpty() -> BasicText(
                    strings.noDifferences,
                    style = textStyle(13.sp, StudioColors.Muted, lineHeight = 20.sp),
                )
                else -> {
                    report.differences.forEachIndexed { index, difference ->
                        DifferenceCard(index + 1, difference, report, selected = index == selectedDiff, onClick = { onSelectDiff(index) })
                    }
                    report.differences.getOrNull(selectedDiff)?.let { focus ->
                        ExplainCard(selectedDiff + 1, focus, report, ai)
                    }
                }
            }

            if (report != null) {
                StudioButton(
                    strings.copyJsonReport,
                    onClick = {
                        val json = ParityJson.json.encodeToString(DiffReport.serializer(), report)
                        copyToClipboard(json)
                    },
                )
            }
        }
    }
}

@Composable
private fun DifferenceCard(number: Int, difference: Difference, report: DiffReport, selected: Boolean, onClick: () -> Unit) {
    val strings = LocalStrings.current
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .background(StudioColors.Raised, shape)
            .border(1.dp, if (selected) severityColor(difference.severity) else StudioColors.BorderStrong, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
    ) {
        NumberBadge(number, severityColor(difference.severity))
        Spacer(Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BasicText(difference.tag, style = textStyle(12.sp, StudioColors.AccentSoft, mono = true))
            BasicText(
                strings.describe(difference, strings.platform(report.baseline.platform), strings.platform(report.other.platform)),
                style = textStyle(14.sp, lineHeight = 20.sp),
            )
            BasicText(
                "${strings.kind(difference.kind)} · ${strings.severity(difference.severity)}",
                style = textStyle(12.sp, StudioColors.Muted),
            )
        }
    }
}

private sealed interface AiState {
    data object Idle : AiState
    data object Loading : AiState
    data class Done(val text: String) : AiState
    data class Failed(val message: String) : AiState
}

@Composable
private fun ExplainCard(number: Int, focus: Difference, report: DiffReport, ai: AiExplainer?) {
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    // Reset on language change so the answer matches the UI.
    var aiState by remember(focus, report, strings.language) { mutableStateOf<AiState>(AiState.Idle) }
    val shape = RoundedCornerShape(12.dp)

    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .background(StudioColors.AiSurface, shape)
            .border(1.dp, StudioColors.Accent, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BasicText(strings.explainTitle(number), style = textStyle(14.sp, weight = FontWeight.SemiBold))
        BasicText(strings.hint(focus.kind), style = textStyle(13.sp, StudioColors.TextSoft, lineHeight = 20.sp))

        when (val state = aiState) {
            AiState.Idle -> Unit
            AiState.Loading -> BasicText(strings.asking(ai?.model.orEmpty()), style = textStyle(13.sp, StudioColors.Muted))
            is AiState.Done -> BasicText(
                state.text,
                style = textStyle(13.sp, StudioColors.Text, lineHeight = 20.sp),
                modifier = Modifier.fillMaxWidth().background(StudioColors.Background, RoundedCornerShape(8.dp)).padding(12.dp),
            )
            is AiState.Failed -> BasicText(state.message, style = textStyle(12.sp, StudioColors.Major, lineHeight = 18.sp))
        }

        if (ai != null) {
            StudioButton(
                if (aiState is AiState.Done) strings.askAgain else strings.askAi,
                primary = true,
                enabled = aiState != AiState.Loading,
                onClick = {
                    aiState = AiState.Loading
                    scope.launch {
                        aiState = ai.explain(report, focus, strings.language.englishName).fold(
                            onSuccess = { AiState.Done(it) },
                            onFailure = { AiState.Failed(it.message ?: strings.aiFailed) },
                        )
                    }
                },
            )
        } else {
            BasicText(
                strings.aiKeyHint,
                style = textStyle(12.sp, StudioColors.Muted, lineHeight = 18.sp),
            )
        }
    }
}
