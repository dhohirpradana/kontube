package com.leplay.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fixtures are trimmed copies of real YouTube responses. */
class MembershipParseTest {
    private val fixtures = JSONObject(javaClass.classLoader!!.getResource("membership.json")!!.readText())

    @Test fun joinButtonIsFoundRegardlessOfLanguage() {
        assertEquals("Gabung", Membership.channelJoinLabel(fixtures.getJSONObject("channelWithJoin")))
        assertEquals("Join", Membership.watchJoinLabel(fixtures.getJSONObject("watchMembershipButton")))
    }

    @Test fun channelWithoutMembershipHasNoJoinButton() {
        assertNull(Membership.channelJoinLabel(fixtures.getJSONObject("channelWithoutJoin")))
    }

    @Test fun membersOnlyVideosAreListedOnlyWhenAskedFor() {
        val root = fixtures.getJSONObject("membersPlaylist")
        assertTrue(InnerTube.parseFeed(root).videos.isEmpty())
        val videos = InnerTube.parseFeed(root, includeMembersOnly = true).videos
        assertEquals(3, videos.size)
        assertTrue(videos.all { it.title.isNotBlank() && it.durationSec > 0 })
    }

    @Test fun membersOnlyRefusalIsRecognised() {
        assertTrue(Membership.isMembersOnlyRefusal(fixtures.getJSONObject("refusedPlayer")))
        assertFalse(Membership.isMembersOnlyRefusal(JSONObject("""{"playabilityStatus":{"status":"UNPLAYABLE","reason":"Private"}}""")))
    }

    @Test fun joinUrls() {
        val id = "UCXuqSBlHAE6Xw-yeJA0Tunw"
        assertEquals("https://www.youtube.com/channel/$id/join", Membership.joinUrl("https://www.youtube.com/channel/$id?x=1"))
        assertEquals("https://www.youtube.com/@LinusTechTips/join", Membership.joinUrl("https://www.youtube.com/@LinusTechTips/videos"))
        assertNull(Membership.joinUrl("https://evil.example/https://www.youtube.com/channel/$id"))
        assertNull(Membership.joinUrl(null))
        assertEquals("UUMOXuqSBlHAE6Xw-yeJA0Tunw", Membership.videosPlaylistId(id))
    }

    @Test fun formatsWithoutAddressAreNotPlayable() {
        fun player(format: String) =
            JSONObject("""{"playabilityStatus":{"status":"OK"},"streamingData":{"adaptiveFormats":[$format]}}""")
        assertFalse(PlayerFallback.isPlayable(player("""{"itag":137}""")))
        assertTrue(PlayerFallback.isPlayable(player("""{"itag":137,"url":"https://x"}""")))
        assertTrue(PlayerFallback.isPlayable(player("""{"itag":137,"signatureCipher":"s=1"}""")))
    }
}
