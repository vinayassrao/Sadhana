package com.vinay.routine.weekly_routine_widget

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class WidgetDateSelectionTest
{
    @Test
    fun firstRunSelectsAndRecordsToday()
    {
        val store = InMemoryKeyValueStore()
        val today = LocalDate.of(2026, 12, 17)

        val selected = RoutineWidgetProvider.selectedDateForCurrentWeek(store, today)

        assertEquals(today, selected)
        assertEquals(today.toString(), store.readString(SchemaKeys.KEY_WIDGET_LAST_TODAY))
        assertEquals(today.toString(), store.readString(SchemaKeys.KEY_WIDGET_DATE))
    }

    @Test
    fun manualWeekdaySelectionRemainsSelectedForTheSameDay()
    {
        val store = InMemoryKeyValueStore()
        val today = LocalDate.of(2026, 12, 17)
        RoutineWidgetProvider.selectedDateForCurrentWeek(store, today)
        val selectedDay = LocalDate.of(2026, 12, 15)
        store.writeString(SchemaKeys.KEY_WIDGET_DATE, selectedDay.toString())

        assertEquals(
            selectedDay,
            RoutineWidgetProvider.selectedDateForCurrentWeek(store, today),
        )
    }

    @Test
    fun midnightRolloverWithinTheWeekSelectsTheNewToday()
    {
        val store = InMemoryKeyValueStore()
        val yesterday = LocalDate.of(2026, 12, 17)
        RoutineWidgetProvider.selectedDateForCurrentWeek(store, yesterday)
        store.writeString(SchemaKeys.KEY_WIDGET_DATE, "2026-12-15")
        val today = yesterday.plusDays(1)

        assertEquals(
            today,
            RoutineWidgetProvider.selectedDateForCurrentWeek(store, today),
        )
        assertEquals(today.toString(), store.readString(SchemaKeys.KEY_WIDGET_LAST_TODAY))
    }

    @Test
    fun movingIntoTheNextWidgetWeekSelectsTheNewToday()
    {
        val store = InMemoryKeyValueStore()
        val yesterday = LocalDate.of(2026, 12, 19)
        RoutineWidgetProvider.selectedDateForCurrentWeek(store, yesterday)
        store.writeString(SchemaKeys.KEY_WIDGET_DATE, "2026-12-18")
        val today = yesterday.plusDays(1)

        assertEquals(
            today,
            RoutineWidgetProvider.selectedDateForCurrentWeek(store, today),
        )
    }
}
