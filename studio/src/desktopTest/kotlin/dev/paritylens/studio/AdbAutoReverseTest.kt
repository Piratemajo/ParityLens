package dev.paritylens.studio

import dev.paritylens.studio.AdbAutoReverse.AdbDevice
import dev.paritylens.studio.AdbAutoReverse.Companion.findAdb
import dev.paritylens.studio.AdbAutoReverse.Companion.hasReverse
import dev.paritylens.studio.AdbAutoReverse.Companion.parseAdbDevices
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AdbAutoReverseTest {

    @Test
    fun parsesAdbDevices() {
        val output = """
            * daemon not running; starting now at tcp:5037
            * daemon started successfully
            List of devices attached
            emulator-5554	device
            R58M12ABCDE	unauthorized
            192.168.1.30:5555	device product:x model:Pixel_8

        """.trimIndent()
        assertEquals(
            listOf(
                AdbDevice("emulator-5554", "device"),
                AdbDevice("R58M12ABCDE", "unauthorized"),
                AdbDevice("192.168.1.30:5555", "device"),
            ),
            parseAdbDevices(output),
        )
        assertTrue(parseAdbDevices("List of devices attached\n\n").isEmpty())
    }

    @Test
    fun detectsAnExistingReverse() {
        assertTrue(hasReverse("UsbFfs tcp:8737 tcp:8737\n", 8737))
        assertTrue(hasReverse("emulator-5554 tcp:8737 tcp:8737", 8737))
        assertFalse(hasReverse("emulator-5554 tcp:9000 tcp:9000", 8737))
        assertFalse(hasReverse("", 8737))
    }

    @Test
    fun findsAdbFromLocalPropertiesAndEnvironment() {
        val root = Files.createTempDirectory("parity-adb").toFile()
        try {
            val sdk = File(root, "sdk").apply { File(this, "platform-tools").mkdirs() }
            val adb = File(sdk, "platform-tools/adb").apply { writeText("") }
            val project = File(root, "project").apply { mkdirs() }
            val module = File(project, "studio").apply { mkdirs() }
            File(project, "local.properties").writeText("sdk.dir=" + sdk.absolutePath.replace("\\", "\\\\").replace(":", "\\:"))

            val fromLocalProperties = findAdb(env = { null }, home = root.path, isWindows = false, workingDir = module)
            assertEquals(adb.absolutePath, fromLocalProperties)

            val fromEnv = findAdb(env = { if (it == "ANDROID_HOME") sdk.path else null }, home = root.path, isWindows = false, workingDir = root)
            assertEquals(adb.absolutePath, fromEnv)

            assertNull(findAdb(env = { null }, home = root.path, isWindows = false, workingDir = root))
        } finally {
            root.deleteRecursively()
        }
    }
}

class AdbAutoReverseLoopTest {

    @Test
    fun setsUpReverseOnceAndAgainAfterItIsLost() = kotlinx.coroutines.runBlocking {
        if (System.getProperty("os.name").startsWith("Windows", ignoreCase = true)) return@runBlocking
        val dir = Files.createTempDirectory("fake-adb").toFile()
        val state = File(dir, "reversed")
        val calls = File(dir, "calls")
        val adb = File(dir, "adb").apply {
            writeText(
                """
                #!/bin/sh
                echo "${'$'}*" >> "${calls.path}"
                case "${'$'}*" in
                  devices) printf 'List of devices attached\nemulator-5554\tdevice\n' ;;
                  *"reverse --list"*) [ -f "${state.path}" ] && echo "emulator-5554 tcp:8737 tcp:8737" ;;
                  *"reverse tcp:8737 tcp:8737"*) touch "${state.path}" ;;
                esac
                exit 0
                """.trimIndent() + "\n",
            )
            setExecutable(true)
        }
        val logs = java.util.Collections.synchronizedList(mutableListOf<String>())
        val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO)
        try {
            AdbAutoReverse(8737, adb.path, logs::add).start(scope)
            kotlinx.coroutines.withTimeout(5_000) { while (!state.exists()) kotlinx.coroutines.delay(50) }
            // Simulate an emulator restart.
            state.delete()
            kotlinx.coroutines.withTimeout(10_000) { while (!state.exists()) kotlinx.coroutines.delay(50) }
            assertEquals(2, logs.count { "adb reverse ready on emulator-5554" in it }, logs.toString())
            assertEquals(2, calls.readLines().count { it == "-s emulator-5554 reverse tcp:8737 tcp:8737" })
        } finally {
            scope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
            dir.deleteRecursively()
        }
    }
}
