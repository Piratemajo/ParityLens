package dev.paritylens.server

import dev.paritylens.core.DEFAULT_STUDIO_PORT
import dev.paritylens.core.PROBE_PATH
import dev.paritylens.core.VIEWER_PATH
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer

/** Headless host, e.g. for CI. Usage: `parity-server [port]` */
fun main(args: Array<String>) {
    val port = args.firstOrNull()?.toIntOrNull() ?: DEFAULT_STUDIO_PORT
    println("ParityLens server (native)")
    println("  probes connect to  ws://<this machine>:$port$PROBE_PATH")
    println("  web viewers use    ws://<this machine>:$port$VIEWER_PATH")
    println("  JSON report        http://localhost:$port/api/report")
    embeddedServer(CIO, port = port, host = "0.0.0.0") { studioModule(StudioState()) }.start(wait = true)
}
