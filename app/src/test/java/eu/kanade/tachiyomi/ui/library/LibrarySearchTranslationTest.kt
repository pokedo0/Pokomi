package eu.kanade.tachiyomi.ui.library

import eu.kanade.tachiyomi.data.translation.EhTagTranslationDatabase
import exh.metadata.sql.models.SearchTag
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class LibrarySearchTranslationTest {

    private val database = EhTagTranslationDatabase(
        entries = listOf(
            EhTagTranslationDatabase.Entry(
                namespace = "artist",
                keyword = "michiko",
                translation = "美智子",
            ),
            EhTagTranslationDatabase.Entry(
                namespace = "character",
                keyword = "michiko",
                translation = "美智子（红蝶）",
            ),
            EhTagTranslationDatabase.Entry(
                namespace = "group",
                keyword = "itose",
                translation = "伊东社团",
            ),
            EhTagTranslationDatabase.Entry(
                namespace = "female",
                keyword = "twintails",
                translation = "双马尾",
            ),
        ),
    )

    @Test
    fun `returns false when translation database is null`() {
        matchesTranslatedLibraryText(
            query = "美",
            author = "michiko",
            artist = "michiko",
            genre = listOf("artist:michiko", "female:twintails"),
            searchTags = listOf(SearchTag(id = null, mangaId = 1L, namespace = "artist", name = "michiko", type = 0)),
            tagDatabase = null,
        ) shouldBe false
    }

    @Test
    fun `matches translated author and multi-author fields`() {
        matchesTranslatedLibraryText(
            query = "美",
            author = "michiko",
            artist = null,
            genre = emptyList(),
            searchTags = null,
            tagDatabase = database,
        ) shouldBe true

        matchesTranslatedLibraryText(
            query = "伊",
            author = "someone_else, itose / another",
            artist = null,
            genre = emptyList(),
            searchTags = null,
            tagDatabase = database,
        ) shouldBe true
    }

    @Test
    fun `matches translated namespaced and plain genre tags`() {
        matchesTranslatedLibraryText(
            query = "双马尾",
            author = null,
            artist = null,
            genre = listOf("female:twintails"),
            searchTags = null,
            tagDatabase = database,
        ) shouldBe true

        matchesTranslatedLibraryText(
            query = "双马尾",
            author = null,
            artist = null,
            genre = listOf("twintails"),
            searchTags = null,
            tagDatabase = database,
        ) shouldBe true
    }

    @Test
    fun `respects namespace when matching translated metadata search tags`() {
        val artistTag = SearchTag(id = null, mangaId = 1L, namespace = "artist", name = "michiko", type = 0)
        val characterTag = SearchTag(id = null, mangaId = 1L, namespace = "character", name = "michiko", type = 0)

        matchesTranslatedSearchTag(artistTag, "美智子", database) shouldBe true
        matchesTranslatedSearchTag(artistTag, "红蝶", database) shouldBe false
        matchesTranslatedSearchTag(characterTag, "红蝶", database) shouldBe true
    }
}
