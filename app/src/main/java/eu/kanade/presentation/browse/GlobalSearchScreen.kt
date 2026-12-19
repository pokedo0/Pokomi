package eu.kanade.presentation.browse

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import eu.kanade.domain.source.model.installedExtension
import eu.kanade.presentation.browse.components.GlobalSearchCardRow
import eu.kanade.presentation.browse.components.GlobalSearchErrorResultItem
import eu.kanade.presentation.browse.components.GlobalSearchLoadingResultItem
import eu.kanade.presentation.browse.components.GlobalSearchResultItem
import eu.kanade.presentation.browse.components.GlobalSearchToolbar
import eu.kanade.presentation.components.BulkSelectionToolbar
import eu.kanade.tachiyomi.data.translation.TagSuggestion
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.ui.browse.BulkFavoriteScreenModel
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SearchItemResult
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SearchScreenModel
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SourceFilter
import eu.kanade.tachiyomi.util.system.LocaleHelper
import kotlinx.collections.immutable.ImmutableMap
import tachiyomi.domain.manga.model.Manga
import tachiyomi.i18n.kmk.KMR
import tachiyomi.i18n.pkm.PKMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.domain.source.model.Source as DomainSource

@Composable
fun GlobalSearchScreen(
    state: SearchScreenModel.State,
    navigateUp: () -> Unit,
    onChangeSearchQuery: (String?) -> Unit,
    onSearch: (String) -> Unit,
    onChangeSearchFilter: (SourceFilter) -> Unit,
    onToggleResults: () -> Unit,
    getManga: @Composable (Manga) -> State<Manga>,
    onClickSource: (Source) -> Unit,
    onClickItem: (Manga) -> Unit,
    onLongClickItem: (Manga) -> Unit,
    // KMK -->
    subscribedSourceId: Long?,
    // PKM -->
    isSubscriptionLoaded: Boolean = true,
    // PKM <--
    onClickSubscribeSource: (Source) -> Unit,
    // KMK <--
    // KMK -->
    bulkFavoriteScreenModel: BulkFavoriteScreenModel,
    hasPinnedSources: Boolean,
    // KMK <--
) {
    // KMK -->
    val bulkFavoriteState by bulkFavoriteScreenModel.state.collectAsState()
    // KMK <--

    Scaffold(
        topBar = { scrollBehavior ->
            // KMK -->
            if (bulkFavoriteState.selectionMode) {
                BulkSelectionToolbar(
                    selectedCount = bulkFavoriteState.selection.size,
                    isRunning = bulkFavoriteState.isRunning,
                    onClickClearSelection = bulkFavoriteScreenModel::toggleSelectionMode,
                    onChangeCategoryClick = bulkFavoriteScreenModel::addFavorite,
                    onSelectAll = {
                        state.filteredItems.values
                            .filterIsInstance<SearchItemResult.Success>()
                            .flatMap { it.result }
                            .forEach { bulkFavoriteScreenModel.select(it) }
                    },
                    onReverseSelection = {
                        state.filteredItems.values
                            .filterIsInstance<SearchItemResult.Success>()
                            .flatMap { it.result }
                            .let { bulkFavoriteScreenModel.reverseSelection(it) }
                    },
                )
            } else {
                // KMK <--
                GlobalSearchToolbar(
                    searchQuery = state.searchQuery,
                    progress = state.progress,
                    total = state.total,
                    navigateUp = navigateUp,
                    onChangeSearchQuery = onChangeSearchQuery,
                    onSearch = onSearch,
                    hideSourceFilter = false,
                    sourceFilter = state.sourceFilter,
                    onChangeSearchFilter = onChangeSearchFilter,
                    onlyShowHasResults = state.onlyShowHasResults,
                    onToggleResults = onToggleResults,
                    scrollBehavior = scrollBehavior,
                    // KMK -->
                    toggleSelectionMode = bulkFavoriteScreenModel::toggleSelectionMode,
                    isRunning = bulkFavoriteState.isRunning,
                    hasPinnedSources = hasPinnedSources,
                    // KMK <--
                )
            }
        },
    ) { paddingValues ->
        // KMK -->
        if (state.showTagSuggestions) {
            GlobalSearchTagSuggestions(
                suggestions = state.tagSuggestions,
                contentPadding = paddingValues,
                onClickSuggestion = { onChangeSearchQuery(it.keyword) },
            )
        } else {
            // KMK <--
            GlobalSearchContent(
                items = state.filteredItems,
                contentPadding = paddingValues,
                getManga = getManga,
                onClickSource = onClickSource,
                onClickItem = onClickItem,
                onLongClickItem = onLongClickItem,
                // KMK -->
                showSubscriptionAction = !state.searchQuery.isNullOrBlank(),
                subscribedSourceId = subscribedSourceId,
                // PKM -->
                isSubscriptionLoaded = isSubscriptionLoaded,
                // PKM <--
                onClickSubscribeSource = onClickSubscribeSource,
                // KMK <--
                // KMK -->
                selection = bulkFavoriteState.selection,
                // KMK <--
            )
            // KMK -->
        }
        // KMK <--
    }
}

// KMK -->
@Composable
private fun GlobalSearchTagSuggestions(
    suggestions: List<TagSuggestion>,
    contentPadding: PaddingValues,
    onClickSuggestion: (TagSuggestion) -> Unit,
) {
    LazyColumn(
        contentPadding = contentPadding,
    ) {
        items(suggestions, key = { "${it.keyword}:${it.hint}" }) { suggestion ->
            ListItem(
                headlineContent = { Text(text = suggestion.keyword) },
                supportingContent = suggestion.hint?.let { { Text(text = it) } },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
                modifier = Modifier.clickable { onClickSuggestion(suggestion) },
            )
        }
    }
}
// KMK <--

@Composable
internal fun GlobalSearchContent(
    items: ImmutableMap<Source, SearchItemResult>,
    contentPadding: PaddingValues,
    getManga: @Composable (Manga) -> State<Manga>,
    onClickSource: (Source) -> Unit,
    onClickItem: (Manga) -> Unit,
    onLongClickItem: (Manga) -> Unit,
    fromSourceId: Long? = null,
    // KMK -->
    showSubscriptionAction: Boolean = false,
    subscribedSourceId: Long? = null,
    // PKM -->
    isSubscriptionLoaded: Boolean = true,
    // PKM <--
    onClickSubscribeSource: ((Source) -> Unit)? = null,
    // KMK <--
    // KMK -->
    selection: List<Manga>,
    // KMK <--
) {
    // PKM -->
    if (!isSubscriptionLoaded) {
        LoadingScreen(modifier = Modifier.padding(contentPadding))
        return
    }
    val sortedItems = remember(items, subscribedSourceId) {
        prioritizeSubscribedSource(items, subscribedSourceId)
    }
    // PKM <--
    LazyColumn(
        contentPadding = contentPadding,
    ) {
        sortedItems.forEach { (source, result) ->
            item(key = "global-search-${source.id}") {
                // KMK -->
                val domainSource = DomainSource(
                    source.id,
                    "",
                    "",
                    supportsLatest = false,
                    isStub = false,
                )
                // KMK <--
                // KMK -->
                val isSubscribedSource = subscribedSourceId == source.id
                val subscriptionIcon = when {
                    !showSubscriptionAction || onClickSubscribeSource == null -> null
                    isSubscribedSource -> Icons.Filled.Favorite
                    else -> Icons.Outlined.FavoriteBorder
                }
                val subscriptionContentDescription = if (showSubscriptionAction) {
                    stringResource(
                        when {
                            isSubscribedSource -> PKMR.strings.following_unsubscribe_author
                            subscribedSourceId == null -> PKMR.strings.following_subscribe_author
                            else -> PKMR.strings.following_switch_source
                        },
                    )
                } else {
                    null
                }
                // KMK <--

                GlobalSearchResultItem(
                    title = (
                        fromSourceId?.let {
                            "▶ ${source.name}".takeIf { source.id == fromSourceId }
                        } ?: source.name
                        ) +
                        // KMK -->
                        (
                            domainSource.installedExtension?.let { extension ->
                                " (${extension.name})".takeIf { extension.name != source.name }
                            } ?: ""
                            ),
                    // KMK <--
                    subtitle = LocaleHelper.getLocalizedDisplayName(source.lang),
                    onClick = { onClickSource(source) },
                    modifier = Modifier.animateItem(),
                    // KMK -->
                    subscriptionIcon = subscriptionIcon,
                    subscriptionContentDescription = subscriptionContentDescription,
                    onClickSubscription = onClickSubscribeSource?.let { { it(source) } },
                    // KMK <--
                ) {
                    when (result) {
                        SearchItemResult.Loading -> {
                            GlobalSearchLoadingResultItem()
                        }
                        is SearchItemResult.Success -> {
                            GlobalSearchCardRow(
                                titles = result.result,
                                getManga = getManga,
                                onClick = onClickItem,
                                onLongClick = onLongClickItem,
                                // KMK -->
                                selection = selection,
                                // KMK <--
                            )
                        }
                        is SearchItemResult.Error -> {
                            GlobalSearchErrorResultItem(message = result.throwable.message)
                        }
                    }
                }
            }
        }
    }
}

// PKM -->
internal fun prioritizeSubscribedSource(
    items: Map<Source, SearchItemResult>,
    subscribedSourceId: Long?,
): List<Pair<Source, SearchItemResult>> {
    if (subscribedSourceId == null) {
        return items.toList()
    }
    return items.toList().sortedBy { (source, _) -> source.id != subscribedSourceId }
}
// PKM <--
