package page.touched.shell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareUrlExtractorTest {

    @Test
    fun `extracts weread title and url from chinese share string`() {
        val result = ShareUrlExtractor.extract(
            subject = null,
            text = "我在微信读书读《三体》 https://weread.qq.com/web/bookDetail/ce032b305a9bc1ce0268a4d",
        )
        assertEquals("https://weread.qq.com/web/bookDetail/ce032b305a9bc1ce0268a4d", result.url)
        assertEquals("三体", result.fallbackTitle)
    }

    @Test
    fun `extracts douban url and title`() {
        val result = ShareUrlExtractor.extract(
            subject = "豆瓣读书",
            text = "分享《切尔诺贝利的祭祷》：https://book.douban.com/subject/27074325/。",
        )
        assertEquals("https://book.douban.com/subject/27074325/", result.url)
        assertEquals("切尔诺贝利的祭祷", result.fallbackTitle)
    }

    @Test
    fun `extracts bilibili url and strips wrapper brackets from title`() {
        val result = ShareUrlExtractor.extract(
            subject = null,
            text = "【极乐迪斯科全流程】 https://www.bilibili.com/video/BV1xx411c7mD/",
        )
        assertEquals("https://www.bilibili.com/video/BV1xx411c7mD/", result.url)
        assertEquals("极乐迪斯科全流程", result.fallbackTitle)
    }

    @Test
    fun `extracts qidian url adjacent to chinese comma`() {
        val result = ShareUrlExtractor.extract(
            subject = null,
            text = "我正在起点读书看《诡秘之主》 https://book.qidian.com/info/1010868264/，推荐给你！",
        )
        assertEquals("https://book.qidian.com/info/1010868264/", result.url)
        assertEquals("诡秘之主", result.fallbackTitle)
    }

    @Test
    fun `extracts steam url and preserves subject title`() {
        val result = ShareUrlExtractor.extract(
            subject = "Disco Elysium - The Final Cut on Steam",
            text = "https://store.steampowered.com/app/632470/Disco_Elysium__The_Final_Cut/",
        )
        assertEquals(
            "https://store.steampowered.com/app/632470/Disco_Elysium__The_Final_Cut/",
            result.url,
        )
        assertEquals("Disco Elysium - The Final Cut on Steam", result.fallbackTitle)
    }

    @Test
    fun `strips trailing punctuation while keeping balanced parentheses`() {
        val withTrailing = ShareUrlExtractor.extract(
            subject = null,
            text = "(https://example.org/work/123)！",
        )
        assertEquals("https://example.org/work/123", withTrailing.url)

        val balanced = ShareUrlExtractor.extract(
            subject = null,
            text = "See https://en.wikipedia.org/wiki/Disco_Elysium_(video_game).",
        )
        assertEquals(
            "https://en.wikipedia.org/wiki/Disco_Elysium_(video_game)",
            balanced.url,
        )
    }

    @Test
    fun `rejects invalid empty and credentialed urls`() {
        assertNull(ShareUrlExtractor.extract(null, null).url)
        assertNull(ShareUrlExtractor.extract("", "   ").url)
        assertNull(ShareUrlExtractor.extract("Plain note", "No link here").url)
        assertNull(ShareUrlExtractor.extract(null, "javascript:alert(1)").url)
        assertNull(ShareUrlExtractor.extract(null, "https://user:pass@example.com/work").url)
    }

    @Test
    fun `builds utf8 encoded share route url`() {
        val route = ShareUrlExtractor.buildShareRouteUrl(
            serverBaseUrl = "https://node.example.org/",
            subject = null,
            text = "我在微信读书读《三体》 https://weread.qq.com/web/bookDetail/ce032b305a9bc1ce0268a4d",
        )
        assertTrue(route.startsWith("https://node.example.org/share?"))
        assertTrue(route.contains("url=https%3A%2F%2Fweread.qq.com%2Fweb%2FbookDetail%2Fce032b305a9bc1ce0268a4d"))
        assertTrue(route.contains("title=%E4%B8%89%E4%BD%93"))
        assertTrue(route.contains("text="))
        assertFalse(route.contains("https://node.example.org//share"))
    }
}
