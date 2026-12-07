package dev.paritylens.studio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.paritylens.core.DiffEngine
import dev.paritylens.studio.AiExplainer
import dev.paritylens.studio.StudioSource
import dev.paritylens.studio.i18n.Language
import dev.paritylens.studio.screens

internal enum class CompareMode { SideBySide, Overlay }

data class ViewerStatus(val host: String, val connected: Boolean)

/**
 * Shared by the desktop host and the web viewer.
 *
 * @param ai null in the web viewer.
 * @param viewer null on the host.
 */
@Composable
fun StudioApp(
    source: StudioSource,
    ai: AiExplainer?,
    probeUrls: List<String>,
    viewer: ViewerStatus? = null,
    initialLanguage: Language = Language.Default,
    onLanguageChange: (Language) -> Unit = {},
) {
    var language by remember { mutableStateOf(initialLanguage) }
    CompositionLocalProvider(LocalStrings provides language.strings) {
        StudioContent(
            source = source,
            ai = ai,
            probeUrls = probeUrls,
            viewer = viewer,
            language = language,
            onLanguageChange = {
                language = it
                onLanguageChange(it)
            },
        )
    }
}

@Composable
private fun StudioContent(
    source: StudioSource,
    ai: AiExplainer?,
    probeUrls: List<String>,
    viewer: ViewerStatus?,
    language: Language,
    onLanguageChange: (Language) -> Unit,
) {
    val strings = LocalStrings.current
    val sessions by source.sessions.collectAsState()
    var picked by remember { mutableStateOf(emptyList<String>()) }
    var selectedScreen by remember { mutableStateOf<String?>(null) }
    var selectedDiff by remember { mutableStateOf(0) }
    var mode by remember { mutableStateOf(CompareMode.SideBySide) }

    // The user's picks first, then connection order.
    val pair = (picked.filter { it in sessions } + sessions.keys.filter { it !in picked }).take(2)
    val idA = pair.getOrNull(0)
    val idB = pair.getOrNull(1)
    val sessionA = idA?.let { sessions[it] }
    val sessionB = idB?.let { sessions[it] }

    val screens = sessions.screens()
    val screen = selectedScreen?.takeIf { it in screens } ?: screens.firstOrNull()
    val snapshotA = screen?.let { sessionA?.snapshots?.get(it) }
    val snapshotB = screen?.let { sessionB?.snapshots?.get(it) }
    val report = remember(snapshotA, snapshotB) {
        if (snapshotA != null && snapshotB != null) DiffEngine.compare(snapshotA, snapshotB) else null
    }
    val issueCounts = screens.associateWith { s ->
        val a = sessionA?.snapshots?.get(s)
        val b = sessionB?.snapshots?.get(s)
        if (a != null && b != null) DiffEngine.compare(a, b).differences.size else null
    }

    Column(Modifier.fillMaxSize().background(StudioColors.Background)) {
        TopBar(
            sessions = sessions.values.toList(),
            idA = idA,
            idB = idB,
            mode = mode,
            onModeChange = { mode = it },
            onDeviceClick = { id ->
                // A or B: swap. Anything else becomes B.
                picked = if (id == idA || id == idB) listOfNotNull(idB, idA) else listOfNotNull(idA, id)
                selectedDiff = 0
            },
            onCaptureAll = { source.requestCaptureAll() },
            badge = when {
                viewer == null -> strings.badgeStudio
                viewer.connected -> strings.badgeWebViewer
                else -> strings.badgeWebViewerOffline
            },
            language = language,
            onLanguageChange = onLanguageChange,
        )

        if (sessions.isEmpty()) {
            val message = if (viewer != null && !viewer.connected) strings.lookingForHost(viewer.host) else strings.waitingForDevices
            EmptyState(message, probeUrls, Modifier.fillMaxSize())
            return@Column
        }

        Row(Modifier.fillMaxWidth().weight(1f)) {
            ScreenList(
                screens = screens,
                selected = screen,
                issueCounts = issueCounts,
                probeUrls = probeUrls,
                onSelect = { selectedScreen = it; selectedDiff = 0 },
                modifier = Modifier.width(230.dp).fillMaxHeight(),
            )
            CompareArea(
                source = source,
                screen = screen,
                snapshotA = snapshotA,
                snapshotB = snapshotB,
                imageVersionA = screen?.let { sessionA?.imageVersions?.get(it) },
                imageVersionB = screen?.let { sessionB?.imageVersions?.get(it) },
                report = report,
                selectedDiff = selectedDiff,
                mode = mode,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            DiffPanel(
                report = report,
                selectedDiff = selectedDiff,
                onSelectDiff = { selectedDiff = it },
                ai = ai,
                modifier = Modifier.width(380.dp).fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun EmptyState(message: String, probeUrls: List<String>, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BasicText(message, style = textStyle(20.sp, weight = FontWeight.SemiBold))
            BasicText(
                "${strings.emptyHint}\n${strings.demoLabel} ./gradlew :demo:run  ·  ./gradlew :androidApp:installDebug",
                style = textStyle(14.sp, StudioColors.Muted, lineHeight = 22.sp).copy(textAlign = TextAlign.Center),
            )
            Column(Modifier.padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                BasicText(strings.probesConnectTo, style = textStyle(12.sp, StudioColors.Muted))
                probeUrls.forEach { BasicText(it, style = textStyle(13.sp, StudioColors.AccentSoft, mono = true)) }
            }
        }
    }
}
