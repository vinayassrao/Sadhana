package com.vinay.routine.weekly_routine_widget

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class DayMeta(
    val enabledModes: Set<String> = emptySet(),
)
{
    val fasting: Boolean
        get() = "fasting" in enabledModes
    val contest: Boolean
        get() = "contest" in enabledModes
    val sankashti: Boolean
        get() = "sankashti" in enabledModes

    constructor(
        fasting: Boolean = false,
        contest: Boolean = false,
        sankashti: Boolean = false,
    ) : this(
        buildSet(
            {
                if (fasting)
                {
                    add("fasting")
                }
                if (contest)
                {
                    add("contest")
                }
                if (sankashti)
                {
                    add("sankashti")
                }
            },
        ),
    )
}

private data class WeekdaySpec(
    val name: String,
    val defaultTemple: Boolean,
    val specialSloka: String?,
    val daytimeTitle: String,
    val daytimeDetail: String,
    val workoutFocus: String,
    val workoutDetail: String,
    val udemySuggestion: String,
    val eveningHanumanLabel: String = "Hanuman Chalisa",
)

object RoutineSchedule
{
    fun buildPlan(
        date: LocalDate,
        meta: DayMeta,
        customEntries: JSONArray?,
        template: RoutineTemplate = RoutineTemplateStore.defaultTemplate(),
    ): JSONArray
    {
        val spec = specFor(date)
        val items = JSONArray()
        for (task in template.tasksFor(date.dayOfWeek.value, meta.enabledModes))
        {
            val detail = if (task.id == "temple")
            {
                val reason = if (meta.sankashti && date.dayOfWeek.value in setOf(5, 6))
                {
                    "${spec.name} & Sankashti"
                }
                else if (meta.sankashti)
                {
                    "Sankashti"
                }
                else
                {
                    spec.name
                }
                "$reason — Must do"
            }
            else
            {
                task.detail
            }
            items.put(
                planItem(
                    id = task.id,
                    time = task.timeLabel,
                    title = task.title,
                    detail = detail,
                    subtitle = task.subtitle,
                    symbolKey = task.symbolKey,
                    sacred = task.sacred,
                    subs = task.subs,
                ),
            )
        }
        appendCustomEntries(items, customEntries)
        return items
    }

    private fun appendCustomEntries(items: JSONArray, entries: JSONArray?)
    {
        if (entries == null)
        {
            return
        }
        for (index in 0 until entries.length())
        {
            val entry = entries.optJSONObject(index) ?: continue
            val id = entry.optString("id")
            val title = entry.optString("title")
            if (id.isEmpty() || title.isEmpty())
            {
                continue
            }
            val custom = JSONObject()
            custom.put("id", id)
            custom.put("time", if (entry.optBoolean("isList")) "My List" else "My Task")
            custom.put("title", title)
            custom.put("sacred", false)
            custom.put("custom", true)
            custom.put("subtitle", if (entry.optBoolean("isList")) "My List" else "My Task")
            custom.put("symbolKey", "spark")
            if (entry.optBoolean("isList"))
            {
                custom.put("subs", entry.optJSONArray("subs") ?: JSONArray())
            }
            items.put(custom)
        }
    }

    private fun planItem(
        id: String,
        time: String,
        title: String,
        detail: String,
        subtitle: String,
        symbolKey: String,
        sacred: Boolean,
        subs: List<TemplateSubTask>,
    ): JSONObject
    {
        val value = JSONObject()
            .put("id", id)
            .put("time", time)
            .put("title", title)
            .put("detail", detail)
            .put("subtitle", subtitle)
            .put("symbolKey", symbolKey)
            .put("sacred", sacred)
            .put("custom", false)
        if (subs.isNotEmpty())
        {
            val subArray = JSONArray()
            for (sub in subs)
            {
                subArray.put(
                    JSONObject()
                        .put("id", sub.id)
                        .put("title", sub.title),
                )
            }
            value.put("subs", subArray)
        }
        return value
    }

    private fun specFor(date: LocalDate): WeekdaySpec
    {
        return when (date.dayOfWeek.value)
        {
            2 -> WeekdaySpec(
                "Tuesday", false, null, "Job", "Full-time workday", "Back",
                "Pullups, wide-grip pullups, inverted rows, supermans",
                "Suggested: System Design",
            )
            3 -> WeekdaySpec(
                "Wednesday", false, "Vishnu Sahasranamam Stotra", "Job",
                "Full-time workday", "Legs",
                "Squats, baithaks, lunges, calf raises, wall sits",
                "Suggested: Python",
            )
            4 -> WeekdaySpec(
                "Thursday", false, "Datta Mala Stotra", "Job",
                "Full-time workday", "Shoulders & Handstands",
                "Handstand holds, pike pushups, wall walks, shoulder taps",
                "Suggested: System Design",
            )
            5 -> WeekdaySpec(
                "Friday", true, "Lalitha Sahasranama Stotra", "Job",
                "Full-time workday", "Arms",
                "Close-grip chin-ups, diamond pushups, triceps dips, dead hangs",
                "Suggested: Python",
            )
            6 -> WeekdaySpec(
                "Saturday", true, "Karthavirya Arjuna Stotra",
                "Game from Scratch", "Weekend build session", "Abs & Core",
                "Crunches, leg raises, planks, hollow-body holds, Russian twists",
                "Random Interest: Competitive Coding, Cybersecurity, Data Engineering, etc.",
                "Hanuman Chalisa (11×)",
            )
            7 -> WeekdaySpec(
                "Sunday", false, null, "Game from Scratch",
                "Weekend build session", "Full Body & Skill",
                "Dands, handstand practice, pushups, pullups, squats & mobility",
                "Random Interest: Competitive Coding, Cybersecurity, Data Engineering, etc.",
            )
            else -> WeekdaySpec(
                "Monday", false, null, "Job", "Full-time workday", "Chest",
                "Pushups, dands, wide/decline pushups, dips", "Suggested: Python",
            )
        }
    }
}

object WidgetWeekRange
{
    fun start(date: LocalDate): LocalDate
    {
        return date.with(
            java.time.temporal.TemporalAdjusters.previousOrSame(
                java.time.DayOfWeek.SUNDAY,
            ),
        )
    }

    fun daysFor(date: LocalDate): List<LocalDate>
    {
        val start = start(date)
        val days = ArrayList<LocalDate>(7)
        for (offset in 0L..6L)
        {
            days.add(start.plusDays(offset))
        }
        return days
    }
}
