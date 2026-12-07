package dev.paritylens.studio

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.websocket.WebSockets

internal actual fun createHttpClient(): HttpClient = HttpClient(CIO) {
    install(WebSockets)
    install(HttpTimeout)
}
