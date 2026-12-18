package com.vinay.routine.weekly_routine_widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutineTemplateStoreTest
{
    @Test
    fun readSeedsTheDefaultSadhanaTemplate()
    {
        val template = RoutineTemplateStore(InMemoryKeyValueStore()).readTemplate()
        val modes = template.modes.map(ModeDefinition::id)
        val enabledTasks = template.tasksFor(3, emptySet()).map(TemplateTask::id)

        assertEquals(listOf("fasting", "sankashti", "contest"), modes)
        assertTrue(enabledTasks.contains("sandhya_am"))
        assertTrue(enabledTasks.contains("slokas_am"))
        assertTrue(enabledTasks.contains("jog"))
        assertTrue(enabledTasks.contains("special_sloka"))
        assertTrue(enabledTasks.contains("workout"))
        assertTrue(enabledTasks.contains("coding"))
        assertTrue(enabledTasks.contains("journal"))
        assertFalse(enabledTasks.contains("contest"))
    }

    @Test
    fun savedTemplateRoundTripsWithNormalizedSubtitles()
    {
        val store = InMemoryKeyValueStore()
        val templateStore = RoutineTemplateStore(store)
        val task = TemplateTask(
            id = "read",
            title = "Read",
            subtitle = "  morning practice ",
            timeLabel = "Morning",
            symbolKey = "book",
            daysOfWeek = setOf(1, 3),
            subs = listOf(TemplateSubTask("chapter", "Chapter")),
        )
        val template = RoutineTemplate(
            modes = listOf(ModeDefinition("focus", "Focus", "target")),
            tasks = listOf(task),
        )

        assertEquals("MORNING PRACTICE", task.subtitle)
        templateStore.saveTemplate(template)

        assertEquals(template, templateStore.readTemplate())
    }

    @Test
    fun taskModeRulesFilterByEnabledModes()
    {
        val template = RoutineTemplate(
            modes = listOf(ModeDefinition("fasting", "Fast", "water_drop")),
            tasks = listOf(
                templateTask("always", TaskModeRule.ALWAYS),
                templateTask("only", TaskModeRule.ONLY_WHEN_ON),
                templateTask("hide", TaskModeRule.HIDE_WHEN_ON),
            ),
        )

        assertEquals(
            listOf("always", "hide"),
            template.tasksFor(1, emptySet()).map(TemplateTask::id),
        )
        assertEquals(
            listOf("always", "only"),
            template.tasksFor(1, setOf("fasting")).map(TemplateTask::id),
        )
    }

    private fun templateTask(id: String, rule: TaskModeRule): TemplateTask
    {
        return TemplateTask(
            id = id,
            title = id,
            subtitle = "lowercase",
            timeLabel = "Morning",
            symbolKey = "lotus",
            daysOfWeek = setOf(1),
            modeRule = rule,
            modeId = if (rule == TaskModeRule.ALWAYS) null else "fasting",
        )
    }
}
