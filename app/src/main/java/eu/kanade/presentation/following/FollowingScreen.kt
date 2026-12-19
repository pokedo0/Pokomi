package eu.kanade.presentation.following

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.browse.components.GlobalSearchCardRow
import eu.kanade.presentation.browse.components.GlobalSearchErrorResultItem
import eu.kanade.presentation.browse.components.GlobalSearchLoadingResultItem
import eu.kanade.presentation.components.SearchToolbar
import eu.kanade.presentation.library.components.CollapsibleAuthorHeader
import eu.kanade.tachiyomi.ui.following.AuthorRankOrderSnapshotItem
import eu.kanade.tachiyomi.ui.following.FollowingItemResult
import kotlinx.coroutines.delay
import tachiyomi.domain.authorSubscription.model.AuthorSubscription
import tachiyomi.domain.manga.model.Manga
import tachiyomi.i18n.MR
import tachiyomi.i18n.pkm.PKMR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.material.PullRefresh
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.components.material.topSmallPaddingValues
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.util.plus

@Composable
fun FollowingScreen(
    subscriptions: List<AuthorSubscription>,
    totalSubscriptionCount: Int,
    results: Map<Long, FollowingItemResult>,
    // PKM -->
    isLoading: Boolean,
    filterUnreadOnly: Boolean,
    hasUnreadUpdates: Boolean,
    // PKM <--
    searchQuery: String?,
    getManga: @Composable (Manga) -> State<Manga>,
    onSearchQueryChange: (String?) -> Unit,
    // PKM -->
    onToggleUnreadFilter: () -> Unit,
    onClearUnreadFilter: () -> Unit,
    onMarkAuthorRead: (Long) -> Unit,
    onMarkAllRead: () -> Unit,
    // PKM <--
    onClickManga: (Manga) -> Unit,
    onLongClickManga: (Manga) -> Unit,
    onPullRefresh: () -> Unit,
    onRefresh: (Long) -> Unit,
    onRefreshAll: () -> Unit,
    // PKM -->
    onStopLoading: () -> Unit,
    // PKM <--
    onOpenSearch: (String) -> Unit,
    // PKM -->
    onOpenSourceSearch: (Long, String) -> Unit,
    // PKM <--
    onRankAuthors: (Long?) -> Unit,
    onVisible: (Long) -> Unit,
    pendingRankAnchorId: Long?,
    pendingRankOrderSnapshot: List<AuthorRankOrderSnapshotItem>?,
    highlightedAuthorId: Long?,
    onRankAnchorShown: (Long) -> Unit,
    onHighlightConsumed: (Long) -> Unit,
) {
    var collapsedIds by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    val collapsedIdSet = remember(collapsedIds) { collapsedIds.toSet() }
    // PKM -->
    var showMarkAllReadDialog by remember { mutableStateOf(false) }
    // PKM <--
    val lazyListState = rememberLazyListState()
    val translateAuthorName = rememberAllNameTranslator()
    val isSearching = !searchQuery.isNullOrEmpty()
    val currentVisibleAuthorId by remember(subscriptions) {
        derivedStateOf {
            subscriptions.getOrNull(lazyListState.firstVisibleItemIndex)?.id
        }
    }
    val currentOrderSnapshot = remember(subscriptions) {
        subscriptions.map {
            AuthorRankOrderSnapshotItem(
                id = it.id,
                sortOrder = it.sortOrder,
                pinned = it.pinned,
            )
        }
    }

    LaunchedEffect(pendingRankAnchorId, pendingRankOrderSnapshot, currentOrderSnapshot) {
        val anchorId = pendingRankAnchorId ?: return@LaunchedEffect
        if (pendingRankOrderSnapshot == null || pendingRankOrderSnapshot == currentOrderSnapshot) {
            return@LaunchedEffect
        }

        val index = subscriptions.indexOfFirst { it.id == anchorId }
        if (index >= 0) {
            lazyListState.animateScrollToItem(index)
            onRankAnchorShown(anchorId)
        }
    }

    LaunchedEffect(highlightedAuthorId) {
        val anchorId = highlightedAuthorId ?: return@LaunchedEffect
        delay(AUTHOR_HIGHLIGHT_DURATION_MS)
        onHighlightConsumed(anchorId)
    }

    // PKM -->
    BackHandler(enabled = searchQuery != null || filterUnreadOnly) {
        if (searchQuery != null) {
            onSearchQueryChange(null)
        } else {
            onClearUnreadFilter()
        }
    }

    if (showMarkAllReadDialog) {
        AlertDialog(
            onDismissRequest = { showMarkAllReadDialog = false },
            title = { Text(text = stringResource(PKMR.strings.following_mark_all_read_title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showMarkAllReadDialog = false
                        onMarkAllRead()
                    },
                ) {
                    Text(text = stringResource(PKMR.strings.following_mark_all_read_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showMarkAllReadDialog = false }) {
                    Text(text = stringResource(MR.strings.action_cancel))
                }
            },
        )
    }
    // PKM <--

    Scaffold(
        topBar = { scrollBehavior ->
            val title = stringResource(PKMR.strings.following)
            SearchToolbar(
                searchQuery = searchQuery,
                onChangeSearchQuery = onSearchQueryChange,
                titleContent = {
                    FollowingAppBarTitle(
                        title = title,
                        authorCount = totalSubscriptionCount,
                    )
                },
                actions = {
                    // PKM -->
                    FollowingUnreadFilterButton(
                        active = filterUnreadOnly,
                        hasUnreadUpdates = hasUnreadUpdates,
                        onClick = onToggleUnreadFilter,
                        onLongClick = {
                            if (hasUnreadUpdates) {
                                showMarkAllReadDialog = true
                            }
                        },
                    )
                    if (isLoading) {
                        IconButton(onClick = onStopLoading) {
                            Icon(
                                imageVector = Icons.Outlined.Pause,
                                contentDescription = stringResource(PKMR.strings.following_stop_loading),
                            )
                        }
                    } else {
                        IconButton(onClick = onRefreshAll) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = stringResource(PKMR.strings.following_refresh_all),
                            )
                        }
                    }
                    // PKM <--
                    IconButton(onClick = { onRankAuthors(currentVisibleAuthorId) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Sort,
                            contentDescription = stringResource(PKMR.strings.action_reorder_authors),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        PullRefresh(
            refreshing = false,
            enabled = totalSubscriptionCount > 0,
            onRefresh = onPullRefresh,
            indicatorPadding = paddingValues,
        ) {
            if (subscriptions.isEmpty()) {
                EmptyScreen(
                    // PKM -->
                    stringRes = when {
                        isSearching -> MR.strings.no_results_found
                        filterUnreadOnly -> PKMR.strings.following_no_unread_updates
                        else -> PKMR.strings.following_empty
                    },
                    // PKM <--
                    modifier = Modifier.padding(paddingValues),
                )
            } else {
                FastScrollLazyColumn(
                    state = lazyListState,
                    contentPadding = paddingValues + topSmallPaddingValues,
                ) {
                    items(subscriptions, key = { it.id }) { subscription ->
                        val expanded = subscription.id !in collapsedIdSet
                        FollowingAuthorSection(
                            subscription = subscription,
                            displayName = translateAuthorName(subscription.name),
                            result = results[subscription.id],
                            expanded = expanded,
                            getManga = getManga,
                            // PKM -->
                            onClickManga = { manga ->
                                onMarkAuthorRead(subscription.id)
                                onClickManga(manga)
                            },
                            onLongClickManga = { manga ->
                                onMarkAuthorRead(subscription.id)
                                onLongClickManga(manga)
                            },
                            onMarkRead = onMarkAuthorRead,
                            // PKM <--
                            onToggleExpanded = {
                                collapsedIds = if (expanded) {
                                    collapsedIds + subscription.id
                                } else {
                                    collapsedIds - subscription.id
                                }
                            },
                            onRefresh = onRefresh,
                            // PKM -->
                            onOpenSearch = { query ->
                                onMarkAuthorRead(subscription.id)
                                onOpenSearch(query)
                            },
                            onOpenSourceSearch = { sourceId, query ->
                                onMarkAuthorRead(subscription.id)
                                onOpenSourceSearch(sourceId, query)
                            },
                            // PKM <--
                            onVisible = onVisible,
                            highlighted = subscription.id == highlightedAuthorId,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FollowingAppBarTitle(
    title: String,
    authorCount: Int,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (authorCount > 0) {
            Text(
                text = " ($authorCount)",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
            )
        }
    }
}

// PKM -->
@Composable
private fun FollowingUnreadFilterButton(
    active: Boolean,
    hasUnreadUpdates: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val contentDescriptionText = stringResource(PKMR.strings.following_filter_unread_updates)
    val containerColor = if (active) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    } else {
        Color.Transparent
    }
    val iconTint = if (active) {
        MaterialTheme.colorScheme.primary
    } else {
        LocalContentColor.current
    }

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(color = containerColor, shape = CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier.size(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = FiberNewOutlinedIcon,
                    contentDescription = contentDescriptionText,
                    tint = iconTint,
                )
                if (hasUnreadUpdates) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 2.dp, y = 0.dp)
                            .size(8.dp)
                            .background(color = UnreadUpdateDotColor, shape = CircleShape),
                    )
                }
            }
        }
    }
}
// PKM <--

@Composable
private fun FollowingAuthorSection(
    subscription: AuthorSubscription,
    displayName: String,
    result: FollowingItemResult?,
    expanded: Boolean,
    getManga: @Composable (Manga) -> State<Manga>,
    onClickManga: (Manga) -> Unit,
    onLongClickManga: (Manga) -> Unit,
    // PKM -->
    onMarkRead: (Long) -> Unit,
    // PKM <--
    onToggleExpanded: () -> Unit,
    onRefresh: (Long) -> Unit,
    onOpenSearch: (String) -> Unit,
    // PKM -->
    onOpenSourceSearch: (Long, String) -> Unit,
    // PKM <--
    onVisible: (Long) -> Unit,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(subscription.id) {
        onVisible(subscription.id)
    }

    val refreshing = result.isRefreshing()
    val pinnedAuthorBackgroundColor = if (isSystemInDarkTheme()) {
        PinnedAuthorDarkBackgroundColor
    } else {
        PinnedAuthorLightBackgroundColor
    }
    val backgroundColor by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.secondaryContainer
        } else if (subscription.pinned) {
            pinnedAuthorBackgroundColor
        } else {
            Color.Transparent
        },
        label = "followingAuthorHighlight",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(backgroundColor),
    ) {
        CollapsibleAuthorHeader(
            title = displayName,
            expanded = expanded,
            onClick = onToggleExpanded,
            titleTextStyle = MaterialTheme.typography.titleMedium,
            contentPadding = PaddingValues(
                start = MaterialTheme.padding.small,
                end = MaterialTheme.padding.small,
                top = 4.dp,
                bottom = 0.dp,
            ),
            // PKM -->
            titleTrailingContent = {
                if (subscription.hasUnreadUpdate) {
                    val markReadDescription = stringResource(PKMR.strings.following_mark_author_read)
                    Box(
                        modifier = Modifier
                            .padding(start = 2.dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .semantics { contentDescription = markReadDescription }
                            .clickable(
                                role = Role.Button,
                                onClick = { onMarkRead(subscription.id) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(color = UnreadUpdateDotColor, shape = CircleShape),
                        )
                    }
                }
            },
            // PKM <--
        ) {
            IconButton(
                onClick = { onRefresh(subscription.id) },
                enabled = !refreshing,
            ) {
                if (refreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(PKMR.strings.following_refresh_author),
                    )
                }
            }
            // PKM -->
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = { onOpenSearch(subscription.query) },
                        onLongClick = { onOpenSourceSearch(subscription.source, subscription.query) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = stringResource(PKMR.strings.following_open_author_search),
                )
            }
            // PKM <--
        }

        if (!expanded) return@Column

        when (result) {
            // PKM -->
            null -> Unit
            // PKM <--
            FollowingItemResult.Loading -> GlobalSearchLoadingResultItem()
            is FollowingItemResult.RateLimited -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = MaterialTheme.padding.medium,
                        vertical = MaterialTheme.padding.small,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                GlobalSearchLoadingResultItem()
                Text(
                    text = stringResource(
                        PKMR.strings.following_rate_limited,
                        result.attempt,
                        result.max,
                    ),
                    textAlign = TextAlign.Center,
                )
            }
            FollowingItemResult.Stalled -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = MaterialTheme.padding.medium,
                        vertical = MaterialTheme.padding.small,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(PKMR.strings.following_stalled),
                    textAlign = TextAlign.Center,
                )
                TextButton(onClick = { onRefresh(subscription.id) }) {
                    Text(text = stringResource(PKMR.strings.following_retry))
                }
            }
            is FollowingItemResult.Success -> GlobalSearchCardRow(
                titles = result.result,
                getManga = getManga,
                onClick = onClickManga,
                onLongClick = onLongClickManga,
                selection = emptyList(),
                contentPadding = PaddingValues(
                    horizontal = MaterialTheme.padding.small,
                    vertical = 0.dp,
                ),
            )
            is FollowingItemResult.Error -> GlobalSearchErrorResultItem(result.throwable.message)
        }
    }
}

private fun FollowingItemResult?.isRefreshing(): Boolean {
    return when (this) {
        FollowingItemResult.Loading,
        is FollowingItemResult.RateLimited,
        -> true
        is FollowingItemResult.Success -> refreshing
        else -> false
    }
}

private const val AUTHOR_HIGHLIGHT_DURATION_MS = 2_000L
private val PinnedAuthorLightBackgroundColor = Color(0xFFEDEFF5)
private val PinnedAuthorDarkBackgroundColor = Color(0xFF27292b)
// PKM -->
private val UnreadUpdateDotColor = Color(0xFFD93025)

private val FiberNewOutlinedIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "FiberNewOutlined",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        // Rounded rectangular outline border
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(4.4f, 4.9f)
            horizontalLineTo(19.6f)
            quadTo(21.6f, 4.9f, 21.6f, 6.9f)
            verticalLineTo(17.1f)
            quadTo(21.6f, 19.1f, 19.6f, 19.1f)
            horizontalLineTo(4.4f)
            quadTo(2.4f, 19.1f, 2.4f, 17.1f)
            verticalLineTo(6.9f)
            quadTo(2.4f, 4.9f, 4.4f, 4.9f)
            close()
        }
        // Letter N
        path(fill = SolidColor(Color.Black)) {
            moveTo(5.0f, 15.8f)
            verticalLineTo(8.2f)
            horizontalLineTo(6.1f)
            lineTo(7.9f, 13.0f)
            verticalLineTo(8.2f)
            horizontalLineTo(9.0f)
            verticalLineTo(15.8f)
            horizontalLineTo(7.9f)
            lineTo(6.1f, 11.0f)
            verticalLineTo(15.8f)
            close()
        }
        // Letter E
        path(fill = SolidColor(Color.Black)) {
            moveTo(10.1f, 15.8f)
            verticalLineTo(8.2f)
            horizontalLineTo(13.5f)
            verticalLineTo(9.3f)
            horizontalLineTo(11.2f)
            verticalLineTo(11.45f)
            horizontalLineTo(13.1f)
            verticalLineTo(12.55f)
            horizontalLineTo(11.2f)
            verticalLineTo(14.7f)
            horizontalLineTo(13.5f)
            verticalLineTo(15.8f)
            close()
        }
        // Letter W
        path(fill = SolidColor(Color.Black)) {
            moveTo(14.6f, 15.8f)
            verticalLineTo(8.2f)
            horizontalLineTo(15.65f)
            verticalLineTo(14.7f)
            horizontalLineTo(16.3f)
            verticalLineTo(10.4f)
            horizontalLineTo(17.3f)
            verticalLineTo(14.7f)
            horizontalLineTo(17.95f)
            verticalLineTo(8.2f)
            horizontalLineTo(19.0f)
            verticalLineTo(15.8f)
            close()
        }
    }.build()
}
// PKM <--
