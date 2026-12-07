package dev.paritylens.studio

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.Properties
import java.util.concurrent.TimeUnit

/**
 * Keeps `adb reverse` set on every connected device. It gets dropped whenever a device
 * reconnects or the emulator or adb server restarts, so we poll. `PARITY_ADB=off` disables it.
 */
class AdbAutoReverse(
    private val port: Int,
    private val adb: String? = findAdb(),
    private val log: (String) -> Unit = ::println,
) {
    fun start(scope: CoroutineScope): Job? {
        val adb = adb ?: run {
            log("  adb not found: forward the port yourself with  adb reverse tcp:$port tcp:$port")
            return null
        }
        log("  adb found: Android devices are connected automatically ($adb)")
        return scope.launch(Dispatchers.IO) {
            val warned = mutableSetOf<String>()
            while (isActive) {
                val devices = run(adb, "devices")?.let(::parseAdbDevices).orEmpty()
                for (device in devices) {
                    when (device.state) {
                        "device" -> {
                            val list = run(adb, "-s", device.serial, "reverse", "--list").orEmpty()
                            if (!hasReverse(list, port) && run(adb, "-s", device.serial, "reverse", "tcp:$port", "tcp:$port") != null) {
                                log("  adb reverse ready on ${device.serial}")
                            }
                        }
                        "unauthorized" -> if (warned.add(device.serial)) {
                            log("  ${device.serial}: accept the \"Allow USB debugging?\" prompt on the device")
                        }
                    }
                }
                delay(POLL_MILLIS)
            }
        }
    }

    private fun run(vararg command: String): String? = try {
        val process = ProcessBuilder(*command).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().readText()
        if (process.waitFor(10, TimeUnit.SECONDS) && process.exitValue() == 0) output else null
    } catch (_: Exception) {
        null
    }

    data class AdbDevice(val serial: String, val state: String)

    companion object {
        private const val POLL_MILLIS = 3_000L

        fun parseAdbDevices(output: String): List<AdbDevice> =
            output.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("List of devices") && !it.startsWith("*") }
                .mapNotNull { line ->
                    val parts = line.split(Regex("\\s+"))
                    if (parts.size >= 2) AdbDevice(parts[0], parts[1]) else null
                }
                .toList()

        fun hasReverse(listOutput: String, port: Int): Boolean =
            listOutput.lineSequence().any { "tcp:$port tcp:$port" in it }

        /** ANDROID_HOME, ANDROID_SDK_ROOT, local.properties, the default SDK dir, then PATH. */
        fun findAdb(
            env: (String) -> String? = System::getenv,
            home: String = System.getProperty("user.home"),
            isWindows: Boolean = System.getProperty("os.name").startsWith("Windows", ignoreCase = true),
            workingDir: File = File("").absoluteFile,
        ): String? {
            val executable = if (isWindows) "adb.exe" else "adb"
            val sdkDirs = buildList {
                env("ANDROID_HOME")?.let(::add)
                env("ANDROID_SDK_ROOT")?.let(::add)
                // Gradle runs us from studio/.
                listOf(workingDir, workingDir.parentFile).filterNotNull().forEach { dir ->
                    sdkDirFrom(File(dir, "local.properties"))?.let(::add)
                }
                when {
                    isWindows -> env("LOCALAPPDATA")?.let { add("$it\\Android\\Sdk") }
                    File("$home/Library/Android/sdk").exists() -> add("$home/Library/Android/sdk")
                    else -> add("$home/Android/Sdk")
                }
            }
            sdkDirs.map { File(File(it, "platform-tools"), executable) }
                .firstOrNull { it.isFile }
                ?.let { return it.absolutePath }
            return env("PATH").orEmpty().split(File.pathSeparatorChar)
                .map { File(it, executable) }
                .firstOrNull { it.isFile }
                ?.absolutePath
        }

        private fun sdkDirFrom(file: File): String? {
            if (!file.isFile) return null
            return runCatching { Properties().apply { file.inputStream().use(::load) }.getProperty("sdk.dir") }.getOrNull()
        }
    }
}
