package eu.kanade.domain.manga.interactor

import eu.kanade.domain.chapter.model.toSChapter
import eu.kanade.domain.manga.model.PagePreview
import eu.kanade.domain.manga.model.toSManga
import eu.kanade.tachiyomi.data.cache.PagePreviewCache
import eu.kanade.tachiyomi.source.PagePreviewSource
import eu.kanade.tachiyomi.source.Source
import exh.log.xLogE
import exh.source.getMainSource
import kotlinx.coroutines.CancellationException
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.chapter.interactor.GetChaptersByMangaId
import tachiyomi.domain.manga.model.Manga

class GetPagePreviews(
    private val pagePreviewCache: PagePreviewCache,
    private val getChaptersByMangaId: GetChaptersByMangaId,
) {

    suspend fun await(
        manga: Manga,
        source: Source,
        page: Int,
        // PKM -->
        forceRefresh: Boolean = false,
        // PKM <--
    ): Result {
        @Suppress("NAME_SHADOWING")
        val source = source.getMainSource<PagePreviewSource>() ?: return Result.Unused
        val chapters = getChaptersByMangaId.await(manga.id).sortedByDescending { it.sourceOrder }
        val chapterIds = chapters.map { it.id }
        return try {
            val pagePreviews =
                // PKM -->
                if (forceRefresh) {
                    source.getPagePreviewList(manga.toSManga(), chapters.map { it.toSChapter() }, page).also {
                        pagePreviewCache.putPageListToCache(manga, chapterIds, it)
                    }
                } else {
                    // PKM <--
                    try {
                        pagePreviewCache.getPageListFromCache(manga, chapterIds, page)
                    } catch (_: Exception) {
                        source.getPagePreviewList(manga.toSManga(), chapters.map { it.toSChapter() }, page).also {
                            pagePreviewCache.putPageListToCache(manga, chapterIds, it)
                        }
                    }
                    // PKM -->
                }
            // PKM <--
            Result.Success(
                pagePreviews.pagePreviews.map {
                    PagePreview(it.index, it.imageUrl, source.id)
                },
                pagePreviews.hasNextPage,
                pagePreviews.pagePreviewPages,
            )
            // KMK -->
            // Throwable, not Exception: an Error from the source (TODO(), a class missing from the app) would crash the
            // app. Only its message is shown, so log its stack trace.
            // PKM -->
        } catch (e: CancellationException) {
            throw e
            // PKM <--
        } catch (e: Throwable) {
            if (e is Error) {
                xLogE("Page previews failed in ${source.name} (${source.lang}, ${source.id})", e)
            }
            // PKM -->
            logcat(LogPriority.ERROR, e) {
                "Failed to load page previews for mangaId=${manga.id}, url=${manga.url}, sourceId=${source.id}, page=$page"
            }
            // PKM <--
            // KMK <--
            Result.Error(e)
        }
    }

    sealed class Result {
        data object Unused : Result()
        data class Success(
            val pagePreviews: List<PagePreview>,
            val hasNextPage: Boolean,
            val pageCount: Int?,
        ) : Result()
        data class Error(val error: Throwable) : Result()
    }
}
