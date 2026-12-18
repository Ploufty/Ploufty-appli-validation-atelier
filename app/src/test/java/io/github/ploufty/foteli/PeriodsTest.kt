package io.github.ploufty.foteli

import io.github.ploufty.foteli.data.Periods
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Test

class PeriodsTest {
    @Test fun monthsToPeriods() {
        assertEquals(listOf(3, 3, 4, 4, 5, 5, 5, 5, 1, 1, 2, 2), (1..12).map { Periods.ofMonth(it) })
    }

    @Test fun overrideWins() {
        val december = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 18) }.timeInMillis
        assertEquals(2, Periods.current(0, december))
        assertEquals(4, Periods.current(4, december))
        assertEquals(2, Periods.current(9, december))
    }
}
