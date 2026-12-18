package com.vinay.routine.weekly_routine_widget

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class DayMeta(
    val fasting: Boolean = false,
    val contest: Boolean = false,
    val sankashti: Boolean = false,
)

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
    ): JSONArray
    {
        val spec = specFor(date)
        val needsTemple = spec.defaultTemple || meta.sankashti
        val templeReason = when
        {
            spec.defaultTemple && meta.sankashti -> "${spec.name} & Sankashti"
            meta.sankashti -> "Sankashti"
            else -> spec.name
        }
        val items = JSONArray()
        items.put(
            item(
                id = "sandhya_am",
                time = "Morning",
                title = "Morning Sandhyavandhane",
                detail = "Morning spiritual practice",
                sacred = true,
            ),
        )
        items.put(
            group(
                id = "slokas_am",
                time = "Morning",
                title = "Morning Slokas",
                sacred = true,
                subs = listOf(
                    "aditya" to "Aditya Hridayam (3×)",
                    "subrahmanya" to "Subrahmanya Mala Mantra Stotra",
                    "ganapathi_am" to "Ganapathi Atharvashirsha",
                ),
            ),
        )
        if (!meta.fasting)
        {
            items.put(item("jog", "Morning", "10km Jog", "Fixed morning run"))
        }
        items.put(
            item(
                "daytime",
                "Daytime",
                spec.daytimeTitle,
                spec.daytimeDetail,
            ),
        )
        if (spec.specialSloka != null)
        {
            items.put(
                item(
                    "special_sloka",
                    "Special Sloka",
                    spec.specialSloka,
                    "${spec.name} Special Sloka",
                    sacred = true,
                ),
            )
        }
        if (needsTemple)
        {
            items.put(
                item(
                    "temple",
                    "Must Do",
                    "Temple Visit",
                    "$templeReason — Must do",
                    sacred = true,
                ),
            )
        }
        if (!meta.fasting)
        {
            items.put(
                item(
                    "workout",
                    "Evening",
                    "1.5 hr Workout — ${spec.workoutFocus}",
                    spec.workoutDetail,
                ),
            )
        }
        items.put(
            item(
                id = "sandhya_pm",
                time = "Evening",
                title = "Evening Sandhyavandhane",
                detail = "Evening spiritual practice",
                sacred = true,
            ),
        )
        items.put(
            group(
                id = "slokas_pm",
                time = "Evening",
                title = "Evening Slokas",
                sacred = true,
                subs = listOf(
                    "ramaraksha" to "Rama Raksha Stotra",
                    "ganapathi_pm" to "Ganapathi Atharvashirsha",
                    "hanuman" to spec.eveningHanumanLabel,
                ),
            ),
        )
        items.put(item("udemy", "Night", "1 Udemy Section", spec.udemySuggestion))
        if (meta.contest)
        {
            items.put(
                item(
                    "contest",
                    "Coding",
                    "Coding Contest",
                    "Rated contest & upsolving",
                ),
            )
        }
        items.put(
            group(
                id = "coding",
                time = "Coding",
                title = "Coding Platforms",
                subs = listOf(
                    "CodeChef",
                    "Codeforces",
                    "LeetCode",
                    "GFG",
                    "Code360",
                ).map(
                    {
                        platform -> "code_$platform" to platform
                    },
                ),
            ),
        )
        items.put(item("journal", "Night", "Journal", "Daily reflection & log"))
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
            if (entry.optBoolean("isList"))
            {
                custom.put("subs", entry.optJSONArray("subs") ?: JSONArray())
            }
            items.put(custom)
        }
    }

    private fun item(
        id: String,
        time: String,
        title: String,
        detail: String,
        sacred: Boolean = false,
    ): JSONObject
    {
        val value = JSONObject()
        value.put("id", id)
        value.put("time", time)
        value.put("title", title)
        value.put("detail", detail)
        value.put("sacred", sacred)
        value.put("custom", false)
        return value
    }

    private fun group(
        id: String,
        time: String,
        title: String,
        subs: List<Pair<String, String>>,
        sacred: Boolean = false,
    ): JSONObject
    {
        val value = item(id, time, title, "", sacred)
        val subArray = JSONArray()
        for ((subId, subTitle) in subs)
        {
            val sub = JSONObject()
            sub.put("id", subId)
            sub.put("title", subTitle)
            subArray.put(sub)
        }
        value.put("subs", subArray)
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
