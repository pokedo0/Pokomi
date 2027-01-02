package tachiyomi.presentation.core.components

import io.kotest.matchers.floats.shouldBeWithinPercentageOf
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.jupiter.api.Test

class VerticalGridFastScrollerTest {

    private data class RowLayout(
        val row: Int,
        val indices: IntRange,
        val height: Int,
        val top: Int,
    )

    private fun buildAuthorGridLayout(spacing: Int = 24): Pair<List<RowLayout>, Int> {
        val rows = mutableListOf<RowLayout>()
        var nextIndex = 0
        var nextRow = 0
        var currentTop = 0

        // Mix of small authors (1-2 manga), medium authors (4-5 manga), and big authors (12 manga)
        val authorSizes = listOf(1, 2, 12, 1, 1, 4, 2, 9, 1, 5, 3, 1, 8, 2, 1)
        for (mangaCount in authorSizes) {
            // Full-width collapsible author header row (short, 1 item)
            rows += RowLayout(
                row = nextRow++,
                indices = nextIndex..nextIndex,
                height = 110,
                top = currentTop,
            )
            nextIndex += 1
            currentTop += 110 + spacing

            var remaining = mangaCount
            while (remaining > 0) {
                val countInRow = minOf(3, remaining)
                val height = if (nextRow % 2 == 0) 480 else 520
                rows += RowLayout(
                    row = nextRow++,
                    indices = nextIndex until (nextIndex + countInRow),
                    height = height,
                    top = currentTop,
                )
                nextIndex += countInRow
                remaining -= countInRow
                currentTop += height + spacing
            }
        }
        return rows to nextIndex
    }

    private fun visibleItemsAt(
        rows: List<RowLayout>,
        scrollY: Int,
        viewportHeight: Int,
    ): List<GridFastScrollItemMetrics> {
        return rows.flatMap { row ->
            val top = row.top - scrollY
            val bottom = top + row.height
            if (bottom <= 0 || top >= viewportHeight) {
                emptyList()
            } else {
                row.indices.map { index ->
                    GridFastScrollItemMetrics(
                        index = index,
                        row = row.row,
                        top = top,
                        height = row.height,
                    )
                }
            }
        }
    }

    private fun resolveScrollY(
        rows: List<RowLayout>,
        target: GridFastScrollTarget,
        maxScrollY: Int,
    ): Int {
        val row = rows.first { target.index in it.indices }
        return (row.top + target.scrollOffset).coerceIn(0, maxScrollY)
    }

    private fun firstVisiblePosition(rows: List<RowLayout>, scrollY: Int): Pair<Int, Int> {
        val firstVisibleRow = rows.firstOrNull { it.top + it.height > scrollY } ?: rows.last()
        return firstVisibleRow.indices.first to (scrollY - firstVisibleRow.top).coerceAtLeast(0)
    }

    @Test
    fun `anchor matches current position on drag start and is strictly monotonic`() {
        val anchor = GridFastScrollDragAnchor(
            startProportion = 0.4f,
            startScrolledItems = 35f,
            endScrollableItems = 90f,
        )

        anchor.targetScrolledItems(0f) shouldBe 0f
        anchor.targetScrolledItems(0.4f).shouldBeWithinPercentageOf(35f, 0.001)
        anchor.targetScrolledItems(1f).shouldBeWithinPercentageOf(90f, 0.001)

        var prev = -1f
        for (step in 0..200) {
            val proportion = step / 200f
            val value = anchor.targetScrolledItems(proportion)
            (value >= prev) shouldBe true
            prev = value
        }
    }

    @Test
    fun `dragging down and up across mixed author headers and partial rows never twitches backwards`() {
        val spacing = 24
        val viewportHeight = 1800
        val (rows, totalItems) = buildAuthorGridLayout(spacing = spacing)
        val totalContentHeight = rows.last().top + rows.last().height
        val maxScrollY = (totalContentHeight - viewportHeight).coerceAtLeast(0)

        var scrollY = 0
        val startMetrics = computeGridScrollMetrics(
            visibleItems = visibleItemsAt(rows, scrollY, viewportHeight),
            totalItemsCount = totalItems,
            scrollHeightPx = viewportHeight.toFloat(),
        )
        startMetrics shouldNotBe null
        startMetrics!!.scrolledItems shouldBe 0f

        val downAnchor = GridFastScrollDragAnchor(
            startProportion = 0f,
            startScrolledItems = startMetrics.scrolledItems,
            endScrollableItems = startMetrics.scrollableItems,
        )

        var prevTargetFloat: Float? = startMetrics.scrolledItems
        for (step in 1..200) {
            val proportion = step / 200f
            val targetFloat = downAnchor.targetScrolledItems(proportion)
            val (curIdx, curOff) = firstVisiblePosition(rows, scrollY)
            val target = computeGridDragTarget(
                targetFloat = targetFloat,
                previousTargetFloat = prevTargetFloat,
                visibleItems = visibleItemsAt(rows, scrollY, viewportHeight),
                totalItemsCount = totalItems,
                mainAxisItemSpacing = spacing,
                currentFirstVisibleItemIndex = curIdx,
                currentFirstVisibleItemScrollOffset = curOff,
            )
            prevTargetFloat = targetFloat
            if (target != null) {
                val nextScrollY = resolveScrollY(rows, target, maxScrollY)
                nextScrollY shouldBeGreaterThanOrEqual scrollY
                scrollY = nextScrollY
            }
        }

        // Now snap to bottom and drag all the way back up: scrollY must never jump downwards.
        scrollY = maxScrollY
        val bottomMetrics = computeGridScrollMetrics(
            visibleItems = visibleItemsAt(rows, scrollY, viewportHeight),
            totalItemsCount = totalItems,
            scrollHeightPx = viewportHeight.toFloat(),
        )!!
        bottomMetrics.remainingItems shouldBe 0f

        val upAnchor = GridFastScrollDragAnchor(
            startProportion = 1f,
            startScrolledItems = bottomMetrics.scrolledItems,
            endScrollableItems = bottomMetrics.scrollableItems,
        )
        prevTargetFloat = bottomMetrics.scrolledItems
        for (step in 199 downTo 0) {
            val proportion = step / 200f
            val targetFloat = upAnchor.targetScrolledItems(proportion)
            val (curIdx, curOff) = firstVisiblePosition(rows, scrollY)
            val target = computeGridDragTarget(
                targetFloat = targetFloat,
                previousTargetFloat = prevTargetFloat,
                visibleItems = visibleItemsAt(rows, scrollY, viewportHeight),
                totalItemsCount = totalItems,
                mainAxisItemSpacing = spacing,
                currentFirstVisibleItemIndex = curIdx,
                currentFirstVisibleItemScrollOffset = curOff,
            )
            prevTargetFloat = targetFloat
            if (target != null) {
                val nextScrollY = resolveScrollY(rows, target, maxScrollY)
                nextScrollY shouldBeLessThanOrEqual scrollY
                scrollY = nextScrollY
            }
        }
        scrollY shouldBe 0
    }

    @Test
    fun `upward drag blocks opposite-direction snap after off-screen landing on mid-row item`() {
        val visibleItems = listOf(
            GridFastScrollItemMetrics(index = 78, row = 26, top = 0, height = 500),
            GridFastScrollItemMetrics(index = 79, row = 26, top = 0, height = 500),
            GridFastScrollItemMetrics(index = 80, row = 26, top = 0, height = 500),
        )

        val target = computeGridDragTarget(
            targetFloat = 79.2f,
            previousTargetFloat = 79.5f,
            visibleItems = visibleItems,
            totalItemsCount = 120,
            mainAxisItemSpacing = 24,
            currentFirstVisibleItemIndex = 78,
            currentFirstVisibleItemScrollOffset = 0,
        )

        target shouldBe null
    }
}
