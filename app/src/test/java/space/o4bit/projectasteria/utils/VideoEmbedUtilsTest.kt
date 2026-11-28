package space.o4bit.projectasteria.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoEmbedUtilsTest {

    @Test
    fun testNormalizeUrl() {
        assertEquals("https://example.com", VideoEmbedUtils.normalizeUrl("http://example.com"))
        assertEquals("https://example.com/video", VideoEmbedUtils.normalizeUrl("//example.com/video"))
        assertEquals("https://example.com?a=1&b=2", VideoEmbedUtils.normalizeUrl("https://example.com?a=1&amp;b=2"))
        assertEquals("", VideoEmbedUtils.normalizeUrl(null))
        assertEquals("", VideoEmbedUtils.normalizeUrl("   "))
    }

    @Test
    fun testExtractYouTubeVideoId() {
        val embedUrl = "https://www.youtube.com/embed/dQw4w9WgXcQ?rel=0"
        assertEquals("dQw4w9WgXcQ", VideoEmbedUtils.extractYouTubeVideoId(embedUrl))

        val watchUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        assertEquals("dQw4w9WgXcQ", VideoEmbedUtils.extractYouTubeVideoId(watchUrl))

        val watchWithExtraParams = "https://www.youtube.com/watch?feature=share&v=dQw4w9WgXcQ&t=30s"
        assertEquals("dQw4w9WgXcQ", VideoEmbedUtils.extractYouTubeVideoId(watchWithExtraParams))

        val youtuBeUrl = "https://youtu.be/dQw4w9WgXcQ?si=abcdef"
        assertEquals("dQw4w9WgXcQ", VideoEmbedUtils.extractYouTubeVideoId(youtuBeUrl))

        val noCookieUrl = "https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ"
        assertEquals("dQw4w9WgXcQ", VideoEmbedUtils.extractYouTubeVideoId(noCookieUrl))

        val mobileUrl = "https://m.youtube.com/watch?v=dQw4w9WgXcQ"
        assertEquals("dQw4w9WgXcQ", VideoEmbedUtils.extractYouTubeVideoId(mobileUrl))

        val shortsUrl = "https://youtube.com/shorts/dQw4w9WgXcQ"
        assertEquals("dQw4w9WgXcQ", VideoEmbedUtils.extractYouTubeVideoId(shortsUrl))

        val liveUrl = "https://www.youtube.com/live/dQw4w9WgXcQ?feature=share"
        assertEquals("dQw4w9WgXcQ", VideoEmbedUtils.extractYouTubeVideoId(liveUrl))

        val protocolRelativeUrl = "//www.youtube.com/embed/dQw4w9WgXcQ"
        assertEquals("dQw4w9WgXcQ", VideoEmbedUtils.extractYouTubeVideoId(protocolRelativeUrl))

        assertNull(VideoEmbedUtils.extractYouTubeVideoId("https://player.vimeo.com/video/123456789"))
        assertNull(VideoEmbedUtils.extractYouTubeVideoId(null))
        assertNull(VideoEmbedUtils.extractYouTubeVideoId(""))
    }

    @Test
    fun testExtractYouTubeStartTime() {
        assertEquals(30, VideoEmbedUtils.extractYouTubeStartTime("https://youtu.be/dQw4w9WgXcQ?t=30"))
        assertEquals(30, VideoEmbedUtils.extractYouTubeStartTime("https://youtu.be/dQw4w9WgXcQ?t=30s"))
        assertEquals(90, VideoEmbedUtils.extractYouTubeStartTime("https://youtube.com/watch?v=dQw4w9WgXcQ&t=1m30s"))
        assertEquals(3661, VideoEmbedUtils.extractYouTubeStartTime("https://youtube.com/watch?v=dQw4w9WgXcQ&t=1h1m1s"))
        assertEquals(45, VideoEmbedUtils.extractYouTubeStartTime("https://youtube.com/embed/dQw4w9WgXcQ?start=45"))
        assertNull(VideoEmbedUtils.extractYouTubeStartTime("https://youtube.com/watch?v=dQw4w9WgXcQ"))
        assertNull(VideoEmbedUtils.extractYouTubeStartTime(null))
    }

    @Test
    fun testExtractVimeoVideoId() {
        val playerUrl = "https://player.vimeo.com/video/123456789"
        assertEquals("123456789", VideoEmbedUtils.extractVimeoVideoId(playerUrl))

        val standardUrl = "https://vimeo.com/123456789"
        assertEquals("123456789", VideoEmbedUtils.extractVimeoVideoId(standardUrl))

        val channelUrl = "https://vimeo.com/channels/staffpicks/123456789"
        assertEquals("123456789", VideoEmbedUtils.extractVimeoVideoId(channelUrl))

        val manageUrl = "https://vimeo.com/manage/videos/123456789"
        assertEquals("123456789", VideoEmbedUtils.extractVimeoVideoId(manageUrl))

        val eventUrl = "https://vimeo.com/event/1234567"
        assertEquals("1234567", VideoEmbedUtils.extractVimeoVideoId(eventUrl))

        val unlistedPath = "https://vimeo.com/123456789/4a65b82a"
        assertEquals("123456789", VideoEmbedUtils.extractVimeoVideoId(unlistedPath))

        val protocolRelative = "//player.vimeo.com/video/123456789"
        assertEquals("123456789", VideoEmbedUtils.extractVimeoVideoId(protocolRelative))

        assertNull(VideoEmbedUtils.extractVimeoVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertNull(VideoEmbedUtils.extractVimeoVideoId(null))
        assertNull(VideoEmbedUtils.extractVimeoVideoId(""))
    }

    @Test
    fun testExtractVimeoPrivacyHash() {
        val unlistedUrl = "https://player.vimeo.com/video/123456789?h=4a65b82a"
        assertEquals("4a65b82a", VideoEmbedUtils.extractVimeoPrivacyHash(unlistedUrl))

        val unlistedPath = "https://vimeo.com/123456789/4a65b82a"
        assertEquals("4a65b82a", VideoEmbedUtils.extractVimeoPrivacyHash(unlistedPath))

        val standardUrl = "https://vimeo.com/123456789"
        assertNull(VideoEmbedUtils.extractVimeoPrivacyHash(standardUrl))
    }

    @Test
    fun testExtractVideoThumbnailUrl() {
        val ytThumb = VideoEmbedUtils.extractVideoThumbnailUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        assertEquals("https://img.youtube.com/vi/dQw4w9WgXcQ/hqdefault.jpg", ytThumb)

        val vimeoThumb = VideoEmbedUtils.extractVideoThumbnailUrl("https://player.vimeo.com/video/987654321")
        assertEquals("https://vumbnail.com/987654321.jpg", vimeoThumb)

        val protocolThumb = VideoEmbedUtils.extractVideoThumbnailUrl("//youtu.be/dQw4w9WgXcQ")
        assertEquals("https://img.youtube.com/vi/dQw4w9WgXcQ/hqdefault.jpg", protocolThumb)

        assertNull(VideoEmbedUtils.extractVideoThumbnailUrl("https://example.com/video.mp4"))
        assertNull(VideoEmbedUtils.extractVideoThumbnailUrl(null))
    }

    @Test
    fun testIsDirectVideoUrl() {
        assertTrue(VideoEmbedUtils.isDirectVideoUrl("https://apod.nasa.gov/apod/image/2405/solar_flare.mp4"))
        assertTrue(VideoEmbedUtils.isDirectVideoUrl("https://example.com/stream.m3u8"))
        assertTrue(VideoEmbedUtils.isDirectVideoUrl("https://example.com/clip.webm?token=abc"))
        assertTrue(VideoEmbedUtils.isDirectVideoUrl("https://example.com/movie.mov#t=10"))
        assertTrue(VideoEmbedUtils.isDirectVideoUrl("https://example.com/archive.avi"))
        assertTrue(VideoEmbedUtils.isDirectVideoUrl("https://example.com/live.ts"))
        assertTrue(VideoEmbedUtils.isDirectVideoUrl("//example.com/stream.mp4"))

        assertFalse(VideoEmbedUtils.isDirectVideoUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertFalse(VideoEmbedUtils.isDirectVideoUrl("https://player.vimeo.com/video/123456789"))
        assertFalse(VideoEmbedUtils.isDirectVideoUrl("https://apod.nasa.gov/apod/ap240501.html"))
        assertFalse(VideoEmbedUtils.isDirectVideoUrl(null))
        assertFalse(VideoEmbedUtils.isDirectVideoUrl(""))
    }

    @Test
    fun testFormatEmbedUrl() {
        val ytFormatted = VideoEmbedUtils.formatEmbedUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        assertEquals("https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ?autoplay=1&mute=0&playsinline=1&rel=0&enablejsapi=1&fs=1", ytFormatted)

        val ytWithTimestamp = VideoEmbedUtils.formatEmbedUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=45s")
        assertEquals("https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ?autoplay=1&mute=0&playsinline=1&rel=0&enablejsapi=1&fs=1&start=45", ytWithTimestamp)

        val vimeoFormatted = VideoEmbedUtils.formatEmbedUrl("https://vimeo.com/123456789")
        assertEquals("https://player.vimeo.com/video/123456789?autoplay=1&title=0&byline=0&portrait=0&playsinline=1", vimeoFormatted)

        val vimeoUnlisted = VideoEmbedUtils.formatEmbedUrl("https://player.vimeo.com/video/123456789?h=abcd123")
        assertEquals("https://player.vimeo.com/video/123456789?autoplay=1&title=0&byline=0&portrait=0&playsinline=1&h=abcd123", vimeoUnlisted)

        val vimeoUnlistedPath = VideoEmbedUtils.formatEmbedUrl("https://vimeo.com/123456789/abcd123")
        assertEquals("https://player.vimeo.com/video/123456789?autoplay=1&title=0&byline=0&portrait=0&playsinline=1&h=abcd123", vimeoUnlistedPath)

        val httpUpgrade = VideoEmbedUtils.formatEmbedUrl("http://apod.nasa.gov/interactive.html")
        assertEquals("https://apod.nasa.gov/interactive.html", httpUpgrade)

        val protocolRelative = VideoEmbedUtils.formatEmbedUrl("//apod.nasa.gov/interactive.html")
        assertEquals("https://apod.nasa.gov/interactive.html", protocolRelative)
    }

    @Test
    fun testBuildEmbedHtml() {
        val html = VideoEmbedUtils.buildEmbedHtml("https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ")
        assertNotNull(html)
        assertTrue(html.contains("<iframe"))
        assertTrue(html.contains("allowfullscreen=\"true\""))
        assertTrue(html.contains("background: #000000"))
    }
}
