package dev.paritylens.studio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import dev.paritylens.core.DEFAULT_STUDIO_PORT
import dev.paritylens.core.PROBE_PATH
import dev.paritylens.studio.i18n.Language
import dev.paritylens.studio.ui.StudioApp
import dev.paritylens.studio.ui.ViewerStatus

/** Mirrors a Studio host. Query params: `host` (default localhost:8737), `lang`. */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val host = queryParameter("host")?.takeIf { it.isNotBlank() } ?: "localhost:$DEFAULT_STUDIO_PORT"
    val language = Language.fromCode(queryParameter("lang"))
        ?: Language.fromCode(loadSetting(LANGUAGE_KEY))
        ?: Language.Default
    val studio = RemoteStudio(host)
    studio.start()
    ComposeViewport {
        WebStudio(studio, language)
    }
}

@Composable
private fun WebStudio(studio: RemoteStudio, language: Language) {
    val connected by studio.connected.collectAsState()
    StudioApp(
        source = studio,
        ai = null,
        probeUrls = listOf("ws://${studio.host}$PROBE_PATH"),
        viewer = ViewerStatus(studio.host, connected),
        initialLanguage = language,
        onLanguageChange = { saveSetting(LANGUAGE_KEY, it.code) },
    )
}

private const val LANGUAGE_KEY = "parity-lens.language"

private fun queryParameter(name: String): String? =
    locationSearch().removePrefix("?").split('&')
        .map { it.split('=', limit = 2) }
        .firstOrNull { it.first() == name }
        ?.getOrNull(1)
        ?.let(::decodeUriComponent)

private fun locationSearch(): String = js("window.location.search")

private fun decodeUriComponent(value: String): String = js("decodeURIComponent(value)")

// localStorage throws in some private modes.
private fun loadSetting(key: String): String? =
    js("(() => { try { return window.localStorage.getItem(key); } catch (e) { return null; } })()")

private fun saveSetting(key: String, value: String): Unit =
    js("(() => { try { window.localStorage.setItem(key, value); } catch (e) {} })()")
