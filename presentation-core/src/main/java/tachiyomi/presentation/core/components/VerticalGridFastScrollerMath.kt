package tachiyomi.presentation.core.components

import androidx.compose.ui.util.fastFirstOrNull
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.fastLastOrNull
import kotlin.math.max
import kotlin.math.roundToInt

// PKM -->
data class GridFastScrollItemMetrics(
    val index: Int,
    val row: Int,
    val top: Int,
    val height: Int,
) {
    val bottom: Int get() = top + height
}

data class GridFastScrollMetrics(
    val scrolledItems: Float,
    val remainingItems: Float,
) {
    val scrollableItems: Float get() = scrolledItems + remainingItems
}

data class GridFastScrollDragAnchor(
    val startProportion: Float,
    val startScrolledItems: Float,
    val endScrollableItems: Float,
) {
    fun targetScrolledItems(thumbProportion: Float): Float {
        val clamped = thumbProportion.coerceIn(0f, 1f)
        val safeEnd = max(endScrollableItems, startScrolledItems)
        return when {
            clamped <= startProportion -> {
                if (startProportion <= 0.0001f) {
                    0f
                } else {
                    (clamped / startProportion) * startScrolledItems
                }
            }
            else -> {
                val remainingSpan = 1f - startProportion
                if (remainingSpan <= 0.0001f) {
                    safeEnd
                } else {
                    startScrolledItems + ((clamped - startProportion) / remainingSpan) * (safeEnd - startScrolledItems)
                }
            }
        }
    }
}

data class GridFastScrollTarget(
    val index: Int,
    val scrollOffset: Int,
)

fun computeGridScrollMetrics(
    visibleItems: List<GridFastScrollItemMetrics>,
    totalItemsCount: Int,
    scrollHeightPx: Float,
): GridFastScrollMetrics? {
    if (visibleItems.isEmpty() || totalItemsCount <= 0) return null

    val placedItems = visibleItems.filter { it.row >= 0 }.ifEmpty { visibleItems }
    val topItem = placedItems.fastFirstOrNull { it.bottom >= 0 } ?: placedItems.first()
    val bottomItem = placedItems.fastLastOrNull { it.top <= scrollHeightPx } ?: placedItems.last()

    var topRowFirstIndex = topItem.index
    var topRowCount = 0
    var topRowHeight = topItem.height
    var bottomRowLastIndex = bottomItem.index
    var bottomRowCount = 0
    var bottomRowHeight = bottomItem.height
    var bottomRowBottom = bottomItem.bottom

    placedItems.fastForEach { item ->
        if (item.row == topItem.row) {
            if (item.index < topRowFirstIndex) topRowFirstIndex = item.index
            topRowCount++
            if (item.height > topRowHeight) topRowHeight = item.height
        }
        if (item.row == bottomItem.row) {
            if (item.index > bottomRowLastIndex) bottomRowLastIndex = item.index
            bottomRowCount++
            if (item.height > bottomRowHeight) bottomRowHeight = item.height
            if (item.bottom > bottomRowBottom) bottomRowBottom = item.bottom
        }
    }

    val topHiddenProportion = (-topItem.top.toFloat() / topRowHeight.coerceAtLeast(1)).coerceIn(0f, 1f)
    val bottomHiddenProportion = ((bottomRowBottom - scrollHeightPx) / bottomRowHeight.coerceAtLeast(1))
        .coerceIn(0f, 1f)

    val scrolledItems = topRowFirstIndex + topHiddenProportion * topRowCount.coerceAtLeast(1)
    val remainingItems = (totalItemsCount - 1 - bottomRowLastIndex).coerceAtLeast(0) +
        bottomHiddenProportion * bottomRowCount.coerceAtLeast(1)

    return GridFastScrollMetrics(
        scrolledItems = scrolledItems,
        remainingItems = remainingItems,
    )
}

fun computeGridDragTarget(
    targetFloat: Float,
    previousTargetFloat: Float?,
    visibleItems: List<GridFastScrollItemMetrics>,
    totalItemsCount: Int,
    mainAxisItemSpacing: Int,
    currentFirstVisibleItemIndex: Int,
    currentFirstVisibleItemScrollOffset: Int,
): GridFastScrollTarget? {
    if (totalItemsCount <= 0) return null

    val clampedTarget = targetFloat.coerceIn(0f, (totalItemsCount - 1).toFloat())
    val targetIndex = clampedTarget.toInt().coerceIn(0, totalItemsCount - 1)
    val placedItems = visibleItems.filter { it.row >= 0 }
    val matchingItem = placedItems.fastFirstOrNull { it.index == targetIndex }

    val candidate = if (matchingItem != null) {
        var rowFirstIndex = matchingItem.index
        var rowCount = 0
        var rowHeight = matchingItem.height
        placedItems.fastForEach { item ->
            if (item.row == matchingItem.row) {
                if (item.index < rowFirstIndex) rowFirstIndex = item.index
                rowCount++
                if (item.height > rowHeight) rowHeight = item.height
            }
        }
        val rowStep = (rowHeight + mainAxisItemSpacing).coerceAtLeast(1)
        val rowProgress = ((clampedTarget - rowFirstIndex) / rowCount.coerceAtLeast(1)).coerceIn(0f, 1f)
        val scrollOffset = (rowProgress * rowStep).roundToInt().coerceIn(0, (rowStep - 1).coerceAtLeast(0))
        GridFastScrollTarget(index = rowFirstIndex, scrollOffset = scrollOffset)
    } else {
        GridFastScrollTarget(index = targetIndex, scrollOffset = 0)
    }

    if (previousTargetFloat != null) {
        val draggingDown = targetFloat > previousTargetFloat
        val draggingUp = targetFloat < previousTargetFloat
        if (draggingDown && isBeforePosition(candidate, currentFirstVisibleItemIndex, currentFirstVisibleItemScrollOffset)) {
            return null
        }
        if (draggingUp && isAfterPosition(candidate, currentFirstVisibleItemIndex, currentFirstVisibleItemScrollOffset)) {
            return null
        }
    }

    return candidate
}

private fun isBeforePosition(
    target: GridFastScrollTarget,
    currentIndex: Int,
    currentScrollOffset: Int,
): Boolean {
    return target.index < currentIndex ||
        (target.index == currentIndex && target.scrollOffset < currentScrollOffset)
}

private fun isAfterPosition(
    target: GridFastScrollTarget,
    currentIndex: Int,
    currentScrollOffset: Int,
): Boolean {
    return target.index > currentIndex ||
        (target.index == currentIndex && target.scrollOffset > currentScrollOffset)
}
// PKM <--
