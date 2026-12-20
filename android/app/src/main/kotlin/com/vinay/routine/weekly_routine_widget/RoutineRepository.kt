package com.vinay.routine.weekly_routine_widget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

class RoutineRepository(private val store: KeyValueStore)
{
    private val objectCache = HashMap<String, Pair<String, JSONObject>>()

    private fun readObject(key: String): JSONObject
    {
        val raw = store.readString(key)
        if (raw.isNullOrEmpty())
        {
            objectCache.remove(key)
            return JSONObject()
        }
        val cached = objectCache[key]
        if (cached != null && cached.first == raw)
        {
            return cached.second
        }
        val parsed = try
        {
            JSONObject(raw)
        }
        catch (_: Exception)
        {
            JSONObject()
        }
        objectCache[key] = raw to parsed
        return parsed
    }

    private fun writeObject(key: String, value: JSONObject)
    {
        val serialized = value.toString()
        store.writeString(key, serialized)
        objectCache[key] = serialized to value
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
        val templateStore = RoutineTemplateStore(store)
        val template = templateStore.loadTemplate()
        val templateVersion = templateStore.templateVersion(template)
        val versions = readObject(KEY_PLAN_TEMPLATE_SIGNATURES)
        val cachedVersion = versions.optString(date)
        if (cached != null && !hasLegacySandhyavandhane(cached) &&
            cachedVersion == templateVersion
        )
        {
            return cached
        }
        if (cached != null && cachedVersion.isEmpty() &&
            !hasLegacySandhyavandhane(cached) && !hasTemplateManagedItems(cached)
        )
        {
            versions.put(date, templateVersion)
            writeObject(KEY_PLAN_TEMPLATE_SIGNATURES, versions)
            return cached
        }
        if (!InputSanitizer.isValidDateKey(date))
        {
            return cached ?: JSONArray()
        }

        val generated = RoutineSchedule.buildPlan(
            LocalDate.parse(date),
            metaFor(date),
            readObject(SchemaKeys.KEY_CUSTOM).optJSONArray(date),
            template,
        )
        all.put(date, generated)
        writeObject(SchemaKeys.KEY_PLAN, all)
        versions.put(date, templateVersion)
        writeObject(KEY_PLAN_TEMPLATE_SIGNATURES, versions)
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

    private fun hasTemplateManagedItems(plan: JSONArray): Boolean
    {
        val ids = setOf(
            "sandhya",
            "sandhya_am",
            "sandhya_pm",
            "slokas_am",
            "slokas_pm",
            "jog",
            "daytime",
            "special_sloka",
            "temple",
            "workout",
            "udemy",
            "contest",
            "coding",
            "journal",
        )
        for (index in 0 until plan.length())
        {
            if (plan.optJSONObject(index)?.optString("id")?.let(ids::contains) == true)
            {
                return true
            }
        }
        return false
    }

    fun metaFor(date: String): DayMeta
    {
        val value = readObject(SchemaKeys.KEY_META).optJSONObject(date)
            ?: return DayMeta()
        val enabledModes = LinkedHashSet<String>()
        val keys = value.keys()
        while (keys.hasNext())
        {
            val key = keys.next()
            if (value.optBoolean(key))
            {
                enabledModes.add(key)
            }
        }
        return DayMeta(enabledModes = enabledModes)
    }

    fun toggleMode(date: String, mode: String): Boolean?
    {
        val validMode = RoutineTemplateStore(store).loadTemplate().modes.any(
            {
                it.id == mode
            },
        )
        if (!InputSanitizer.isValidDateKey(date) || !validMode)
        {
            return null
        }
        val all = readObject(SchemaKeys.KEY_META)
        val day = all.optJSONObject(date) ?: JSONObject()
        val enabled = !day.optBoolean(mode)
        if (enabled)
        {
            day.put(mode, true)
        }
        else
        {
            day.remove(mode)
        }
        val keysToRemove = ArrayList<String>()
        val keys = day.keys()
        while (keys.hasNext())
        {
            val key = keys.next()
            if (!day.optBoolean(key))
            {
                keysToRemove.add(key)
            }
        }
        for (key in keysToRemove)
        {
            day.remove(key)
        }
        if (day.length() > 0)
        {
            all.put(date, day)
        }
        else
        {
            all.remove(date)
        }
        writeObject(SchemaKeys.KEY_META, all)
        rebuildPlan(date)
        return enabled
    }

    private fun rebuildPlan(date: String)
    {
        val templateStore = RoutineTemplateStore(store)
        val template = templateStore.loadTemplate()
        val all = readObject(SchemaKeys.KEY_PLAN)
        all.put(
            date,
            RoutineSchedule.buildPlan(
                LocalDate.parse(date),
                metaFor(date),
                readObject(SchemaKeys.KEY_CUSTOM).optJSONArray(date),
                template,
            ),
        )
        writeObject(SchemaKeys.KEY_PLAN, all)
        val versions = readObject(KEY_PLAN_TEMPLATE_SIGNATURES)
        versions.put(date, templateStore.templateVersion(template))
        writeObject(KEY_PLAN_TEMPLATE_SIGNATURES, versions)
    }

    fun syncPlansWithTemplate()
    {
        val today = LocalDate.now()
        val weekStart = WidgetWeekRange.start(today)
        val pruneCutoff = weekStart.minusDays(14)
        val dates = LinkedHashSet<String>()
        for (offset in 0L..6L)
        {
            dates.add(weekStart.plusDays(offset).toString())
        }

        val plans = readObject(SchemaKeys.KEY_PLAN)
        val stalePlanDates = ArrayList<String>()
        val planDates = plans.keys()
        while (planDates.hasNext())
        {
            val date = planDates.next()
            if (InputSanitizer.isValidDateKey(date))
            {
                val parsed = LocalDate.parse(date)
                if (parsed.isBefore(pruneCutoff))
                {
                    stalePlanDates.add(date)
                }
                else if (!parsed.isBefore(weekStart))
                {
                    dates.add(date)
                }
            }
        }
        for (staleDate in stalePlanDates)
        {
            plans.remove(staleDate)
        }

        val templateStore = RoutineTemplateStore(store)
        val template = templateStore.loadTemplate()
        val templateVersion = templateStore.templateVersion(template)
        val versions = readObject(KEY_PLAN_TEMPLATE_SIGNATURES)
        for (staleDate in stalePlanDates)
        {
            versions.remove(staleDate)
        }
        val customEntries = readObject(SchemaKeys.KEY_CUSTOM)
        for (date in dates)
        {
            plans.put(
                date,
                RoutineSchedule.buildPlan(
                    LocalDate.parse(date),
                    metaFor(date),
                    customEntries.optJSONArray(date),
                    template,
                ),
            )
            versions.put(date, templateVersion)
        }
        writeObject(SchemaKeys.KEY_PLAN, plans)
        writeObject(KEY_PLAN_TEMPLATE_SIGNATURES, versions)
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
        writeObject(SchemaKeys.KEY_DONE, all)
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
        writeObject(SchemaKeys.KEY_REMINDERS, all)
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
        val done = doneSetFor(date)
        if (done.isEmpty())
        {
            return false
        }
        val plan = planFor(date)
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

    fun isCustomTask(date: String, id: String): Boolean
    {
        if (!id.startsWith("c_"))
        {
            return false
        }
        val plan = planFor(date)
        for (index in 0 until plan.length())
        {
            val item = plan.optJSONObject(index) ?: continue
            if (item.optString("id") == id)
            {
                return item.optBoolean("custom")
            }
        }
        return false
    }

    fun customTasksFor(date: String): List<Pair<String, String>>
    {
        if (!InputSanitizer.isValidDateKey(date))
        {
            return emptyList()
        }
        val entries = readObject(SchemaKeys.KEY_CUSTOM).optJSONArray(date) ?: return emptyList()
        val tasks = ArrayList<Pair<String, String>>()
        for (index in 0 until entries.length())
        {
            val entry = entries.optJSONObject(index) ?: continue
            val id = entry.optString("id")
            val title = entry.optString("title")
            if (id.startsWith("c_") && title.isNotBlank())
            {
                tasks.add(id to title)
            }
        }
        return tasks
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
        writeObject(SchemaKeys.KEY_DONE, all)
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
        writeObject(SchemaKeys.KEY_DONE, all)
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

        writeObject(SchemaKeys.KEY_CUSTOM, customAll)
        writeObject(SchemaKeys.KEY_PLAN, planAll)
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
            writeObject(SchemaKeys.KEY_CUSTOM, customAll)
        }

        val planAll = readObject(SchemaKeys.KEY_PLAN)
        val dayPlan = planAll.optJSONArray(date)
        if (dayPlan != null && appendSubToEntries(dayPlan, parentId, subId, cleanTitle))
        {
            planAll.put(date, dayPlan)
            writeObject(SchemaKeys.KEY_PLAN, planAll)
        }
    }

    fun removeCustom(date: String, id: String)
    {
        if (!InputSanitizer.isValidDateKey(date) || !id.startsWith("c_"))
        {
            return
        }

        val removedIds = LinkedHashSet<String>()
        removedIds.add(id)
        val customAll = readObject(SchemaKeys.KEY_CUSTOM)
        val customEntries = customAll.optJSONArray(date) ?: JSONArray()
        val updatedCustom = JSONArray()
        for (index in 0 until customEntries.length())
        {
            val entry = customEntries.optJSONObject(index) ?: continue
            if (entry.optString("id") == id)
            {
                addSubIds(removedIds, entry.optJSONArray("subs"))
            }
            else
            {
                updatedCustom.put(entry)
            }
        }
        if (updatedCustom.length() == 0)
        {
            customAll.remove(date)
        }
        else
        {
            customAll.put(date, updatedCustom)
        }
        writeObject(SchemaKeys.KEY_CUSTOM, customAll)

        val planAll = readObject(SchemaKeys.KEY_PLAN)
        val planEntries = planAll.optJSONArray(date) ?: JSONArray()
        val updatedPlan = JSONArray()
        for (index in 0 until planEntries.length())
        {
            val entry = planEntries.optJSONObject(index) ?: continue
            if (entry.optString("id") == id)
            {
                addSubIds(removedIds, entry.optJSONArray("subs"))
            }
            else
            {
                updatedPlan.put(entry)
            }
        }
        if (updatedPlan.length() == 0)
        {
            planAll.remove(date)
        }
        else
        {
            planAll.put(date, updatedPlan)
        }
        writeObject(SchemaKeys.KEY_PLAN, planAll)

        val doneAll = readObject(SchemaKeys.KEY_DONE)
        val doneSet = extractDoneSet(doneAll, date)
        doneSet.removeAll(removedIds)
        if (doneSet.isEmpty())
        {
            doneAll.remove(date)
        }
        else
        {
            doneAll.put(date, JSONArray(doneSet.toList()))
        }
        writeObject(SchemaKeys.KEY_DONE, doneAll)

        val expanded = expandedSet()
        expanded.removeAll(
            expanded.filter(
                {
                    key -> key == "$date|$id" || key.startsWith("$date|${id}_")
                },
            ).toSet(),
        )
        store.writeString(SchemaKeys.KEY_EXPANDED, JSONArray(expanded.toList()).toString())

        val remindersAll = allReminders()
        val dayReminders = remindersAll.optJSONObject(date)
        if (dayReminders != null)
        {
            for (removedId in removedIds)
            {
                dayReminders.remove(removedId)
            }
            if (dayReminders.length() == 0)
            {
                remindersAll.remove(date)
            }
            writeObject(SchemaKeys.KEY_REMINDERS, remindersAll)
        }
    }

    private fun addSubIds(ids: MutableSet<String>, subs: JSONArray?)
    {
        if (subs == null)
        {
            return
        }
        for (index in 0 until subs.length())
        {
            val subId = subs.optJSONObject(index)?.optString("id").orEmpty()
            if (subId.isNotEmpty())
            {
                ids.add(subId)
            }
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
        private const val KEY_PLAN_TEMPLATE_SIGNATURES = "plan_template_signatures_v1"

        fun create(context: Context): RoutineRepository
        {
            return SadhanaStoreFactory.routineRepository(context)
        }
    }
}
