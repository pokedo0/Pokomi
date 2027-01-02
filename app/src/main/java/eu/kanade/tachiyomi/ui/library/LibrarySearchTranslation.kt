package eu.kanade.tachiyomi.ui.library

import androidx.compose.ui.util.fastAny
import eu.kanade.tachiyomi.data.translation.EhTagTranslationDatabase
import exh.metadata.sql.models.SearchTag

// PKM -->
internal fun matchesTranslatedLibraryText(
    query: String,
    author: String?,
    artist: String?,
    genre: List<String>,
    searchTags: List<SearchTag>?,
    tagDatabase: EhTagTranslationDatabase?,
): Boolean {
    if (query.isBlank() || tagDatabase == null || tagDatabase.entries.isEmpty()) return false

    return matchesTranslatedAuthorField(author, query, tagDatabase) ||
        matchesTranslatedAuthorField(artist, query, tagDatabase) ||
        genre.fastAny { matchesTranslatedGenreTag(it, query, tagDatabase) } ||
        (searchTags?.fastAny { matchesTranslatedSearchTag(it, query, tagDatabase) } == true)
}

internal fun matchesTranslatedSearchTag(
    tag: SearchTag,
    query: String,
    tagDatabase: EhTagTranslationDatabase?,
): Boolean {
    if (query.isBlank() || tagDatabase == null || tagDatabase.entries.isEmpty()) return false

    val namespace = tag.namespace
    val translated = if (namespace.isNullOrBlank()) {
        tagDatabase.translateAny(tag.name)
    } else {
        tagDatabase.translateTag(namespace, tag.name)
    }
    return translated?.contains(query, ignoreCase = true) == true
}

internal fun matchesTranslatedAuthorField(
    field: String?,
    query: String,
    tagDatabase: EhTagTranslationDatabase,
): Boolean {
    if (field.isNullOrBlank()) return false

    val trimmed = field.trim()
    if (trimmed.isNotEmpty() && matchesTranslatedAuthorToken(trimmed, query, tagDatabase)) {
        return true
    }

    return field.split(",", "/", " x ", " - ", ignoreCase = true).any { part ->
        val token = part.trim()
        token.isNotEmpty() &&
            token != trimmed &&
            matchesTranslatedAuthorToken(token, query, tagDatabase)
    }
}

private fun matchesTranslatedAuthorToken(
    token: String,
    query: String,
    tagDatabase: EhTagTranslationDatabase,
): Boolean {
    val separatorIndex = token.indexOf(':')
    if (separatorIndex > 0) {
        val namespace = token.substring(0, separatorIndex)
        val keyword = token.substring(separatorIndex + 1)
        return tagDatabase.translateTag(namespace, keyword)?.contains(query, ignoreCase = true) == true
    }

    return tagDatabase.translateTag(ARTIST_NAMESPACE, token)?.contains(query, ignoreCase = true) == true ||
        tagDatabase.translateTag(GROUP_NAMESPACE, token)?.contains(query, ignoreCase = true) == true ||
        tagDatabase.translateAuthorOrNamespacedTag(token)?.contains(query, ignoreCase = true) == true
}

internal fun matchesTranslatedGenreTag(
    tag: String,
    query: String,
    tagDatabase: EhTagTranslationDatabase,
): Boolean {
    if (tag.isBlank()) return false

    val separatorIndex = tag.indexOf(':')
    val translated = if (separatorIndex > 0) {
        val namespace = tag.substring(0, separatorIndex)
        val keyword = tag.substring(separatorIndex + 1)
        tagDatabase.translateTag(namespace, keyword)
    } else {
        tagDatabase.translateAny(tag)
    }
    return translated?.contains(query, ignoreCase = true) == true
}
// PKM <--
