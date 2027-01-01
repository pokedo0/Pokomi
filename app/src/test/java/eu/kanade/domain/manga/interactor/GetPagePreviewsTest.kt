package eu.kanade.domain.manga.interactor

import android.util.Log
import eu.kanade.tachiyomi.data.cache.PagePreviewCache
import eu.kanade.tachiyomi.source.PagePreviewInfo
import eu.kanade.tachiyomi.source.PagePreviewPage
import eu.kanade.tachiyomi.source.PagePreviewSource
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.runs
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.domain.manga.model.Manga
import java.io.IOException

class GetPagePreviewsTest {

    @BeforeEach
    fun setUp() {
        // XLog isn't set up in unit tests, so logging the source's Error falls back to android.util.Log
        mockkStatic(Log::class)
        every { Log.getStackTraceString(any()) } returns ""
        every { Log.println(any(), any(), any()) } returns 0
    }

    @AfterEach
    fun tearDown() {
        unmockkStatic(Log::class)
    }

    @Test
    fun `an Error from the source is returned as the failure and logged`() = runBlocking<Unit> {
        // Like an extension calling TODO()
        val error = NotImplementedError("page previews")
        val source = mockk<PagePreviewSource> {
            every { id } returns 1L
            every { name } returns "Source"
            every { lang } returns "en"
            coEvery { getPagePreviewList(any(), any(), any()) } throws error
        }
        val getPagePreviews = GetPagePreviews(
            pagePreviewCache = mockk { every { getPageListFromCache(any(), any(), any()) } throws IOException("not cached") },
            getChaptersByMangaId = mockk { coEvery { await(any(), any()) } returns emptyList() },
        )

        getPagePreviews.await(Manga.create().copy(id = 1L), source, page = 1)
            .shouldBeInstanceOf<GetPagePreviews.Result.Error>()
            .error shouldBe error
        verify { Log.println(Log.ERROR, any(), match { it.startsWith("Page previews failed in ") }) }
    }

    @Test
    fun `forceRefresh bypasses disk cache and writes refreshed previews`() = runBlocking<Unit> {
        val freshPage = PagePreviewPage(
            page = 1,
            pagePreviews = listOf(PagePreviewInfo(index = 1, imageUrl = "https://example.com/1.webp")),
            hasNextPage = false,
            pagePreviewPages = 1,
        )
        val source = mockk<PagePreviewSource> {
            every { id } returns 1L
            every { name } returns "Source"
            every { lang } returns "en"
            coEvery { getPagePreviewList(any(), any(), 1) } returns freshPage
        }
        val pagePreviewCache = mockk<PagePreviewCache> {
            every { putPageListToCache(any(), any(), freshPage) } just runs
        }
        val getPagePreviews = GetPagePreviews(
            pagePreviewCache = pagePreviewCache,
            getChaptersByMangaId = mockk { coEvery { await(any(), any()) } returns emptyList() },
        )

        val result = getPagePreviews.await(Manga.create().copy(id = 1L), source, page = 1, forceRefresh = true)
            .shouldBeInstanceOf<GetPagePreviews.Result.Success>()

        result.pagePreviews.map { it.imageUrl } shouldBe listOf("https://example.com/1.webp")
        verify(exactly = 0) { pagePreviewCache.getPageListFromCache(any(), any(), any()) }
        coVerify(exactly = 1) { source.getPagePreviewList(any(), any(), 1) }
        verify(exactly = 1) { pagePreviewCache.putPageListToCache(any(), any(), freshPage) }
    }

    @Test
    fun `CancellationException is rethrown instead of being mapped to Error`() = runBlocking<Unit> {
        val source = mockk<PagePreviewSource> {
            every { id } returns 1L
            every { name } returns "Source"
            every { lang } returns "en"
            coEvery { getPagePreviewList(any(), any(), any()) } throws CancellationException("cancelled")
        }
        val getPagePreviews = GetPagePreviews(
            pagePreviewCache = mockk { every { getPageListFromCache(any(), any(), any()) } throws IOException("not cached") },
            getChaptersByMangaId = mockk { coEvery { await(any(), any()) } returns emptyList() },
        )

        shouldThrow<CancellationException> {
            getPagePreviews.await(Manga.create().copy(id = 1L), source, page = 1)
        }
    }
}
