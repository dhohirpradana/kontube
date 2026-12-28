package com.leplay.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test


class CommentFeedParseTest {
    private val page = JSONObject(javaClass.classLoader!!.getResource("comments.json")!!.readText())

    @Test fun threadsWithAuthorsAndAvatars() {
        val parsed = CommentFeed.parsePage(page)
        assertEquals(20, parsed.comments.size)
        val first = parsed.comments.first()
        assertEquals("UgxFmxXwREkYrlxxXqN4AaABAg", first.id)
        assertEquals("@elbownio5820", first.author)
        assertEquals("UCAHtFmjxglaQb3TPPanpogw", first.channelId)
        assertTrue(first.avatar!!.startsWith("https://yt3.ggpht.com/"))
        assertTrue(first.text.startsWith("“Well you see thermal conductivity"))
        assertEquals(5400, first.likes)
        // Translated to the app language, Indonesian unless changed.
        assertEquals("6 tahun yang lalu", first.ago)
        assertEquals(20, first.replyCount)
        assertNotNull(first.repliesToken)
        assertTrue(parsed.comments.all { it.avatar != null && it.author.startsWith("@") })
    }

    @Test fun countAndNextPage() {
        val parsed = CommentFeed.parsePage(page)
        assertEquals(7983, parsed.total)
        assertNotNull(parsed.next)
    }

    @Test fun totalInEveryLanguage() {
        assertEquals(312, CommentFeed.parseTotal("312 Komentar"))
        assertEquals(5288, CommentFeed.parseTotal("5.288 Komentar"))
        assertEquals(10_643_496, CommentFeed.parseTotal("10.643.496 Komentar"))
        assertEquals(10_643_496, CommentFeed.parseTotal("10,643,496 Comments"))
        assertEquals(10_643_496, CommentFeed.parseTotal("1,06,43,496 टिप्पणियां"))
        assertEquals(10_643_496, CommentFeed.parseTotal("10\u202f643\u202f496\u00a0commentaires"))
        assertEquals(5288, CommentFeed.parseTotal("댓글 5,288개"))
        assertEquals(0, CommentFeed.parseTotal("0 Komentar"))
        assertNull(CommentFeed.parseTotal("Komentar"))
    }

    @Test fun feedTitleIsTheName() {
        val xml = """<?xml version="1.0"?><feed><id>yt:channel:x</id><title>Tom &amp; Jerry&#39;s</title><author><name>x</name></author>"""
        assertEquals("Tom & Jerry's", ChannelNames.parseTitle(xml))
    }
}
