package com.vinay.routine.weekly_routine_widget

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class RoutineTemplateStore(private val store: KeyValueStore)
{
    fun loadTemplate(): RoutineTemplate
    {
        val raw = store.readString(KEY_ROUTINE_TEMPLATE)
        if (raw.isNullOrBlank())
        {
            return resetToDefault()
        }
        val cached = cachedEntry
        if (cached != null && cached.rawJson == raw)
        {
            return cached.template
        }
        val template = try
        {
            fromJson(JSONObject(raw))
        }
        catch (_: JSONException)
        {
            return resetToDefault()
        }
        val migratedTemplate = migrateIfNeeded(template)
        if (migratedTemplate == null)
        {
            cacheEntry(raw, template)
            return template
        }
        saveTemplate(migratedTemplate)
        return migratedTemplate
    }

    fun saveTemplate(template: RoutineTemplate)
    {
        val serialized = toJson(template).toString()
        store.writeString(KEY_ROUTINE_TEMPLATE, serialized)
        if (migrateIfNeeded(template) == null)
        {
            cacheEntry(serialized, template)
        }
        else
        {
            cachedEntry = null
        }
    }

    private fun migrateIfNeeded(template: RoutineTemplate): RoutineTemplate?
    {
        val migratedModes = ArrayList<ModeDefinition>(template.modes.size)
        var changed = false
        for (mode in template.modes)
        {
            val migratedSymbol = when
            {
                mode.id == "fasting" && mode.symbolKey == "water_drop" -> "tulsi"
                mode.id == "sankashti" && mode.symbolKey == "crescent" -> "temple"
                else -> mode.symbolKey
            }
            if (migratedSymbol != mode.symbolKey)
            {
                changed = true
                migratedModes.add(mode.copy(symbolKey = migratedSymbol))
            }
            else
            {
                migratedModes.add(mode)
            }
        }
        val migratedTasks = ArrayList<TemplateTask>(template.tasks.size)
        for (task in template.tasks)
        {
            val migratedSymbol = when
            {
                task.id == "special_sloka" && task.symbolKey == "mala" -> "diya"
                task.id == "daytime" && task.title == "Game from Scratch" &&
                    task.symbolKey == "rocket" -> "game"
                else -> task.symbolKey
            }
            if (migratedSymbol != task.symbolKey)
            {
                changed = true
                migratedTasks.add(
                    TemplateTask(
                        id = task.id,
                        title = task.title,
                        subtitle = task.subtitle,
                        timeLabel = task.timeLabel,
                        symbolKey = migratedSymbol,
                        daysOfWeek = task.daysOfWeek,
                        sacred = task.sacred,
                        modeRule = task.modeRule,
                        modeId = task.modeId,
                        subs = task.subs,
                        detail = task.detail,
                    ),
                )
            }
            else
            {
                migratedTasks.add(task)
            }
        }
        if (!changed)
        {
            return null
        }
        return template.copy(
            modes = migratedModes,
            tasks = migratedTasks,
        )
    }

    fun templateVersion(template: RoutineTemplate): String
    {
        val cached = cachedEntry
        if (cached != null && cached.template == template)
        {
            return cached.version
        }
        return template.hashCode().toString()
    }

    fun resetToDefault(): RoutineTemplate
    {
        val template = defaultTemplate()
        saveTemplate(template)
        return template
    }

    private fun toJson(template: RoutineTemplate): JSONObject
    {
        val root = JSONObject()
        val modes = JSONArray()
        for (mode in template.modes)
        {
            modes.put(
                JSONObject()
                    .put("id", mode.id)
                    .put("label", mode.label)
                    .put("symbolKey", mode.symbolKey)
                    .put("pinnedToWidget", mode.pinnedToWidget),
            )
        }
        root.put("modes", modes)

        val tasks = JSONArray()
        for (task in template.tasks)
        {
            val days = JSONArray()
            task.daysOfWeek.sorted().forEach(days::put)
            val subs = JSONArray()
            for (sub in task.subs)
            {
                subs.put(
                    JSONObject()
                        .put("id", sub.id)
                        .put("title", sub.title),
                )
            }
            tasks.put(
                JSONObject()
                    .put("id", task.id)
                    .put("title", task.title)
                    .put("subtitle", task.subtitle)
                    .put("timeLabel", task.timeLabel)
                    .put("symbolKey", task.symbolKey)
                    .put("daysOfWeek", days)
                    .put("sacred", task.sacred)
                    .put("modeRule", task.modeRule.name)
                    .put("modeId", task.modeId)
                    .put("subs", subs)
                    .put("detail", task.detail),
            )
        }
        root.put("tasks", tasks)
        return root
    }

    private fun fromJson(root: JSONObject): RoutineTemplate
    {
        val modes = ArrayList<ModeDefinition>()
        val modeArray = root.optJSONArray("modes") ?: JSONArray()
        for (index in 0 until modeArray.length())
        {
            val mode = modeArray.optJSONObject(index) ?: continue
            val id = mode.optString("id")
            val label = mode.optString("label")
            val symbolKey = mode.optString("symbolKey")
            if (id.isNotEmpty() && label.isNotEmpty() && symbolKey.isNotEmpty())
            {
                modes.add(
                    ModeDefinition(
                        id = id,
                        label = label,
                        symbolKey = symbolKey,
                        pinnedToWidget = mode.optBoolean("pinnedToWidget", true),
                    ),
                )
            }
        }

        val tasks = ArrayList<TemplateTask>()
        val taskArray = root.optJSONArray("tasks") ?: JSONArray()
        for (index in 0 until taskArray.length())
        {
            val task = taskArray.optJSONObject(index) ?: continue
            val id = task.optString("id")
            val title = task.optString("title")
            val timeLabel = task.optString("timeLabel")
            val symbolKey = task.optString("symbolKey")
            if (id.isEmpty() || title.isEmpty() || symbolKey.isEmpty())
            {
                continue
            }

            val days = LinkedHashSet<Int>()
            val dayArray = task.optJSONArray("daysOfWeek") ?: JSONArray()
            for (dayIndex in 0 until dayArray.length())
            {
                val day = dayArray.optInt(dayIndex, 0)
                if (day in 1..7)
                {
                    days.add(day)
                }
            }

            val subs = ArrayList<TemplateSubTask>()
            val subArray = task.optJSONArray("subs") ?: JSONArray()
            for (subIndex in 0 until subArray.length())
            {
                val sub = subArray.optJSONObject(subIndex) ?: continue
                val subId = sub.optString("id")
                val subTitle = sub.optString("title")
                if (subId.isNotEmpty() && subTitle.isNotEmpty())
                {
                    subs.add(TemplateSubTask(subId, subTitle))
                }
            }

            val rule = TaskModeRule.values().firstOrNull(
                {
                    candidate -> candidate.name == task.optString("modeRule")
                },
            ) ?: TaskModeRule.ALWAYS
            tasks.add(
                TemplateTask(
                    id = id,
                    title = title,
                    subtitle = task.optString("subtitle"),
                    timeLabel = timeLabel,
                    symbolKey = symbolKey,
                    daysOfWeek = days,
                    sacred = task.optBoolean("sacred"),
                    modeRule = rule,
                    modeId = task.optString("modeId").takeIf(String::isNotEmpty),
                    subs = subs,
                    detail = task.optString("detail"),
                ),
            )
        }
        return RoutineTemplate(modes, tasks)
    }

    companion object
    {
        const val KEY_ROUTINE_TEMPLATE = "routine_template_v1"

        private data class CachedTemplate(
            val rawJson: String,
            val template: RoutineTemplate,
            val version: String,
        )

        @Volatile
        private var cachedEntry: CachedTemplate? = null

        private fun cacheEntry(rawJson: String, template: RoutineTemplate)
        {
            cachedEntry = CachedTemplate(
                rawJson = rawJson,
                template = template,
                version = template.hashCode().toString(),
            )
        }

        fun defaultTemplate(): RoutineTemplate
        {
            val allDays = (1..7).toSet()
            val modes = listOf(
                ModeDefinition("fasting", "Fast", "tulsi"),
                ModeDefinition("sankashti", "Sankashti", "temple"),
                ModeDefinition("contest", "Contest", "trophy"),
            )
            val tasks = ArrayList<TemplateTask>()
            tasks.add(
                TemplateTask(
                    id = "sandhya_am",
                    title = "Morning Sandhyavandhane",
                    subtitle = "Morning · Sacred",
                    timeLabel = "Morning",
                    symbolKey = "lotus",
                    daysOfWeek = allDays,
                    sacred = true,
                    detail = "Morning spiritual practice",
                ),
            )
            tasks.add(
                TemplateTask(
                    id = "slokas_am",
                    title = "Morning Slokas",
                    subtitle = "Morning · Sacred",
                    timeLabel = "Morning",
                    symbolKey = "diya",
                    daysOfWeek = allDays,
                    sacred = true,
                    subs = listOf(
                        TemplateSubTask("aditya", "Aditya Hridayam (3×)"),
                        TemplateSubTask("subrahmanya", "Subrahmanya Mala Mantra Stotra"),
                        TemplateSubTask("ganapathi_am", "Ganapathi Atharvashirsha"),
                    ),
                ),
            )
            tasks.add(
                TemplateTask(
                    id = "jog",
                    title = "10km Jog",
                    subtitle = "Morning",
                    timeLabel = "Morning",
                    symbolKey = "runner",
                    daysOfWeek = allDays,
                    modeRule = TaskModeRule.HIDE_WHEN_ON,
                    modeId = "fasting",
                    detail = "Fixed morning run",
                ),
            )
            tasks.add(
                TemplateTask(
                    id = "daytime",
                    title = "Job",
                    subtitle = "Daytime",
                    timeLabel = "Daytime",
                    symbolKey = "laptop",
                    daysOfWeek = (1..5).toSet(),
                    detail = "Full-time workday",
                ),
            )
            tasks.add(
                TemplateTask(
                    id = "daytime",
                    title = "Game from Scratch",
                    subtitle = "Daytime",
                    timeLabel = "Daytime",
                    symbolKey = "game",
                    daysOfWeek = setOf(6, 7),
                    detail = "Weekend build session",
                ),
            )
            val specialSlokas = listOf(
                "Daily Special Sloka" to "Monday Special Sloka",
                "Daily Special Sloka" to "Tuesday Special Sloka",
                "Vishnu Sahasranamam Stotra" to "Wednesday Special Sloka",
                "Datta Mala Stotra" to "Thursday Special Sloka",
                "Lalitha Sahasranama Stotra" to "Friday Special Sloka",
                "Karthavirya Arjuna Stotra" to "Saturday Special Sloka",
                "Daily Special Sloka" to "Sunday Special Sloka",
            )
            specialSlokas.forEachIndexed(
                {
                    index, sloka ->
                    tasks.add(
                        TemplateTask(
                            id = "special_sloka",
                            title = sloka.first,
                            subtitle = "Special Sloka · Sacred",
                            timeLabel = "Special Sloka",
                            symbolKey = "diya",
                            daysOfWeek = setOf(index + 1),
                            sacred = true,
                            detail = sloka.second,
                        ),
                    )
                },
            )
            tasks.add(
                TemplateTask(
                    id = "temple",
                    title = "Temple Visit",
                    subtitle = "Must Do",
                    timeLabel = "Must Do",
                    symbolKey = "temple",
                    daysOfWeek = setOf(5, 6),
                    sacred = true,
                ),
            )
            tasks.add(
                TemplateTask(
                    id = "temple",
                    title = "Temple Visit",
                    subtitle = "Must Do",
                    timeLabel = "Must Do",
                    symbolKey = "temple",
                    daysOfWeek = allDays,
                    sacred = true,
                    modeRule = TaskModeRule.ONLY_WHEN_ON,
                    modeId = "sankashti",
                ),
            )
            val workoutDetails = listOf(
                "Chest" to "Pushups, dands, wide/decline pushups, dips",
                "Back" to "Pullups, wide-grip pullups, inverted rows, supermans",
                "Legs" to "Squats, baithaks, lunges, calf raises, wall sits",
                "Shoulders & Handstands" to
                    "Handstand holds, pike pushups, wall walks, shoulder taps",
                "Arms" to "Close-grip chin-ups, diamond pushups, triceps dips, dead hangs",
                "Abs & Core" to "Crunches, leg raises, planks, hollow-body holds, Russian twists",
                "Full Body & Skill" to
                    "Dands, handstand practice, pushups, pullups, squats & mobility",
            )
            workoutDetails.forEachIndexed(
                {
                    index, workout ->
                    tasks.add(
                        TemplateTask(
                            id = "workout",
                            title = "1.5 hr Workout — ${workout.first}",
                            subtitle = "Evening",
                            timeLabel = "Evening",
                            symbolKey = "dumbbell",
                            daysOfWeek = setOf(index + 1),
                            modeRule = TaskModeRule.HIDE_WHEN_ON,
                            modeId = "fasting",
                            detail = workout.second,
                        ),
                    )
                },
            )
            tasks.add(
                TemplateTask(
                    id = "sandhya_pm",
                    title = "Evening Sandhyavandhane",
                    subtitle = "Evening · Sacred",
                    timeLabel = "Evening",
                    symbolKey = "lotus",
                    daysOfWeek = allDays,
                    sacred = true,
                    detail = "Evening spiritual practice",
                ),
            )
            for (day in 1..7)
            {
                tasks.add(
                    TemplateTask(
                        id = "slokas_pm",
                        title = "Evening Slokas",
                        subtitle = "Evening · Sacred",
                        timeLabel = "Evening",
                        symbolKey = "diya",
                        daysOfWeek = setOf(day),
                        sacred = true,
                        subs = listOf(
                            TemplateSubTask("ramaraksha", "Rama Raksha Stotra"),
                            TemplateSubTask("ganapathi_pm", "Ganapathi Atharvashirsha"),
                            TemplateSubTask(
                                "hanuman",
                                if (day == 6) "Hanuman Chalisa (11×)" else "Hanuman Chalisa",
                            ),
                        ),
                    ),
                )
            }
            val udemySuggestions = listOf(
                "Suggested: Python",
                "Suggested: System Design",
                "Suggested: Python",
                "Suggested: System Design",
                "Suggested: Python",
                "Random Interest: Competitive Coding, Cybersecurity, Data Engineering, etc.",
                "Random Interest: Competitive Coding, Cybersecurity, Data Engineering, etc.",
            )
            udemySuggestions.forEachIndexed(
                {
                    index, suggestion ->
                    tasks.add(
                        TemplateTask(
                            id = "udemy",
                            title = "1 Udemy Section",
                            subtitle = "Night",
                            timeLabel = "Night",
                            symbolKey = "book",
                            daysOfWeek = setOf(index + 1),
                            detail = suggestion,
                        ),
                    )
                },
            )
            tasks.add(
                TemplateTask(
                    id = "contest",
                    title = "Coding Contest",
                    subtitle = "Coding",
                    timeLabel = "Coding",
                    symbolKey = "trophy",
                    daysOfWeek = allDays,
                    modeRule = TaskModeRule.ONLY_WHEN_ON,
                    modeId = "contest",
                    detail = "Rated contest & upsolving",
                ),
            )
            tasks.add(
                TemplateTask(
                    id = "coding",
                    title = "Coding Platforms",
                    subtitle = "Coding",
                    timeLabel = "Coding",
                    symbolKey = "terminal",
                    daysOfWeek = allDays,
                    subs = listOf(
                        TemplateSubTask("code_CodeChef", "CodeChef"),
                        TemplateSubTask("code_Codeforces", "Codeforces"),
                        TemplateSubTask("code_LeetCode", "LeetCode"),
                        TemplateSubTask("code_GFG", "GFG"),
                        TemplateSubTask("code_Code360", "Code360"),
                    ),
                ),
            )
            tasks.add(
                TemplateTask(
                    id = "journal",
                    title = "Journal",
                    subtitle = "Night",
                    timeLabel = "Night",
                    symbolKey = "journal",
                    daysOfWeek = allDays,
                    detail = "Daily reflection & log",
                ),
            )
            return RoutineTemplate(modes, tasks)
        }
    }
}
