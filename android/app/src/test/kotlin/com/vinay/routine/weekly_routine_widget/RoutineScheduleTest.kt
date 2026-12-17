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
