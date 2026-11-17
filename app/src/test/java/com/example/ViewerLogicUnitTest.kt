package com.example

import com.example.data.remote.YouTubeUrlParser
import com.example.player.formatVcrCounter
import com.example.player.formatVcrTimecode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ViewerLogicUnitTest {

    @Test
    fun extractVideoId_supportsStandardAndShortUrls() {
        assertEquals(
            "dQw4w9WgXcQ",
            YouTubeUrlParser.extractVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        )
        assertEquals(
            "dQw4w9WgXcQ",
            YouTubeUrlParser.extractVideoId("https://m.youtube.com/watch?v=dQw4w9WgXcQ&t=42s")
        )
        assertEquals(
            "dQw4w9WgXcQ",
            YouTubeUrlParser.extractVideoId("https://youtu.be/dQw4w9WgXcQ?si=abc")
        )
        assertEquals(
            "dQw4w9WgXcQ",
            YouTubeUrlParser.extractVideoId("https://www.youtube.com/shorts/dQw4w9WgXcQ")
        )
        assertEquals(
            "dQw4w9WgXcQ",
            YouTubeUrlParser.extractVideoId("dQw4w9WgXcQ")
        )
    }

    @Test
    fun extractVideoId_returnsNullForSearchQueries() {
        assertNull(YouTubeUrlParser.extractVideoId("lofi synthwave beats"))
        assertNull(YouTubeUrlParser.extractVideoId("   "))
    }

    @Test
    fun formatVcrTimecode_formatsMinutesAndHours() {
        assertEquals("00:00", formatVcrTimecode(0.0))
        assertEquals("01:05", formatVcrTimecode(65.9))
        assertEquals("01:01:05", formatVcrTimecode(3665.0))
        assertEquals("0010", formatVcrCounter(4.0))
    }
}
