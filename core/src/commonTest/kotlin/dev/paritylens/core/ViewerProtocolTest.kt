package dev.paritylens.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ViewerProtocolTest {

    @Test
    fun hostMessagesRoundTrip() {
        val message = HostMessage.Sessions(
            listOf(DeviceSession(DeviceInfo("x", Platform.WEB, "Browser"), online = true, snapshots = emptyMap())),
        )
        val text = ViewerJson.encode(message)
        assertTrue("\"type\":\"sessions\"" in text, text)
        assertEquals(message, ViewerJson.decodeHost(text))
    }

    @Test
    fun sessionsWithoutImageVersionsStillDecode() {
        val text = """{"type":"sessions","sessions":[{"info":{"id":"x","platform":"IOS","name":"iPhone"},"online":false,"snapshots":{}}]}"""
        val session = (ViewerJson.decodeHost(text) as HostMessage.Sessions).sessions.single()
        assertTrue(session.imageVersions.isEmpty())
    }

    @Test
    fun snapshotAnnouncesAFollowingImage() {
        val snapshot = ScreenSnapshot("Login", DeviceInfo("x", Platform.ANDROID, "Pixel"), 1f, 1f, emptyList(), capturedAtMillis = 1)
        val message = ProbeMessage.Snapshot(snapshot, imageFollows = true)
        assertEquals(message, ParityJson.decodeProbe(ParityJson.encode(message)))
        val legacy = ParityJson.encode(ProbeMessage.Snapshot(snapshot)).replace(",\"imageFollows\":false", "")
        assertEquals(false, (ParityJson.decodeProbe(legacy) as ProbeMessage.Snapshot).imageFollows)
    }

    @Test
    fun viewerMessagesRoundTrip() {
        val text = ViewerJson.encode(ViewerMessage.CaptureAll)
        assertEquals(ViewerMessage.CaptureAll, ViewerJson.decodeViewer(text))
    }
}
