package dev.paritylens.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.paritylens.probe.ParityConfig
import dev.paritylens.probe.ParityProbe

private enum class Screen { Login, Home }

@Composable
fun DemoApp(config: ParityConfig = ParityConfig()) {
    var screen by remember { mutableStateOf(Screen.Login) }
    var fixed by remember { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxSize()
            .background(DemoColors.Background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        ParityProbe(
            screen = screen.name,
            config = config,
            captureKey = fixed,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                Modifier.fillMaxSize().background(DemoColors.Background).verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(horizontal = 28.dp, vertical = 40.dp)) {
                    when (screen) {
                        Screen.Login -> LoginScreen(
                            quirks = if (fixed) Quirks.None else platformQuirks,
                            onSignIn = { screen = Screen.Home },
                        )
                        Screen.Home -> HomeScreen(onSignOut = { screen = Screen.Login })
                    }
                    Spacer(Modifier.height(32.dp))
                    Toggle("Apply fixes (demo)", checked = fixed, onToggle = { fixed = !fixed })
                }
            }
        }
    }
}
