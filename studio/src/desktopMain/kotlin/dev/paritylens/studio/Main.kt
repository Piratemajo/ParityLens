package dev.paritylens.studio

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import dev.paritylens.core.DEFAULT_STUDIO_PORT
import dev.paritylens.core.PROBE_PATH
import dev.paritylens.core.VIEWER_PATH
import dev.paritylens.server.StudioState
import dev.paritylens.server.localNetworkAddresses
import dev.paritylens.server.startStudioServer
import dev.paritylens.studio.i18n.Language
import dev.paritylens.studio.ui.StudioApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import java.util.prefs.Preferences

fun main(args: Array<String>) {
    val port = System.getenv("PARITY_PORT")?.toIntOrNull() ?: DEFAULT_STUDIO_PORT
    val state = StudioState()
    val server = startStudioServer(state, port)
    val hosts = listOf("localhost") + localNetworkAddresses()
    val probeUrls = hosts.map { "ws://$it:$port$PROBE_PATH" }
    println("ParityLens Studio")
    probeUrls.forEach { println("  probes connect to  $it") }
    hosts.forEach { println("  web viewers use    ws://$it:$port$VIEWER_PATH") }

    val background = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    if (!System.getenv("PARITY_ADB").equals("off", ignoreCase = true)) {
        AdbAutoReverse(port).start(background)
    }

    if ("--headless" in args) {
        println("Headless mode: open http://localhost:$port/api/report for the JSON report.")
        Thread.currentThread().join()
        return
    }

    val ai = System.getenv("ANTHROPIC_API_KEY")?.takeIf { it.isNotBlank() }?.let { key ->
        AiExplainer(key, System.getenv("PARITY_AI_MODEL")?.takeIf { it.isNotBlank() } ?: AiExplainer.DEFAULT_MODEL)
    }
    val prefs = Preferences.userRoot().node("dev/paritylens/studio")
    val language = Language.fromCode(System.getenv("PARITY_LANG"))
        ?: Language.fromCode(prefs.get(LANGUAGE_KEY, null))
        ?: Language.Default

    application {
        Window(
            onCloseRequest = {
                ai?.close()
                background.cancel()
                server.stop(gracePeriodMillis = 200, timeoutMillis = 1_000)
                exitApplication()
            },
            title = "ParityLens Studio",
            state = rememberWindowState(width = 1440.dp, height = 900.dp),
        ) {
            StudioApp(
                source = LocalStudio(state),
                ai = ai,
                probeUrls = probeUrls,
                initialLanguage = language,
                onLanguageChange = { prefs.put(LANGUAGE_KEY, it.code) },
            )
        }
    }
}

private const val LANGUAGE_KEY = "language"
