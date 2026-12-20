package com.vinay.routine.weekly_routine_widget

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SadhanaBackupManagerTest
{
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun exportAndImportRoundTripRestoresAllState()
    {
        val date = "2026-02-25"
        val sourceStore = InMemoryKeyValueStore()
        val sourceDir = tempFolder.newFolder("source")
        val sourceMotivation = MotivationNoteStore(sourceStore, sourceDir)
        val templateStore = RoutineTemplateStore(sourceStore)
        val customTemplate = RoutineTemplate(
            modes = listOf(ModeDefinition("m_vrat", "Vrat", "tulsi", true)),
            tasks = listOf(
                TemplateTask(
                    id = "sandhya_am",
                    title = "Morning Sandhya",
                    subtitle = "Sacred",
                    timeLabel = "Morning",
                    symbolKey = "lotus",
                    daysOfWeek = (1..7).toSet(),
                ),
            ),
        )
        templateStore.saveTemplate(customTemplate)
        val sourceRepo = RoutineRepository(sourceStore)
        sourceRepo.toggleDone(date, "sandhya_am")
        sourceRepo.addCustom(date, "Buy flowers", false)
        sourceStore.writeString(
            SchemaKeys.KEY_THEME,
            WidgetTheme.initial().copy(themeId = "warm_paper").toJson(),
        )
        sourceStore.writeString(SchemaKeys.KEY_WIDGET_SHOW_ALL, "true")
        val notesText = "Steady effort brings peace."
        sourceMotivation.saveNotesFile(notesText)

        val exported = SadhanaBackupManager(sourceStore, sourceMotivation).exportJson()

        val targetStore = InMemoryKeyValueStore()
        val targetDir = tempFolder.newFolder("target")
        val targetMotivation = MotivationNoteStore(targetStore, targetDir)
        val imported = SadhanaBackupManager(targetStore, targetMotivation).importJson(exported)

        assertTrue(imported)
        assertEquals(customTemplate, RoutineTemplateStore(targetStore).loadTemplate())
        assertEquals(setOf("sandhya_am"), RoutineRepository(targetStore).doneSetFor(date))
        assertEquals(
            1,
            RoutineRepository(targetStore).customTasksFor(date).size,
        )
        assertEquals(
            "Buy flowers",
            RoutineRepository(targetStore).customTasksFor(date).first().second,
        )
        assertEquals("true", targetStore.readString(SchemaKeys.KEY_WIDGET_SHOW_ALL))
        assertEquals(
            WidgetTheme.read(sourceStore.readString(SchemaKeys.KEY_THEME)).themeId,
            WidgetTheme.read(targetStore.readString(SchemaKeys.KEY_THEME)).themeId,
        )
        assertEquals(notesText, targetMotivation.readSettings().notesRaw)
    }

    @Test
    fun importRejectsMalformedJsonAndUnsupportedVersionWithoutMutatingState()
    {
        val store = InMemoryKeyValueStore()
        val dir = tempFolder.newFolder("state")
        val motivation = MotivationNoteStore(store, dir)
        val existingDone = JSONObject().put("2026-02-25", JSONArray().put("jog")).toString()
        store.writeString(SchemaKeys.KEY_DONE, existingDone)
        motivation.saveNotesFile("Original note")
        val manager = SadhanaBackupManager(store, motivation)

        assertFalse(manager.importJson("not valid json {"))
        assertFalse(
            manager.importJson(
                JSONObject()
                    .put("backupVersion", 99)
                    .put("prefs", JSONObject())
                    .toString(),
            ),
        )
        assertFalse(
            manager.importJson(
                JSONObject()
                    .put("backupVersion", 1)
                    .toString(),
            ),
        )
        assertFalse(
            manager.importJson(
                JSONObject()
                    .put("backupVersion", 1)
                    .put("prefs", JSONObject().put(SchemaKeys.KEY_DONE, 123))
                    .toString(),
            ),
        )
        assertEquals(existingDone, store.readString(SchemaKeys.KEY_DONE))
        assertEquals("Original note", motivation.readSettings().notesRaw)
    }
}
