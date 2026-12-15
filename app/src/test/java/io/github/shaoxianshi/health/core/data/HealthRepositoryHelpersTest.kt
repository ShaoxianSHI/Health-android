package io.github.shaoxianshi.health.core.data

import io.github.shaoxianshi.health.core.model.DateRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HealthRepositoryHelpersTest {
    @Test
    fun splitRangeCoversEveryDayWithoutOverlap() {
        val from = LocalDate.of(2026, 12, 1)
        val to = LocalDate.of(2026, 12, 31)

        val thirtyDayChunks = splitRange(from, to, maxDays = 30)
        assertEquals(
            listOf(
                DateRange(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 30)),
                DateRange(LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 31)),
            ),
            thirtyDayChunks,
        )

        val single = splitRange(from, from, maxDays = 30)
        assertEquals(listOf(DateRange(from, from)), single)

        val chunks = splitRange(from, to, maxDays = 7)
        assertEquals(from, chunks.first().from)
        assertEquals(to, chunks.last().to)
        assertTrue(chunks.all { !it.to.isBefore(it.from) })
        chunks.zipWithNext().forEach { (a, b) ->
            assertEquals(a.to.plusDays(1), b.from)
        }
    }

    @Test
    fun mergeRangesCombinesOverlapsAndAdjacentRangesButKeepsGaps() {
        val existing = listOf(
            DateRange(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)),
            DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31)),
        )
        val merged = mergeRanges(existing, DateRange(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)))
        assertEquals(
            listOf(DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31))),
            merged,
        )

        val withGap = mergeRanges(
            listOf(DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31))),
            DateRange(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31)),
        )
        assertEquals(2, withGap.size)
        assertFalse(withGap.first().overlapsOrTouches(withGap.last()))
        assertTrue(withGap.last().contains(LocalDate.of(2026, 3, 15), LocalDate.of(2026, 3, 20)))
    }
}
