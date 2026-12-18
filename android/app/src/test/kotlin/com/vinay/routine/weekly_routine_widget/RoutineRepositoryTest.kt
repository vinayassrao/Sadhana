package com.vinay.routine.weekly_routine_widget

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutineRepositoryTest
{
    @Test
    fun cachedLegacySandhyavandhanePlanUpgradesToMorningAndEveningChecks()
    {
        val date = "2026-02-25"
        val legacyPlan = JSONArray().put(JSONObject().put("id", "sandhya"))
        val store = InMemoryKeyValueStore()
        store.writeString(
            SchemaKeys.KEY_PLAN,
            JSONObject().put(date, legacyPlan).toString(),
        )
        val repository = RoutineRepository(store)

        val ids = planIds(repository.planFor(date))

        assertFalse(ids.contains("sandhya"))
        assertTrue(ids.contains("sandhya_am"))
        assertTrue(ids.contains("sandhya_pm"))
    }

    @Test
    fun modeChangesRebuildThePlanWithoutDroppingCustomEntries()
    {
        val date = "2026-02-25"
        val custom = JSONArray()
        custom.put(
            JSONObject()
                .put("id", "custom_reading")
                .put("title", "Reading")
                .put("isList", false)
                .put("subs", JSONArray()),
        )
        val store = InMemoryKeyValueStore()
        store.writeString(
            SchemaKeys.KEY_CUSTOM,
            JSONObject().put(date, custom).toString(),
        )
        val repository = RoutineRepository(store)

        assertEquals(true, repository.toggleMode(date, "fasting"))
        assertTrue(repository.metaFor(date).fasting)
        var ids = planIds(repository.planFor(date))
        assertFalse(ids.contains("jog"))
        assertFalse(ids.contains("workout"))
        assertTrue(ids.contains("custom_reading"))

        assertEquals(false, repository.toggleMode(date, "fasting"))
        assertFalse(repository.metaFor(date).fasting)
        ids = planIds(repository.planFor(date))
        assertTrue(ids.contains("jog"))
        assertTrue(ids.contains("workout"))
        assertTrue(ids.contains("custom_reading"))
    }

    private fun planIds(plan: JSONArray): List<String>
    {
        val ids = ArrayList<String>(plan.length())
        for (index in 0 until plan.length())
        {
            ids.add(plan.optJSONObject(index)?.optString("id").orEmpty())
        }
        return ids
    }
}
