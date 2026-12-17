package com.vinay.routine.weekly_routine_widget

import android.content.Context

interface KeyValueStore
{
    fun readString(key: String): String?

    fun writeString(key: String, value: String)

    fun readStringSet(key: String): Set<String>

    fun writeStringSet(key: String, values: Set<String>)
}

class SharedPrefsKeyValueStore(
    context: Context,
    prefsName: String,
) : KeyValueStore
{
    private val prefs = context.applicationContext.getSharedPreferences(
        prefsName,
        Context.MODE_PRIVATE,
    )

    override fun readString(key: String): String?
    {
        return prefs.getString(key, null)
    }

    override fun writeString(key: String, value: String)
    {
        prefs.edit().putString(key, value).apply()
    }

    override fun readStringSet(key: String): Set<String>
    {
        val stored = prefs.getStringSet(key, null)
        if (stored == null)
        {
            return emptySet()
        }
        return HashSet(stored)
    }

    override fun writeStringSet(key: String, values: Set<String>)
    {
        prefs.edit().putStringSet(key, HashSet(values)).apply()
    }
}

class InMemoryKeyValueStore : KeyValueStore
{
    private val strings = HashMap<String, String>()
    private val sets = HashMap<String, Set<String>>()

    override fun readString(key: String): String?
    {
        return strings[key]
    }

    override fun writeString(key: String, value: String)
    {
        strings[key] = value
    }

    override fun readStringSet(key: String): Set<String>
    {
        return sets[key] ?: emptySet()
    }

    override fun writeStringSet(key: String, values: Set<String>)
    {
        sets[key] = HashSet(values)
    }
}
