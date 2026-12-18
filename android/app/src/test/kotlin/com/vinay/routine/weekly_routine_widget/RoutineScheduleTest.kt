package com.vinay.routine.weekly_routine_widget

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RoutineScheduleTest
{
    @Test
    fun contestIsPlacedImmediatelyBeforeCodingPlatforms()
    {
        val plan = RoutineSchedule.buildPlan(
            LocalDate.of(2026, 2, 25),
            DayMeta(contest = true),
            JSONArray(),
        )
        val ids = itemIds(plan)
        val contestIndex = ids.indexOf("contest")
        val codingIndex = ids.indexOf("coding")

        assertEquals(codingIndex - 1, contestIndex)
        assertEquals(
            "Rated contest & upsolving",
            plan.optJSONObject(contestIndex)?.optString("detail"),
        )
    }

    @Test
    fun fastingRemovesJogAndWorkoutWhileSankashtiAddsTemple()
    {
        val plan = RoutineSchedule.buildPlan(
            LocalDate.of(2026, 2, 25),
            DayMeta(fasting = true, sankashti = true),
            JSONArray(),
        )
        val ids = itemIds(plan)

        assertFalse(ids.contains("jog"))
        assertFalse(ids.contains("workout"))
        assertTrue(ids.contains("temple"))
    }

    @Test
    fun morningAndEveningSandhyavandhaneAppearEveryDayIncludingFasting()
    {
        val firstDay = LocalDate.of(2026, 2, 22)
        for (offset in 0L..6L)
        {
            for (fasting in listOf(false, true))
            {
                val plan = RoutineSchedule.buildPlan(
                    firstDay.plusDays(offset),
                    DayMeta(fasting = fasting),
                    JSONArray(),
                )
                val ids = itemIds(plan)
                val morningIndex = ids.indexOf("sandhya_am")
                val morningSlokasIndex = ids.indexOf("slokas_am")
                val eveningIndex = ids.indexOf("sandhya_pm")
                val eveningSlokasIndex = ids.indexOf("slokas_pm")

                assertTrue(morningIndex >= 0)
                assertEquals(morningIndex + 1, morningSlokasIndex)
                assertTrue(eveningIndex >= 0)
                assertEquals(eveningIndex + 1, eveningSlokasIndex)
            }
        }
    }

    private fun itemIds(plan: JSONArray): List<String>
    {
        val ids = ArrayList<String>(plan.length())
        for (index in 0 until plan.length())
        {
            ids.add(plan.optJSONObject(index)?.optString("id").orEmpty())
        }
        return ids
    }
}
