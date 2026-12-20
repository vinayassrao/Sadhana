package com.vinay.routine.weekly_routine_widget

import org.json.JSONException
import org.json.JSONObject
import java.time.Instant

class SadhanaBackupManager(
    private val store: KeyValueStore,
    private val motivationStore: MotivationNoteStore,
)
{
    fun exportJson(): String
    {
        val root = JSONObject()
        root.put(KEY_BACKUP_VERSION, SUPPORTED_BACKUP_VERSION)
        root.put(KEY_EXPORTED_AT, Instant.now().toString())
        val prefs = JSONObject()
        for (key in BACKUP_PREF_KEYS)
        {
            val value = store.readString(key)
            if (value != null)
            {
                prefs.put(key, value)
            }
        }
        root.put(KEY_PREFS, prefs)
        val notesRaw = motivationStore.readSettings().notesRaw
        root.put(KEY_MOTIVATION_NOTES, notesRaw)
        return root.toString(2)
    }

    fun importJson(raw: String): Boolean
    {
        val root = try
        {
            JSONObject(raw)
        }
        catch (_: JSONException)
        {
            return false
        }
        if (root.optInt(KEY_BACKUP_VERSION, -1) != SUPPORTED_BACKUP_VERSION)
        {
            return false
        }
        val prefs = root.optJSONObject(KEY_PREFS) ?: return false
        val pendingPrefs = ArrayList<Pair<String, String>>()
        for (key in BACKUP_PREF_KEYS)
        {
            if (prefs.has(key) && !prefs.isNull(key))
            {
                val value = prefs.opt(key) as? String ?: return false
                pendingPrefs.add(key to value)
            }
        }
        val notesValue = if (root.has(KEY_MOTIVATION_NOTES) && !root.isNull(KEY_MOTIVATION_NOTES))
        {
            root.opt(KEY_MOTIVATION_NOTES) as? String ?: return false
        }
        else
        {
            null
        }

        for ((key, value) in pendingPrefs)
        {
            store.writeString(key, value)
        }
        if (notesValue != null)
        {
            motivationStore.saveNotesFile(notesValue)
        }
        RoutineRepository(store).syncPlansWithTemplate()
        return true
    }

    companion object
    {
        const val SUPPORTED_BACKUP_VERSION = 1
        private const val KEY_BACKUP_VERSION = "backupVersion"
        private const val KEY_EXPORTED_AT = "exportedAt"
        private const val KEY_PREFS = "prefs"
        private const val KEY_MOTIVATION_NOTES = "motivationNotes"

        val BACKUP_PREF_KEYS = listOf(
            SchemaKeys.KEY_DONE,
            SchemaKeys.KEY_META,
            SchemaKeys.KEY_CUSTOM,
            SchemaKeys.KEY_EXPANDED,
            SchemaKeys.KEY_REMINDERS,
            SchemaKeys.KEY_PLAN,
            SchemaKeys.KEY_THEME,
            SchemaKeys.KEY_WIDGET_SHOW_ALL,
            RoutineTemplateStore.KEY_ROUTINE_TEMPLATE,
        )
    }
}
