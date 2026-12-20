package com.vinay.routine.weekly_routine_widget

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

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

    @Test
    fun completedDayStreakCountsConsecutiveFullyDoneDays()
    {
        val today = "2026-03-03"
        val yesterday = "2026-03-02"
        val previous = "2026-03-01"
        val plan = JSONArray()
            .put(JSONObject().put("id", "task_a"))
            .put(JSONObject().put("id", "task_b"))
        val plans = JSONObject()
            .put(today, plan)
            .put(yesterday, plan)
            .put(previous, plan)
        val done = JSONObject()
            .put(today, JSONArray().put("task_a").put("task_b"))
            .put(yesterday, JSONArray().put("task_a").put("task_b"))
            .put(previous, JSONArray().put("task_a"))
        val store = InMemoryKeyValueStore()
        store.writeString(SchemaKeys.KEY_PLAN, plans.toString())
        store.writeString(SchemaKeys.KEY_DONE, done.toString())

        assertEquals(
            2,
            RoutineRepository(store).completedDayStreak(LocalDate.parse(today)),
        )
    }

    @Test
    fun removingCustomTaskClearsItsPlanStateSubtasksAndReminders()
    {
        val date = "2026-02-25"
        val id = "c_example"
        val subId = "c_example_sub"
        val custom = JSONObject().put(
            date,
            JSONArray().put(
                JSONObject()
                    .put("id", id)
                    .put("title", "Reading")
                    .put("isList", true)
                    .put("subs", JSONArray().put(JSONObject().put("id", subId))),
            ),
        )
        val plan = JSONObject().put(
            date,
            JSONArray()
                .put(JSONObject().put("id", "keep"))
                .put(
                    JSONObject()
                        .put("id", id)
                        .put("subs", JSONArray().put(JSONObject().put("id", subId))),
                ),
        )
        val done = JSONObject().put(
            date,
            JSONArray().put("keep").put(id).put(subId),
        )
        val reminders = JSONObject().put(
            date,
            JSONObject()
                .put(id, "08:00")
                .put(subId, "09:00")
                .put("keep", "10:00"),
        )
        val store = InMemoryKeyValueStore()
        store.writeString(SchemaKeys.KEY_CUSTOM, custom.toString())
        store.writeString(SchemaKeys.KEY_PLAN, plan.toString())
        store.writeString(SchemaKeys.KEY_DONE, done.toString())
        store.writeString(
            SchemaKeys.KEY_EXPANDED,
            JSONArray().put("$date|$id").put("$date|keep").toString(),
        )
        store.writeString(SchemaKeys.KEY_REMINDERS, reminders.toString())
        val repository = RoutineRepository(store)

        repository.removeCustom(date, id)

        assertTrue(repository.customTasksFor(date).isEmpty())
        assertFalse(planIds(repository.planFor(date)).contains(id))
        assertEquals(setOf("keep"), repository.doneSetFor(date))
        assertEquals(setOf("$date|keep"), repository.expandedSet())
        assertNull(repository.reminderFor(date, id))
        assertNull(repository.reminderFor(date, subId))
        assertEquals("10:00", repository.reminderFor(date, "keep")?.time)
        assertEquals(1, repository.allReminders().optJSONObject(date)?.length() ?: 0)
    }

    @Test
    fun customTasksForReturnsOnlyNamedTopLevelCustomTasks()
    {
        val date = "2026-02-25"
        val custom = JSONArray()
            .put(
                JSONObject()
                    .put("id", "c_reading")
                    .put("title", "Reading")
                    .put("subs", JSONArray().put(JSONObject().put("id", "c_reading_sub"))),
            )
            .put(JSONObject().put("id", "template_task").put("title", "Jogging"))
            .put(JSONObject().put("id", "c_untitled").put("title", ""))
        val store = InMemoryKeyValueStore()
        store.writeString(SchemaKeys.KEY_CUSTOM, JSONObject().put(date, custom).toString())
        val repository = RoutineRepository(store)

        assertEquals(
            listOf("c_reading" to "Reading"),
            repository.customTasksFor(date),
        )
    }

    @Test
    fun templateChangesRebuildPlansWithoutDroppingSavedState()
    {
        val date = "2026-02-25"
        val store = InMemoryKeyValueStore()
        val templateStore = RoutineTemplateStore(store)
        val template = templateStore.loadTemplate()
        val repository = RoutineRepository(store)
        repository.planFor(date)
        repository.toggleDone(date, "jog")
        repository.setReminder(date, "jog", "08:00", true)
        repository.addCustom(date, "Reading", false)
        val customId = planIds(repository.planFor(date)).first(
            {
                id -> id.startsWith("c_")
            },
        )
        val updatedTasks = template.tasks.filter(
            {
                task -> task.id != "jog"
            },
        )
        templateStore.saveTemplate(template.copy(tasks = updatedTasks))
        repository.syncPlansWithTemplate()

        val refreshedIds = planIds(repository.planFor(date))

        assertFalse(refreshedIds.contains("jog"))
        assertTrue(refreshedIds.contains(customId))
        assertTrue(repository.doneSetFor(date).contains("jog"))
        assertEquals("08:00", repository.reminderFor(date, "jog")?.time)
    }

    @Test
    fun templateSyncRebuildsCurrentAndFuturePlansWithoutChangingSavedState()
    {
        val date = LocalDate.now().toString()
        val futureDate = LocalDate.now().plusDays(14).toString()
        val store = InMemoryKeyValueStore()
        val templateStore = RoutineTemplateStore(store)
        val template = templateStore.loadTemplate()
        val repository = RoutineRepository(store)
        repository.planFor(date)
        repository.planFor(futureDate)
        repository.toggleDone(date, "jog")
        repository.setReminder(date, "jog", "08:00", true)
        repository.addCustom(date, "Reading", false)
        repository.toggleExpanded(date, "jog")
        val doneBeforeSync = store.readString(SchemaKeys.KEY_DONE)
        val reminderBeforeSync = store.readString(SchemaKeys.KEY_REMINDERS)
        val customBeforeSync = store.readString(SchemaKeys.KEY_CUSTOM)
        val expandedBeforeSync = store.readString(SchemaKeys.KEY_EXPANDED)
        val updatedTasks = template.tasks.filter(
            {
                task -> task.id != "jog"
            },
        )
        templateStore.saveTemplate(template.copy(tasks = updatedTasks))

        repository.syncPlansWithTemplate()

        assertFalse(planIds(repository.planFor(date)).contains("jog"))
        assertFalse(planIds(repository.planFor(futureDate)).contains("jog"))
        assertEquals(doneBeforeSync, store.readString(SchemaKeys.KEY_DONE))
        assertEquals(reminderBeforeSync, store.readString(SchemaKeys.KEY_REMINDERS))
        assertEquals(customBeforeSync, store.readString(SchemaKeys.KEY_CUSTOM))
        assertEquals(expandedBeforeSync, store.readString(SchemaKeys.KEY_EXPANDED))
        var hasCustomTask = false
        for (id in planIds(repository.planFor(date)))
        {
            if (id.startsWith("c_"))
            {
                hasCustomTask = true
            }
        }
        assertTrue(hasCustomTask)
        assertEquals("08:00", repository.reminderFor(date, "jog")?.time)
    }

    @Test
    fun toggleCustomModePersistsAndFiltersPlanTasks()
    {
        val date = "2026-02-25"
        val store = InMemoryKeyValueStore()
        val templateStore = RoutineTemplateStore(store)
        val customMode = ModeDefinition("m_ekadashi", "Ekadashi", "tulsi", true)
        val template = RoutineTemplate(
            modes = listOf(customMode),
            tasks = listOf(
                TemplateTask(
                    id = "always",
                    title = "Always",
                    subtitle = "Morning",
                    timeLabel = "Morning",
                    symbolKey = "lotus",
                    daysOfWeek = (1..7).toSet(),
                ),
                TemplateTask(
                    id = "only_ekadashi",
                    title = "Ekadashi Puja",
                    subtitle = "Sacred",
                    timeLabel = "Morning",
                    symbolKey = "diya",
                    daysOfWeek = (1..7).toSet(),
                    modeRule = TaskModeRule.ONLY_WHEN_ON,
                    modeId = "m_ekadashi",
                ),
                TemplateTask(
                    id = "hide_ekadashi",
                    title = "Regular Meal",
                    subtitle = "Food",
                    timeLabel = "Noon",
                    symbolKey = "spark",
                    daysOfWeek = (1..7).toSet(),
                    modeRule = TaskModeRule.HIDE_WHEN_ON,
                    modeId = "m_ekadashi",
                ),
            ),
        )
        templateStore.saveTemplate(template)
        val repository = RoutineRepository(store)

        val enabled = repository.toggleMode(date, "m_ekadashi")
        assertEquals(true, enabled)
        assertEquals(setOf("m_ekadashi"), repository.metaFor(date).enabledModes)
        assertEquals(
            listOf("always", "only_ekadashi"),
            planIds(repository.planFor(date)),
        )

        val disabled = repository.toggleMode(date, "m_ekadashi")
        assertEquals(false, disabled)
        assertTrue(repository.metaFor(date).enabledModes.isEmpty())
        assertEquals(
            listOf("always", "hide_ekadashi"),
            planIds(repository.planFor(date)),
        )
    }

    @Test
    fun completedDayStreakSkipsBuildingPlanForPastDayWithoutDoneItems()
    {
        val today = LocalDate.now()
        val yesterday = today.minusDays(1).toString()
        val store = InMemoryKeyValueStore()
        val repository = RoutineRepository(store)

        val streak = repository.completedDayStreak(today)

        assertEquals(0, streak)
        val plansRaw = store.readString(SchemaKeys.KEY_PLAN)
        val plans = if (plansRaw.isNullOrEmpty()) JSONObject() else JSONObject(plansRaw)
        assertFalse(plans.has(yesterday))
    }

    @Test
    fun syncPlansWithTemplatePrunesOldPlansButPreservesDoneHistory()
    {
        val today = LocalDate.now()
        val weekStart = WidgetWeekRange.start(today)
        val oldDate = weekStart.minusDays(20).toString()
        val currentDate = weekStart.toString()
        val store = InMemoryKeyValueStore()
        store.writeString(
            SchemaKeys.KEY_PLAN,
            JSONObject()
                .put(oldDate, JSONArray().put(JSONObject().put("id", "jog")))
                .put(currentDate, JSONArray().put(JSONObject().put("id", "jog")))
                .toString(),
        )
        store.writeString(
            SchemaKeys.KEY_DONE,
            JSONObject()
                .put(oldDate, JSONArray().put("jog"))
                .toString(),
        )
        val repository = RoutineRepository(store)

        repository.syncPlansWithTemplate()

        val plans = JSONObject(store.readString(SchemaKeys.KEY_PLAN) ?: "{}")
        val done = JSONObject(store.readString(SchemaKeys.KEY_DONE) ?: "{}")
        assertFalse(plans.has(oldDate))
        assertTrue(plans.has(currentDate))
        assertTrue(done.has(oldDate))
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
