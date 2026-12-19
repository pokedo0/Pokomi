package eu.kanade.presentation.browse

import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.SearchItemResult
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test

class GlobalSearchSubscribedSourceOrderTest {

    @Test
    fun `prioritizeSubscribedSource places subscribed source first while preserving other order`() {
        val sourceA = fakeSource(id = 1L, name = "A")
        val sourceB = fakeSource(id = 2L, name = "B")
        val sourceC = fakeSource(id = 3L, name = "C")
        val sourceD = fakeSource(id = 4L, name = "D")
        val items = linkedMapOf<Source, SearchItemResult>(
            sourceA to SearchItemResult.Loading,
            sourceB to SearchItemResult.Loading,
            sourceC to SearchItemResult.Loading,
            sourceD to SearchItemResult.Loading,
        )

        val sorted = prioritizeSubscribedSource(items, subscribedSourceId = 3L)

        sorted.map { it.first.id } shouldBe listOf(3L, 1L, 2L, 4L)
    }

    @Test
    fun `prioritizeSubscribedSource keeps original order when subscribed source is null or absent`() {
        val sourceA = fakeSource(id = 1L, name = "A")
        val sourceB = fakeSource(id = 2L, name = "B")
        val items = linkedMapOf<Source, SearchItemResult>(
            sourceA to SearchItemResult.Loading,
            sourceB to SearchItemResult.Loading,
        )

        prioritizeSubscribedSource(items, subscribedSourceId = null).map { it.first.id } shouldBe listOf(1L, 2L)
        prioritizeSubscribedSource(items, subscribedSourceId = 99L).map { it.first.id } shouldBe listOf(1L, 2L)
    }

    private fun fakeSource(id: Long, name: String): Source {
        return mockk {
            every { this@mockk.id } returns id
            every { this@mockk.name } returns name
        }
    }
}
