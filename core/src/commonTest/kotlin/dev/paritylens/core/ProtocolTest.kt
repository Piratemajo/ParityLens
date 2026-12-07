package dev.paritylens.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProtocolTest {

    private val device = DeviceInfo("id-1", Platform.IOS, "iPhone 15")

    @Test
    fun probeMessagesRoundTrip() {
        val snapshot = ScreenSnapshot(
            screen = "Login",
            device = device,
            rootWidth = 390f,
            rootHeight = 844f,
            nodes = listOf(NodeSnapshot("title", Bounds(1f, 2f, 3f, 4f), lineCount = 2)),
            imagePngBase64 = byteArrayOf(1, 2, 3).toBase64(),
            capturedAtMillis = 42,
        )
        for (message in listOf(ProbeMessage.Hello(device), ProbeMessage.Snapshot(snapshot))) {
            assertEquals(message, ParityJson.decodeProbe(ParityJson.encode(message)))
        }
    }

    @Test
    fun usesTypeDiscriminator() {
        val text = ParityJson.encode(StudioMessage.Capture)
        assertTrue("\"type\":\"capture\"" in text, text)
        assertEquals(StudioMessage.Capture, ParityJson.decodeStudio(text))
    }

    @Test
    fun ignoresUnknownFieldsFromNewerProbes() {
        val text = """{"type":"hello","device":{"id":"x","platform":"ANDROID","name":"Pixel"},"protocolVersion":1,"future":true}"""
        val hello = ParityJson.decodeProbe(text) as ProbeMessage.Hello
        assertEquals(Platform.ANDROID, hello.device.platform)
    }

    @Test
    fun base64RoundTrip() {
        val bytes = ByteArray(256) { it.toByte() }
        assertTrue(bytes.contentEquals(bytes.toBase64().decodeBase64()))
    }
}
