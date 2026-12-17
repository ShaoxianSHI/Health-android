package io.github.shaoxianshi.health.ui.calendar

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.YearMonth

class CalendarPagingTest {
    @Test
    fun monthPageRoundTripsAndMovesOneMonthPerPage() {
        val month = YearMonth.of(2026, 11)
        val page = pageOfMonth(month)

        assertEquals(month, monthAtPage(page))
        assertEquals(month.plusMonths(1), monthAtPage(page + 1))
        assertEquals(month.minusMonths(1), monthAtPage(page - 1))
    }

    @Test
    fun epochMonthMapsToFirstPage() {
        assertEquals(0, pageOfMonth(YearMonth.of(1900, 1)))
    }
}
