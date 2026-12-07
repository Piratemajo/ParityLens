package dev.paritylens.demo

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Kotlin Notes (ParityLens demo)",
        state = rememberWindowState(width = 900.dp, height = 820.dp),
    ) {
        DemoApp()
    }
}
