package tachiyomi.presentation.core.components

import android.view.ViewConfiguration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastFirstOrNull
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.fastLastOrNull
import androidx.compose.ui.util.fastMaxBy
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.sample
import logcat.LogPriority
import logcat.logcat
import tachiyomi.presentation.core.components.Scroller.STICKY_HEADER_KEY_PREFIX
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Draws vertical fast scroller to a lazy list
 *
 * Set key with [STICKY_HEADER_KEY_PREFIX] prefix to any sticky header item in the list.
 */
@Composable
fun VerticalFastScroller(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    thumbAllowed: () -> Boolean = { true },
    thumbColor: Color = MaterialTheme.colorScheme.primary,
    topContentPadding: Dp = Dp.Hairline,
    bottomContentPadding: Dp = Dp.Hairline,
    endContentPadding: Dp = Dp.Hairline,
    content: @Composable () -> Unit,
) {
    SubcomposeLayout(modifier = modifier) { constraints ->
        val contentPlaceable = subcompose("content", content).map { it.measure(constraints) }
        val contentHeight = contentPlaceable.fastMaxBy { it.height }?.height ?: 0
        val contentWidth = contentPlaceable.fastMaxBy { it.width }?.width ?: 0

        val scrollerConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val scrollerPlaceable = subcompose("scroller") {
            val layoutInfo = listState.layoutInfo
            if (layoutInfo.visibleItemsInfo.isEmpty() || layoutInfo.totalItemsCount == 0) return@subcompose

            val thumbTopPadding = with(LocalDensity.current) { topContentPadding.toPx() }
            // PKM -->
            var thumbOffsetY by remember { mutableFloatStateOf(thumbTopPadding) }
            // PKM <--

            val dragInteractionSource = remember { MutableInteractionSource() }
            val isThumbDragged by dragInteractionSource.collectIsDraggedAsState()
            val scrolled = remember {
                MutableSharedFlow<Unit>(
                    extraBufferCapacity = 1,
                    onBufferOverflow = BufferOverflow.DROP_OLDEST,
                )
            }

            // listState.isScrollInProgress occasionally flickers
            val scrollStateTracker = remember { MutableData(listState.isScrollInProgress) }
            val stableScrollInProgress = scrollStateTracker.value || listState.isScrollInProgress
            scrollStateTracker.value = listState.isScrollInProgress
            val anyScrollInProgress = stableScrollInProgress || isThumbDragged

            val thumbBottomPadding = with(LocalDensity.current) { bottomContentPadding.toPx() }
            val heightPx = contentHeight.toFloat() -
                thumbTopPadding -
                thumbBottomPadding -
                listState.layoutInfo.afterContentPadding
            val thumbHeightPx = with(LocalDensity.current) { ThumbLength.toPx() }
            val trackHeightPx = heightPx - thumbHeightPx
            // PKM -->
            val prevThumbTopPadding = remember { MutableData(thumbTopPadding) }
            val prevTrackHeightPx = remember { MutableData(trackHeightPx) }
            if (isThumbDragged && prevTrackHeightPx.value > 0f && trackHeightPx > 0f) {
                if (thumbTopPadding != prevThumbTopPadding.value || trackHeightPx != prevTrackHeightPx.value) {
                    val prevProportion = ((thumbOffsetY - prevThumbTopPadding.value) / prevTrackHeightPx.value)
                        .coerceIn(0f, 1f)
                    val newOffsetY = trackHeightPx * prevProportion + thumbTopPadding
                    logcat(LogPriority.DEBUG) {
                        "VerticalFastScroller adjusting thumbOffsetY on layout change during drag: " +
                            "oldOffset=$thumbOffsetY, newOffset=$newOffsetY, proportion=$prevProportion, " +
                            "topPadding: ${prevThumbTopPadding.value} -> $thumbTopPadding, " +
                            "trackHeight: ${prevTrackHeightPx.value} -> $trackHeightPx"
                    }
                    thumbOffsetY = newOffsetY.coerceIn(
                        thumbTopPadding,
                        thumbTopPadding + trackHeightPx,
                    )
                }
            }
            prevThumbTopPadding.value = thumbTopPadding
            prevTrackHeightPx.value = trackHeightPx
            // PKM <--
            val scrollHeightPx = contentHeight.toFloat() -
                listState.layoutInfo.beforeContentPadding -
                listState.layoutInfo.afterContentPadding -
                thumbBottomPadding

            val visibleItems = layoutInfo.visibleItemsInfo
            val topItem = visibleItems.fastFirstOrNull {
                it.bottom >= 0 &&
                    (it.key as? String)?.startsWith(STICKY_HEADER_KEY_PREFIX)?.not() ?: true
            } ?: visibleItems.first()
            val bottomItem = visibleItems.fastLastOrNull {
                it.top <= scrollHeightPx &&
                    (it.key as? String)?.startsWith(STICKY_HEADER_KEY_PREFIX)?.not() ?: true
            } ?: visibleItems.last()

            val topHiddenProportion = -1f * topItem.top / topItem.size.coerceAtLeast(1)
            val bottomHiddenProportion = (bottomItem.bottom - scrollHeightPx) / bottomItem.size.coerceAtLeast(1)
            val previousSections = topHiddenProportion + topItem.index
            val remainingSections = bottomHiddenProportion + (layoutInfo.totalItemsCount - (bottomItem.index + 1))
            val scrollableSections = previousSections + remainingSections

            val layoutChangeTracker = remember { MutableData(scrollableSections) }
            val layoutChanged = !anyScrollInProgress && abs(layoutChangeTracker.value - scrollableSections) > 0.1
            layoutChangeTracker.value = scrollableSections

            val estimateConfidence = remember { MutableData(remainingSections) }
            if (layoutChanged) estimateConfidence.value = remainingSections
            val maxRemainingSections = remember(estimateConfidence.value) { scrollableSections }
            estimateConfidence.value = max(estimateConfidence.value, remainingSections)

            if (maxRemainingSections < 0.5) return@subcompose

            // When thumb dragged
            LaunchedEffect(thumbOffsetY) {
                if (layoutInfo.totalItemsCount == 0 || !isThumbDragged) return@LaunchedEffect
                // PKM -->
                if (trackHeightPx <= 0f) return@LaunchedEffect
                val thumbProportion = ((thumbOffsetY - thumbTopPadding) / trackHeightPx).coerceIn(0f, 1f)
                // PKM <--
                if (thumbProportion <= 0.001f) {
                    estimateConfidence.value = -1f
                    listState.scrollToItem(index = 0, scrollOffset = 0)
                    scrolled.tryEmit(Unit)
                    return@LaunchedEffect
                }
                val scrollRemainingSections = (1f - thumbProportion) * maxRemainingSections
                val currentSection = layoutInfo.totalItemsCount - scrollRemainingSections
                val scrollSectionIndex = currentSection.toInt().coerceAtMost(layoutInfo.totalItemsCount)
                val expectedScrollItem = visibleItems.find { it.index == scrollSectionIndex } ?: visibleItems.first()
                val scrollRelativeOffset = expectedScrollItem.size * (currentSection - scrollSectionIndex)
                val scrollSectionOffset = (scrollRelativeOffset - scrollHeightPx).roundToInt()
                val scrollItemIndex = scrollSectionIndex.coerceIn(0, layoutInfo.totalItemsCount - 1)
                val scrollItemOffset = scrollSectionOffset + (scrollSectionIndex - scrollItemIndex) * bottomItem.size
                listState.scrollToItem(index = scrollItemIndex, scrollOffset = scrollItemOffset)
                scrolled.tryEmit(Unit)
            }

            // When list scrolled
            if (layoutInfo.totalItemsCount != 0 && !isThumbDragged) {
                val proportion = 1f - remainingSections / maxRemainingSections
                thumbOffsetY = trackHeightPx * proportion + thumbTopPadding
                if (stableScrollInProgress) scrolled.tryEmit(Unit)
            }

            // Thumb alpha
            val alpha = remember { Animatable(0f) }
            val isThumbVisible = alpha.value > 0f
            // PKM -->
            val thumbTouchVerticalPaddingPx = with(LocalDensity.current) { ThumbTouchVerticalPadding.toPx() }
            LaunchedEffect(isThumbDragged) {
                if (isThumbDragged) {
                    alpha.snapTo(1f)
                } else if (alpha.value > 0f) {
                    scrolled.tryEmit(Unit)
                }
            }
            // PKM <--
            LaunchedEffect(scrolled, alpha) {
                scrolled
                    .sample(100)
                    .collectLatest {
                        if (thumbAllowed()) {
                            alpha.snapTo(1f)
                            // PKM -->
                            snapshotFlow { isThumbDragged }.first { !it }
                            // PKM <--
                            delay(ScrollBarVisibilityDurationMillis)
                            alpha.animateTo(0f, animationSpec = ImmediateFadeOutAnimationSpec)
                        } else {
                            alpha.animateTo(0f, animationSpec = ImmediateFadeOutAnimationSpec)
                        }
                    }
            }

            Box(
                modifier = Modifier
                    // PKM -->
                    .offset { IntOffset(0, (thumbOffsetY - thumbTouchVerticalPaddingPx).roundToInt()) }
                    // PKM <--
                    .then(
                        // Recompose opts
                        // PKM -->
                        if (isThumbVisible) {
                            Modifier.draggable(
                                interactionSource = dragInteractionSource,
                                orientation = Orientation.Vertical,
                                startDragImmediately = true,
                                state = rememberDraggableState { delta ->
                                    val newOffsetY = thumbOffsetY + delta
                                    thumbOffsetY = newOffsetY.coerceIn(
                                        thumbTopPadding,
                                        thumbTopPadding + trackHeightPx,
                                    )
                                },
                            )
                        } else {
                            Modifier
                        },
                        // PKM <--
                    )
                    .then(
                        // Exclude thumb from gesture area only when needed
                        // PKM -->
                        if (isThumbVisible && !isThumbDragged) {
                            // PKM <--
                            Modifier.systemGestureExclusion()
                        } else {
                            Modifier
                        },
                    )
                    // PKM -->
                    .padding(
                        start = ThumbTouchStartPadding,
                        end = ThumbTouchEndPadding + endContentPadding,
                        top = ThumbTouchVerticalPadding,
                        bottom = ThumbTouchVerticalPadding,
                    )
                    .height(ThumbLength)
                    // PKM <--
                    .width(ThumbThickness)
                    .alpha(alpha.value)
                    .background(color = thumbColor, shape = ThumbShape),
            )
        }.map { it.measure(scrollerConstraints) }
        val scrollerWidth = scrollerPlaceable.fastMaxBy { it.width }?.width ?: 0

        layout(contentWidth, contentHeight) {
            contentPlaceable.fastForEach {
                it.place(0, 0)
            }
            scrollerPlaceable.fastForEach {
                it.placeRelative(contentWidth - scrollerWidth, 0)
            }
        }
    }
}

/*
    VerticalGridFastScroller was written with a regularity assumption, so it is slightly inaccurate for layouts with
    varying row sizes.
 */
// PKM -->
@Suppress("UNUSED_PARAMETER")
@Composable
fun VerticalGridFastScroller(
    state: LazyGridState,
    columns: GridCells,
    arrangement: Arrangement.Horizontal,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    thumbAllowed: () -> Boolean = { true },
    thumbColor: Color = MaterialTheme.colorScheme.primary,
    topContentPadding: Dp = Dp.Hairline,
    bottomContentPadding: Dp = Dp.Hairline,
    endContentPadding: Dp = Dp.Hairline,
    content: @Composable () -> Unit,
) {
    // PKM <--
    SubcomposeLayout(modifier = modifier) { constraints ->
        val contentPlaceable = subcompose("content", content).map { it.measure(constraints) }
        val contentHeight = contentPlaceable.fastMaxBy { it.height }?.height ?: 0
        val contentWidth = contentPlaceable.fastMaxBy { it.width }?.width ?: 0

        val scrollerConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val scrollerPlaceable = subcompose("scroller") {
            val layoutInfo = state.layoutInfo
            // PKM -->
            if (layoutInfo.visibleItemsInfo.isEmpty() || layoutInfo.totalItemsCount == 0) return@subcompose
            val dragInteractionSource = remember { MutableInteractionSource() }
            val isThumbDragged by dragInteractionSource.collectIsDraggedAsState()
            if (!state.canScrollForward && !state.canScrollBackward && !isThumbDragged) return@subcompose

            val thumbTopPadding = with(LocalDensity.current) { topContentPadding.toPx() }
            var thumbOffsetY by remember { mutableFloatStateOf(thumbTopPadding) }

            val scrolled = remember {
                MutableSharedFlow<Unit>(
                    extraBufferCapacity = 1,
                    onBufferOverflow = BufferOverflow.DROP_OLDEST,
                )
            }

            // state.isScrollInProgress occasionally flickers
            val scrollStateTracker = remember { MutableData(state.isScrollInProgress) }
            val stableScrollInProgress = scrollStateTracker.value || state.isScrollInProgress
            scrollStateTracker.value = state.isScrollInProgress

            val thumbBottomPadding = with(LocalDensity.current) { bottomContentPadding.toPx() }
            val heightPx = contentHeight.toFloat() -
                thumbTopPadding -
                thumbBottomPadding -
                state.layoutInfo.afterContentPadding
            val thumbHeightPx = with(LocalDensity.current) { ThumbLength.toPx() }
            val trackHeightPx = heightPx - thumbHeightPx
            val prevThumbTopPadding = remember { MutableData(thumbTopPadding) }
            val prevTrackHeightPx = remember { MutableData(trackHeightPx) }
            val trackChanged = thumbTopPadding != prevThumbTopPadding.value || trackHeightPx != prevTrackHeightPx.value
            if (isThumbDragged && prevTrackHeightPx.value > 0f && trackHeightPx > 0f) {
                if (trackChanged) {
                    val prevProportion = ((thumbOffsetY - prevThumbTopPadding.value) / prevTrackHeightPx.value)
                        .coerceIn(0f, 1f)
                    val newOffsetY = trackHeightPx * prevProportion + thumbTopPadding
                    logcat(LogPriority.DEBUG) {
                        "VerticalGridFastScroller adjusting thumbOffsetY on layout change during drag: " +
                            "oldOffset=$thumbOffsetY, newOffset=$newOffsetY, proportion=$prevProportion, " +
                            "topPadding: ${prevThumbTopPadding.value} -> $thumbTopPadding, " +
                            "trackHeight: ${prevTrackHeightPx.value} -> $trackHeightPx"
                    }
                    thumbOffsetY = newOffsetY.coerceIn(
                        thumbTopPadding,
                        thumbTopPadding + trackHeightPx,
                    )
                }
            }
            prevThumbTopPadding.value = thumbTopPadding
            prevTrackHeightPx.value = trackHeightPx

            val scrollHeightPx = contentHeight.toFloat() -
                layoutInfo.beforeContentPadding -
                layoutInfo.afterContentPadding -
                thumbBottomPadding
            val gridMetrics = computeGridScrollMetrics(
                visibleItems = layoutInfo.visibleItemsInfo.toFastScrollMetrics(),
                totalItemsCount = layoutInfo.totalItemsCount,
                scrollHeightPx = scrollHeightPx,
            ) ?: return@subcompose

            if (gridMetrics.scrollableItems < 0.05f && !isThumbDragged) return@subcompose

            // Freeze drag anchor for the entire drag session so variable row heights/spans
            // (e.g., author headers and partial rows) cannot cause feedback-loop jumping.
            val dragAnchor = remember { MutableData<GridFastScrollDragAnchor?>(null) }
            val prevDragTargetFloat = remember { MutableData<Float?>(null) }
            if (isThumbDragged) {
                if (dragAnchor.value == null && trackHeightPx > 0f) {
                    val startProportion = ((thumbOffsetY - thumbTopPadding) / trackHeightPx).coerceIn(0f, 1f)
                    dragAnchor.value = GridFastScrollDragAnchor(
                        startProportion = startProportion,
                        startScrolledItems = gridMetrics.scrolledItems,
                        endScrollableItems = max(gridMetrics.scrollableItems, gridMetrics.scrolledItems),
                    )
                    prevDragTargetFloat.value = gridMetrics.scrolledItems
                }
            } else {
                dragAnchor.value = null
                prevDragTargetFloat.value = null
            }

            // When thumb dragged
            LaunchedEffect(thumbOffsetY, isThumbDragged) {
                if (!isThumbDragged || trackHeightPx <= 0f) return@LaunchedEffect
                val currentLayoutInfo = state.layoutInfo
                if (currentLayoutInfo.totalItemsCount == 0 || currentLayoutInfo.visibleItemsInfo.isEmpty()) {
                    return@LaunchedEffect
                }
                val thumbProportion = ((thumbOffsetY - thumbTopPadding) / trackHeightPx).coerceIn(0f, 1f)
                if (thumbProportion <= 0.001f) {
                    prevDragTargetFloat.value = 0f
                    state.scrollToItem(index = 0, scrollOffset = 0)
                    scrolled.tryEmit(Unit)
                    return@LaunchedEffect
                }
                if (thumbProportion >= 0.999f) {
                    prevDragTargetFloat.value = currentLayoutInfo.totalItemsCount.toFloat()
                    state.scrollToItem(index = currentLayoutInfo.totalItemsCount - 1, scrollOffset = 0)
                    scrolled.tryEmit(Unit)
                    return@LaunchedEffect
                }

                val currentVisibleMetrics = currentLayoutInfo.visibleItemsInfo.toFastScrollMetrics()
                val activeAnchor = dragAnchor.value ?: run {
                    val fallbackMetrics = computeGridScrollMetrics(
                        visibleItems = currentVisibleMetrics,
                        totalItemsCount = currentLayoutInfo.totalItemsCount,
                        scrollHeightPx = scrollHeightPx,
                    ) ?: return@LaunchedEffect
                    GridFastScrollDragAnchor(
                        startProportion = thumbProportion,
                        startScrolledItems = fallbackMetrics.scrolledItems,
                        endScrollableItems = max(fallbackMetrics.scrollableItems, fallbackMetrics.scrolledItems),
                    ).also { dragAnchor.value = it }
                }

                val targetFloat = activeAnchor.targetScrolledItems(thumbProportion)
                val dragTarget = computeGridDragTarget(
                    targetFloat = targetFloat,
                    previousTargetFloat = prevDragTargetFloat.value,
                    visibleItems = currentVisibleMetrics,
                    totalItemsCount = currentLayoutInfo.totalItemsCount,
                    mainAxisItemSpacing = currentLayoutInfo.mainAxisItemSpacing,
                    currentFirstVisibleItemIndex = state.firstVisibleItemIndex,
                    currentFirstVisibleItemScrollOffset = state.firstVisibleItemScrollOffset,
                )
                prevDragTargetFloat.value = targetFloat
                if (dragTarget != null) {
                    state.scrollToItem(index = dragTarget.index, scrollOffset = dragTarget.scrollOffset)
                }
                scrolled.tryEmit(Unit)
            }

            // When list scrolled
            val lastScrollSync = remember(columns) { MutableData<Triple<Int, Int, Int>?>(null) }
            val currentScrollSync = Triple(
                state.firstVisibleItemIndex,
                state.firstVisibleItemScrollOffset,
                layoutInfo.totalItemsCount,
            )
            if (layoutInfo.totalItemsCount != 0 && !isThumbDragged) {
                val shouldSyncThumb = stableScrollInProgress ||
                    trackChanged ||
                    lastScrollSync.value != currentScrollSync
                if (shouldSyncThumb && trackHeightPx > 0f) {
                    val proportion = (gridMetrics.scrolledItems / gridMetrics.scrollableItems.coerceAtLeast(1f))
                        .coerceIn(0f, 1f)
                    thumbOffsetY = trackHeightPx * proportion + thumbTopPadding
                    lastScrollSync.value = currentScrollSync
                }
                if (stableScrollInProgress) scrolled.tryEmit(Unit)
            } else if (isThumbDragged) {
                lastScrollSync.value = currentScrollSync
            }
            // PKM <--

            // Thumb alpha
            val alpha = remember { Animatable(0f) }
            val isThumbVisible = alpha.value > 0f
            // PKM -->
            val thumbTouchVerticalPaddingPx = with(LocalDensity.current) { ThumbTouchVerticalPadding.toPx() }
            LaunchedEffect(isThumbDragged) {
                if (isThumbDragged) {
                    alpha.snapTo(1f)
                } else if (alpha.value > 0f) {
                    scrolled.tryEmit(Unit)
                }
            }
            // PKM <--
            LaunchedEffect(scrolled, alpha) {
                scrolled
                    .sample(100)
                    .collectLatest {
                        if (thumbAllowed()) {
                            alpha.snapTo(1f)
                            // PKM -->
                            snapshotFlow { isThumbDragged }.first { !it }
                            // PKM <--
                            delay(ScrollBarVisibilityDurationMillis)
                            alpha.animateTo(0f, animationSpec = ImmediateFadeOutAnimationSpec)
                        } else {
                            alpha.animateTo(0f, animationSpec = ImmediateFadeOutAnimationSpec)
                        }
                    }
            }

            Box(
                modifier = Modifier
                    // PKM -->
                    .offset { IntOffset(0, (thumbOffsetY - thumbTouchVerticalPaddingPx).roundToInt()) }
                    // PKM <--
                    .then(
                        // Recompose opts
                        // PKM -->
                        if (isThumbVisible) {
                            Modifier.draggable(
                                interactionSource = dragInteractionSource,
                                orientation = Orientation.Vertical,
                                startDragImmediately = true,
                                state = rememberDraggableState { delta ->
                                    val newOffsetY = thumbOffsetY + delta
                                    thumbOffsetY = newOffsetY.coerceIn(
                                        thumbTopPadding,
                                        thumbTopPadding + trackHeightPx,
                                    )
                                },
                            )
                        } else {
                            Modifier
                        },
                        // PKM <--
                    )
                    .then(
                        // Exclude thumb from gesture area only when needed
                        // PKM -->
                        if (isThumbVisible && !isThumbDragged) {
                            // PKM <--
                            Modifier.systemGestureExclusion()
                        } else {
                            Modifier
                        },
                    )
                    // PKM -->
                    .padding(
                        start = ThumbTouchStartPadding,
                        end = ThumbTouchEndPadding + endContentPadding,
                        top = ThumbTouchVerticalPadding,
                        bottom = ThumbTouchVerticalPadding,
                    )
                    .height(ThumbLength)
                    // PKM <--
                    .width(ThumbThickness)
                    .alpha(alpha.value)
                    .background(color = thumbColor, shape = ThumbShape),
            )
        }.map { it.measure(scrollerConstraints) }
        val scrollerWidth = scrollerPlaceable.fastMaxBy { it.width }?.width ?: 0

        layout(contentWidth, contentHeight) {
            contentPlaceable.fastForEach {
                it.place(0, 0)
            }
            scrollerPlaceable.fastForEach {
                it.placeRelative(contentWidth - scrollerWidth, 0)
            }
        }
    }
}

// PKM -->
private fun List<LazyGridItemInfo>.toFastScrollMetrics(): List<GridFastScrollItemMetrics> {
    return map {
        GridFastScrollItemMetrics(
            index = it.index,
            row = it.row,
            top = it.offset.y,
            height = it.size.height,
        )
    }
}
// PKM <--

private class MutableData<T>(var value: T)

object Scroller {
    const val STICKY_HEADER_KEY_PREFIX = "sticky:"
}

private val ThumbLength = 48.dp
private val ThumbThickness = 12.dp
// PKM -->
private val ThumbTouchStartPadding = 12.dp
private val ThumbTouchEndPadding = 8.dp
private val ThumbTouchVerticalPadding = 8.dp
// PKM <--
private val ThumbShape = RoundedCornerShape(ThumbThickness / 2)
private val ScrollBarVisibilityDurationMillis = 2000L
private val ImmediateFadeOutAnimationSpec = tween<Float>(
    durationMillis = ViewConfiguration.getScrollBarFadeDuration(),
)

private val LazyListItemInfo.top: Int
    get() = offset

private val LazyListItemInfo.bottom: Int
    get() = offset + size
