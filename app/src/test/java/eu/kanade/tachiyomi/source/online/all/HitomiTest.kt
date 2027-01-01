package eu.kanade.tachiyomi.source.online.all

import android.content.Context
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.HttpSource
import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class HitomiTest {

    @Test
    fun `fallback chapter initializes both url and name`() {
        val manga = SManga.create().apply {
            url = "/manga/example-4313314.html"
        }

        val chapter = Hitomi.createFallbackChapter(manga)

        assertEquals("/manga/example-4313314.html", chapter.url)
        assertEquals("Chapter", chapter.name)
    }

    @Test
    fun `empty chapters list passes initialized chapter to delegate getPageList`() = runBlocking {
        val chapterSlot = slot<SChapter>()
        val delegate = mockk<HttpSource> {
            every { lang } returns "all"
            every { versionId } returns 1
            every { bindDelegate(any()) } just runs
            coEvery { getPageList(capture(chapterSlot)) } answers {
                val chapter = chapterSlot.captured
                // Simulate extensions-lib 1.6 bridge reading both required lateinit fields
                assertEquals("/manga/example-4313314.html", chapter.url)
                assertEquals("Chapter", chapter.name)
                listOf(
                    Page(
                        index = 0,
                        url = "https://hitomi.la/reader/4313314.html",
                        imageUrl = "https://127.0.0.1/?is_gif=false#abc123",
                    ),
                )
            }
        }
        val source = Hitomi(delegate, mockk<Context>(relaxed = true))
        val manga = SManga.create().apply {
            url = "/manga/example-4313314.html"
        }

        val result = source.getPagePreviewList(manga, emptyList(), page = 1)

        assertEquals(1, result.pagePreviews.size)
        assertEquals("https://127.0.0.1/?is_gif=false&is_thumbnail=true#abc123", result.pagePreviews.first().imageUrl)
    }

    @Test
    fun `loopback page url adds thumbnail query parameter while preserving gif flag and hash fragment`() {
        val result = Hitomi.toHitomiPreviewUrl(
            "https://127.0.0.1/?is_gif=false#f23a29a32419b1b6f8069405beaf75cccf64b5379fa7b147d826c8dddb7ff413",
        )

        assertEquals(
            "https://127.0.0.1/?is_gif=false&is_thumbnail=true#f23a29a32419b1b6f8069405beaf75cccf64b5379fa7b147d826c8dddb7ff413",
            result,
        )
    }

    @Test
    fun `loopback url replaces existing thumbnail query parameter with true`() {
        val result = Hitomi.toHitomiPreviewUrl("https://127.0.0.1/?is_gif=true&is_thumbnail=small#abc123")

        assertEquals("https://127.0.0.1/?is_gif=true&is_thumbnail=true#abc123", result)
    }

    @Test
    fun `non loopback url is returned unchanged`() {
        val directUrl = "https://atn.example.net/avifbigtn/1/23/abc123.avif"

        assertEquals(directUrl, Hitomi.toHitomiPreviewUrl(directUrl))
    }

    @Test
    fun `blank or null url returns null`() {
        assertNull(Hitomi.toHitomiPreviewUrl(null))
        assertNull(Hitomi.toHitomiPreviewUrl("   "))
    }

    @Test
    fun `big thumbnail urls are rewritten to small thumbnail urls`() {
        val avifResult = Hitomi.rewriteBigThumbnailUrlToSmall(
            "https://btn.gold-usergeneratedcontent.net/avifbigtn/6/dd/fe941ccc.avif".toHttpUrl(),
        )
        val webpResult = Hitomi.rewriteBigThumbnailUrlToSmall(
            "https://atn.gold-usergeneratedcontent.net/webpbigtn/a/c1/45325eb9.webp".toHttpUrl(),
        )

        assertEquals(
            "https://btn.gold-usergeneratedcontent.net/avifsmalltn/6/dd/fe941ccc.avif",
            avifResult?.toString(),
        )
        assertEquals(
            "https://atn.gold-usergeneratedcontent.net/webpsmalltn/a/c1/45325eb9.webp",
            webpResult?.toString(),
        )
    }

    @Test
    fun `already small or non thumbnail urls are not rewritten`() {
        assertNull(
            Hitomi.rewriteBigThumbnailUrlToSmall(
                "https://btn.gold-usergeneratedcontent.net/avifsmalltn/6/dd/fe941ccc.avif".toHttpUrl(),
            ),
        )
        assertNull(
            Hitomi.rewriteBigThumbnailUrlToSmall(
                "https://a1.gold-usergeneratedcontent.net/123/456/fe941ccc.avif".toHttpUrl(),
            ),
        )
    }
}
