package com.vinay.routine.weekly_routine_widget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

class RoutineRepository(private val store: KeyValueStore)
{
    private fun readObject(key: String): JSONObject
    {
        val raw = store.readString(key)
        if (raw.isNullOrEmpty())
        {
            return JSONObject()
        }
        return try
        {
            JSONObject(raw)
        }
        catch (_: Exception)
        {
            JSONObject()
        }
    }

    fun expandedSet(): MutableSet<String>
    {
        val out = LinkedHashSet<String>()
        val raw = store.readString(SchemaKeys.KEY_EXPANDED)
        if (raw.isNullOrEmpty())
        {
            return out
        }
        try
        {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length())
            {
                val value = arr.optString(i)
                if (value.isNotEmpty())
                {
                    out.add(value)
                }
            }
        }
        catch (_: Exception)
        {
            return out
        }
        return out
    }

    fun doneSetFor(date: String): MutableSet<String>
    {
        val all = readObject(SchemaKeys.KEY_DONE)
        return extractDoneSet(all, date)
    }

    private fun extractDoneSet(all: JSONObject, date: String): MutableSet<String>
    {
        val out = LinkedHashSet<String>()
        val arr = all.optJSONArray(date) ?: return out
        for (i in 0 until arr.length())
        {
            val value = arr.optString(i)
            if (value.isNotEmpty())
            {
                out.add(value)
            }
        }
        return out
    }

    fun planFor(date: String): JSONArray
    {
        val all = readObject(SchemaKeys.KEY_PLAN)
        val cached = all.optJSONArray(date)
        if (cached != null)
        {
            if (InputSanitizer.isValidDateKey(date) && hasLegacySandhyavandhane(cached))
            {
                val upgraded = RoutineSchedule.buildPlan(
                    LocalDate.parse(date),
                    metaFor(date),
                    readObject(SchemaKeys.KEY_CUSTOM).optJSONArray(date),
                )
                all.put(date, upgraded)
                store.writeString(SchemaKeys.KEY_PLAN, all.toString())
                return upgraded
            }
            return cached
        }
        if (!InputSanitizer.isValidDateKey(date))
        {
            return JSONArray()
        }
        val generated = RoutineSchedule.buildPlan(
            LocalDate.parse(date),
            metaFor(date),
            readObject(SchemaKeys.KEY_CUSTOM).optJSONArray(date),
        )
        all.put(date, generated)
        store.writeString(SchemaKeys.KEY_PLAN, all.toString())
        return generated
    }

    private fun hasLegacySandhyavandhane(plan: JSONArray): Boolean
    {
        for (index in 0 until plan.length())
        {
            if (plan.optJSONObject(index)?.optString("id") == "sandhya")
            {
                return true
            }
        }
        return false
    }

    fun metaFor(date: String): DayMeta
    {
        val value = readObject(SchemaKeys.KEY_META).optJSONObject(date)
        return DayMeta(
            fasting = value?.optBoolean("fasting") == true,
            contest = value?.optBoolean("contest") == true,
            sankashti = value?.optBoolean("sankashti") == true,
        )
    }

    fun toggleMode(date: String, mode: String): Boolean?
    {
        if (!InputSanitizer.isValidDateKey(date) ||
            mode !in setOf("fasting", "sankashti", "contest")
        )
        {
            return null
        }
        val all = readObject(SchemaKeys.KEY_META)
        val day = all.optJSONObject(date) ?: JSONObject()
        val enabled = !day.optBoolean(mode)
        day.put(mode, enabled)
        if (day.optBoolean("fasting") || day.optBoolean("contest") ||
            day.optBoolean("sankashti")
        )
        {
            all.put(date, day)
        }
        else
        {
            all.remove(date)
        }
        store.writeString(SchemaKeys.KEY_META, all.toString())
        rebuildPlan(date)
        return enabled
    }

    private fun rebuildPlan(date: String)
    {
        val all = readObject(SchemaKeys.KEY_PLAN)
        all.put(
            date,
            RoutineSchedule.buildPlan(
                LocalDate.parse(date),
                metaFor(date),
                readObject(SchemaKeys.KEY_CUSTOM).optJSONArray(date),
            ),
        )
        store.writeString(SchemaKeys.KEY_PLAN, all.toString())
    }

    fun toggleGroupDone(date: String, id: String)
    {
        val subIds = groupSubTaskIds(date, id) ?: return
        val all = readObject(SchemaKeys.KEY_DONE)
        val set = extractDoneSet(all, date)
        val complete = subIds.isNotEmpty() && subIds.all(
            {
                subId -> subId.isNotEmpty() && set.contains(subId)
            },
        )
        if (complete)
        {
            set.removeAll(subIds)
        }
        else
        {
            set.remove(id)
            set.addAll(
                subIds.filter(
                    {
                        subId -> subId.isNotEmpty()
                    },
                ),
            )
        }
        if (set.isEmpty())
        {
            all.remove(date)
        }
        else
        {
            all.put(date, JSONArray(set.toList()))
        }
        store.writeString(SchemaKeys.KEY_DONE, all.toString())
    }

    fun allReminders(): JSONObject
    {
        return readObject(SchemaKeys.KEY_REMINDERS)
    }

    fun reminderFor(date: String, id: String): ReminderSpec?
    {
        val raw = allReminders().optJSONObject(date)?.optString(id)
        return ReminderCodec.parse(raw)
    }

    fun setReminder(date: String, id: String, time: String?, enabled: Boolean)
    {
        if (!InputSanitizer.isValidDateKey(date) || id.isEmpty())
        {
            return
        }
        val all = allReminders()
        val day = all.optJSONObject(date) ?: JSONObject()
        if (time.isNullOrEmpty())
        {
            day.remove(id)
        }
        else
        {
            val encoded = ReminderCodec.encode(time, enabled) ?: return
            day.put(id, encoded)
        }
        if (day.length() == 0)
        {
            all.remove(date)
        }
        else
        {
            all.put(date, day)
        }
        store.writeString(SchemaKeys.KEY_REMINDERS, all.toString())
    }

    fun isDone(date: String, id: String): Boolean
    {
        return doneSetFor(date).contains(id)
    }

    private fun groupSubTaskIds(date: String, id: String): List<String>?
    {
        val plan = planFor(date)
        for (i in 0 until plan.length())
        {
            val item = plan.optJSONObject(i) ?: continue
            if (item.optString("id") != id)
            {
                continue
            }
            val subs = item.optJSONArray("subs") ?: return null
            if (subs.length() == 0)
            {
                return null
            }
            val ids = ArrayList<String>(subs.length())
            for (j in 0 until subs.length())
            {
                ids.add(subs.optJSONObject(j)?.optString("id").orEmpty())
            }
            return ids
        }
        return null
    }

    fun isItemComplete(date: String, id: String): Boolean
    {
        val subIds = groupSubTaskIds(date, id) ?: return isDone(date, id)
        val done = doneSetFor(date)
        for (subId in subIds)
        {
            if (subId.isEmpty() || !done.contains(subId))
            {
                return false
            }
        }
        return true
    }

    fun completedDayStreak(endingOn: LocalDate): Int
    {
        var streak = 0
        var day = endingOn
        while (isDayComplete(day.toString()))
        {
            streak += 1
            day = day.minusDays(1)
        }
        return streak
    }

    private fun isDayComplete(date: String): Boolean
    {
        val plan = planFor(date)
        val done = doneSetFor(date)
        var total = 0
        for (index in 0 until plan.length())
        {
            val item = plan.optJSONObject(index) ?: continue
            val subs = item.optJSONArray("subs")
            if (subs == null)
            {
                val id = item.optString("id")
                if (id.isNotEmpty())
                {
                    total += 1
                    if (!done.contains(id))
                    {
                        return false
                    }
                }
            }
            else
            {
                for (subIndex in 0 until subs.length())
                {
                    val id = subs.optJSONObject(subIndex)?.optString("id").orEmpty()
                    if (id.isNotEmpty())
                    {
                        total += 1
                        if (!done.contains(id))
                        {
                            return false
                        }
                    }
                }
            }
        }
        return total > 0
    }

    fun titleFor(date: String, id: String): String?
    {
        val plan = planFor(date)
        for (i in 0 until plan.length())
        {
            val item = plan.optJSONObject(i) ?: continue
            if (item.optString("id") == id)
            {
                val title = item.optString("title")
                return if (title.isEmpty()) null else title
            }
            val subs = item.optJSONArray("subs") ?: continue
            for (j in 0 until subs.length())
            {
                val sub = subs.optJSONObject(j) ?: continue
                if (sub.optString("id") == id)
                {
                    val subTitle = sub.optString("title")
                    return if (subTitle.isEmpty()) null else subTitle
                }
            }
        }
        return null
    }

    fun toggleDone(date: String, id: String)
    {
        if (!InputSanitizer.isValidDateKey(date) || id.isEmpty())
        {
            return
        }
        val all = readObject(SchemaKeys.KEY_DONE)
        val set = extractDoneSet(all, date)
        if (!set.remove(id))
        {
            set.add(id)
        }
        if (set.isEmpty())
        {
            all.remove(date)
        }
        else
        {
            all.put(date, JSONArray(set.toList()))
        }
        store.writeString(SchemaKeys.KEY_DONE, all.toString())
    }

    fun markDone(date: String, id: String)
    {
        if (!InputSanitizer.isValidDateKey(date) || id.isEmpty())
        {
            return
        }
        val all = readObject(SchemaKeys.KEY_DONE)
        val set = extractDoneSet(all, date)
        val subIds = groupSubTaskIds(date, id)
        if (subIds == null)
        {
            set.add(id)
        }
        else
        {
            set.remove(id)
            for (subId in subIds)
            {
                if (subId.isNotEmpty())
                {
                    set.add(subId)
                }
            }
        }
        all.put(date, JSONArray(set.toList()))
        store.writeString(SchemaKeys.KEY_DONE, all.toString())
    }

    fun toggleExpanded(date: String, id: String)
    {
        if (!InputSanitizer.isValidDateKey(date) || id.isEmpty())
        {
            return
        }
        val set = expandedSet()
        val key = "$date|$id"
        if (!set.remove(key))
        {
            set.add(key)
        }
        store.writeString(SchemaKeys.KEY_EXPANDED, JSONArray(set.toList()).toString())
    }

    fun addCustom(date: String, rawTitle: String, isList: Boolean)
    {
        val cleanTitle = InputSanitizer.sanitizeTitle(rawTitle) ?: return
        if (!InputSanitizer.isValidDateKey(date))
        {
            return
        }
        val id = "c_${System.currentTimeMillis()}"

        val customAll = readObject(SchemaKeys.KEY_CUSTOM)
        val dayCustom = customAll.optJSONArray(date) ?: JSONArray()
        val customEntry = JSONObject()
        customEntry.put("id", id)
        customEntry.put("title", cleanTitle)
        customEntry.put("isList", isList)
        customEntry.put("subs", JSONArray())
        dayCustom.put(customEntry)
        customAll.put(date, dayCustom)

        planFor(date)
        val planAll = readObject(SchemaKeys.KEY_PLAN)
        val dayPlan = planAll.optJSONArray(date) ?: JSONArray()
        val planEntry = JSONObject()
        planEntry.put("id", id)
        planEntry.put("time", if (isList) "My List" else "My Task")
        planEntry.put("title", cleanTitle)
        planEntry.put("sacred", false)
        planEntry.put("custom", true)
        if (isList)
        {
            planEntry.put("subs", JSONArray())
        }
        dayPlan.put(planEntry)
        planAll.put(date, dayPlan)

        store.writeString(SchemaKeys.KEY_CUSTOM, customAll.toString())
        store.writeString(SchemaKeys.KEY_PLAN, planAll.toString())
        if (isList)
        {
            val expanded = expandedSet()
            expanded.add("$date|$id")
            store.writeString(SchemaKeys.KEY_EXPANDED, JSONArray(expanded.toList()).toString())
        }
    }

    fun addSub(date: String, parentId: String, rawTitle: String)
    {
        val cleanTitle = InputSanitizer.sanitizeTitle(rawTitle) ?: return
        if (!InputSanitizer.isValidDateKey(date) || parentId.isEmpty())
        {
            return
        }
        val subId = "${parentId}_${System.currentTimeMillis()}"

        val customAll = readObject(SchemaKeys.KEY_CUSTOM)
        val dayCustom = customAll.optJSONArray(date)
        if (dayCustom != null && appendSubToEntries(dayCustom, parentId, subId, cleanTitle))
        {
            customAll.put(date, dayCustom)
            store.writeString(SchemaKeys.KEY_CUSTOM, customAll.toString())
        }

        val planAll = readObject(SchemaKeys.KEY_PLAN)
        val dayPlan = planAll.optJSONArray(date)
        if (dayPlan != null && appendSubToEntries(dayPlan, parentId, subId, cleanTitle))
        {
            planAll.put(date, dayPlan)
            store.writeString(SchemaKeys.KEY_PLAN, planAll.toString())
        }
    }

    private fun appendSubToEntries(
        entries: JSONArray,
        parentId: String,
        subId: String,
        cleanTitle: String,
    ): Boolean
    {
        for (i in 0 until entries.length())
        {
            val entry = entries.optJSONObject(i) ?: continue
            if (entry.optString("id") == parentId)
            {
                var subs = entry.optJSONArray("subs")
                if (subs == null)
                {
                    subs = JSONArray()
                    entry.put("subs", subs)
                }
                val subObj = JSONObject()
                subObj.put("id", subId)
                subObj.put("title", cleanTitle)
                subs.put(subObj)
                return true
            }
        }
        return false
    }

    companion object
    {
        fun create(context: Context): RoutineRepository
        {
            return RoutineRepository(
                SharedPrefsKeyValueStore(context, SchemaKeys.PREFS_NAME),
            )
        }
    }
}
