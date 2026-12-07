package dev.paritylens.studio

import io.ktor.client.HttpClient

/** Must install WebSockets and HttpTimeout. */
internal expect fun createHttpClient(): HttpClient
