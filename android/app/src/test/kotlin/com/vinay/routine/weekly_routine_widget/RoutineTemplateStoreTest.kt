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
        val template = RoutineTemplateStore(InMemoryKeyValueStore()).loadTemplate()
        val modes = template.modes.map(ModeDefinition::id)
        val enabledTasks = template.tasksFor(3, emptySet()).map(TemplateTask::id)
        val specialSloka = template.tasks.first(
            {
                task -> task.id == "special_sloka"
            },
        )
        val weekendDaytime = template.tasks.first(
            {
                task -> task.id == "daytime" && task.title == "Game from Scratch"
            },
        )

        assertEquals(listOf("fasting", "sankashti", "contest"), modes)
        assertEquals("diya", specialSloka.symbolKey)
        assertEquals("game", weekendDaytime.symbolKey)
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

        assertEquals(template, templateStore.loadTemplate())
    }

    @Test
    fun loadMigratesLegacyBuiltInSymbolsWithoutChangingOtherTaskFields()
    {
        val keyValueStore = InMemoryKeyValueStore()
        val templateStore = RoutineTemplateStore(keyValueStore)
        val defaultTemplate = RoutineTemplateStore.defaultTemplate()
        val legacyTasks = ArrayList<TemplateTask>(defaultTemplate.tasks.size)
        for (task in defaultTemplate.tasks)
        {
            val legacySymbol = when
            {
                task.id == "special_sloka" -> "mala"
                task.id == "daytime" && task.title == "Game from Scratch" -> "rocket"
                else -> task.symbolKey
            }
            val savedTitle = if (task.id == "special_sloka" && task.daysOfWeek == setOf(3))
            {
                "My Wednesday Sloka"
            }
            else
            {
                task.title
            }
            val savedDetail = if (task.id == "daytime" && task.title == "Game from Scratch")
            {
                "Personalized weekend session"
            }
            else
            {
                task.detail
            }
            legacyTasks.add(
                TemplateTask(
                    id = task.id,
                    title = savedTitle,
                    subtitle = task.subtitle,
                    timeLabel = task.timeLabel,
                    symbolKey = legacySymbol,
                    daysOfWeek = task.daysOfWeek,
                    sacred = task.sacred,
                    modeRule = task.modeRule,
                    modeId = task.modeId,
                    subs = task.subs,
                    detail = savedDetail,
                ),
            )
        }
        templateStore.saveTemplate(defaultTemplate.copy(tasks = legacyTasks))

        val migrated = templateStore.loadTemplate()
        val specialSlokas = migrated.tasks.filter(
            {
                task -> task.id == "special_sloka"
            },
        )
        val gameTask = migrated.tasks.first(
            {
                task -> task.id == "daytime" && task.title == "Game from Scratch"
            },
        )
        val editedSloka = specialSlokas.first(
            {
                task -> task.daysOfWeek == setOf(3)
            },
        )

        var allSlokasUseDiya = true
        for (task in specialSlokas)
        {
            if (task.symbolKey != "diya")
            {
                allSlokasUseDiya = false
            }
        }
        assertTrue(allSlokasUseDiya)
        assertEquals("game", gameTask.symbolKey)
        assertEquals(
            migrated,
            RoutineTemplateStore(keyValueStore).loadTemplate(),
        )
        assertEquals(
            "Personalized weekend session",
            gameTask.detail,
        )
        assertEquals("My Wednesday Sloka", editedSloka.title)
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
