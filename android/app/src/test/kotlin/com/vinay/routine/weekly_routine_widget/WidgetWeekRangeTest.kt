package com.vinay.routine.weekly_routine_widget

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class WidgetWeekRangeTest
{
    @Test
    fun rangeStartsSundayAndContainsSevenConsecutiveDates()
    {
        val days = WidgetWeekRange.daysFor(LocalDate.of(2026, 1, 1))

        assertEquals(LocalDate.of(2025, 12, 28), days.first())
        assertEquals(LocalDate.of(2026, 1, 3), days.last())
        assertEquals(7, days.size)
        for (index in 1 until days.size)
        {
            assertEquals(days[index - 1].plusDays(1), days[index])
        }
    }
}
