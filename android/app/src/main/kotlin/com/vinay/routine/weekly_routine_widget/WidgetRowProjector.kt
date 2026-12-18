package com.vinay.routine.weekly_routine_widget

import java.util.Locale

data class WidgetRow(
    val kind: Int,
    val id: String,
    val date: String,
    val title: String,
    val tag: String,
    val checked: Boolean,
    val completed: Boolean,
    val sacred: Boolean,
    val subtitle: String = "",
    val remindTime: String? = null,
    val remindOn: Boolean = false,
    val symbolKey: String = "",
)

object WidgetRowProjector
{
    const val ROW_SIMPLE = 0
    const val ROW_GROUP = 1
    const val ROW_SUB = 2
    const val ROW_ADD_SUB = 3

    // Counts leaf tasks only, matching Dart countProgress
    fun progress(repo: RoutineRepository, date: String): Pair<Int, Int>
    {
        val plan = repo.planFor(date)
        val done = repo.doneSetFor(date)
        var completed = 0
        var total = 0
        for (i in 0 until plan.length())
        {
            val item = plan.optJSONObject(i) ?: continue
            val subs = item.optJSONArray("subs")
            if (subs == null)
            {
                val id = item.optString("id")
                if (id.isNotEmpty())
                {
                    total += 1
                    if (done.contains(id))
                    {
                        completed += 1
                    }
                }
            }
            else
            {
                for (j in 0 until subs.length())
                {
                    val sub = subs.optJSONObject(j) ?: continue
                    val subId = sub.optString("id")
                    if (subId.isNotEmpty())
                    {
                        total += 1
                        if (done.contains(subId))
                        {
                            completed += 1
                        }
                    }
                }
            }
        }
        return Pair(completed, total)
    }

    fun rows(
        repo: RoutineRepository,
        date: String,
        showAll: Boolean = false,
    ): List<WidgetRow>
    {
        val plan = repo.planFor(date)
        val done = repo.doneSetFor(date)
        val expanded = repo.expandedSet()
        val dayReminders = repo.allReminders().optJSONObject(date)
        val meta = repo.metaFor(date)
        val blocks = ArrayList<WidgetRowBlock>()

        for (i in 0 until plan.length())
        {
            val item = plan.optJSONObject(i) ?: continue
            val id = item.optString("id")
            val title = item.optString("title")
            if (id.isEmpty() || title.isEmpty())
            {
                continue
            }
            val sacred = item.optBoolean("sacred")
            val custom = item.optBoolean("custom")
            val subs = item.optJSONArray("subs")
            val rem = ReminderCodec.parse(dayReminders?.optString(id))

            if (subs == null)
            {
                val complete = done.contains(id)
                if (!showAll && complete)
                {
                    continue
                }
                val fallbackSubtitle = simpleSubtitle(
                    id,
                    item.optString("time"),
                    sacred,
                    meta.sankashti,
                )
                val templateSubtitle = item.optString("subtitle")
                val subtitle = if (id != "temple" && templateSubtitle.isNotEmpty())
                {
                    templateSubtitle
                }
                else
                {
                    fallbackSubtitle
                }
                blocks.add(
                    WidgetRowBlock(
                        completed = complete,
                        rows = listOf(
                            WidgetRow(
                                kind = ROW_SIMPLE,
                                id = id,
                                date = date,
                                title = title,
                                tag = "",
                                checked = complete,
                                completed = complete,
                                sacred = sacred,
                                subtitle = subtitle,
                                remindTime = rem?.time,
                                remindOn = rem?.enabled == true,
                                symbolKey = item.optString("symbolKey"),
                            ),
                        ),
                    ),
                )
                continue
            }

            var doneCount = 0
            for (j in 0 until subs.length())
            {
                val sub = subs.optJSONObject(j) ?: continue
                if (done.contains(sub.optString("id")))
                {
                    doneCount += 1
                }
            }

            val complete = subs.length() > 0 && doneCount == subs.length()
            if (!showAll && complete)
            {
                continue
            }
            val isOpen = expanded.contains("$date|$id")
            val blockRows = ArrayList<WidgetRow>()
            blockRows.add(
                WidgetRow(
                    kind = ROW_GROUP,
                    id = id,
                    date = date,
                    title = title,
                    tag = "$doneCount/${subs.length()}",
                    checked = isOpen,
                    completed = complete,
                    sacred = sacred,
                    subtitle = "${item.optString("time").uppercase(Locale.ROOT)} · " +
                        "$doneCount OF ${subs.length()}",
                    remindTime = rem?.time,
                    remindOn = rem?.enabled == true,
                    symbolKey = item.optString("symbolKey"),
                ),
            )

            if (isOpen)
            {
                val remainingSubs = ArrayList<WidgetRow>()
                val completedSubs = ArrayList<WidgetRow>()
                for (j in 0 until subs.length())
                {
                    val sub = subs.optJSONObject(j) ?: continue
                    val subId = sub.optString("id")
                    val subTitle = sub.optString("title")
                    if (subId.isEmpty() || subTitle.isEmpty())
                    {
                        continue
                    }
                    val subRem = ReminderCodec.parse(dayReminders?.optString(subId))
                    val subComplete = done.contains(subId)
                    val groupSubtitle = item.optString("subtitle")
                    val subSubtitle = if (groupSubtitle.isNotEmpty())
                    {
                        groupSubtitle
                    }
                    else
                    {
                        simpleSubtitle(id, item.optString("time"), sacred, meta.sankashti)
                    }
                    val subRow = WidgetRow(
                        kind = ROW_SUB,
                        id = subId,
                        date = date,
                        title = subTitle,
                        tag = "",
                        checked = subComplete,
                        completed = subComplete,
                        sacred = sacred,
                        subtitle = subSubtitle,
                        remindTime = subRem?.time,
                        remindOn = subRem?.enabled == true,
                        symbolKey = item.optString("symbolKey"),
                    )
                    if (subComplete)
                    {
                        if (showAll)
                        {
                            completedSubs.add(subRow)
                        }
                    }
                    else
                    {
                        remainingSubs.add(subRow)
                    }
                }
                blockRows.addAll(remainingSubs)
                blockRows.addAll(completedSubs)
                if (custom)
                {
                    blockRows.add(
                        WidgetRow(
                            kind = ROW_ADD_SUB,
                            id = id,
                            date = date,
                            title = "Add item to $title",
                            tag = "",
                            checked = false,
                            completed = false,
                            sacred = false,
                            subtitle = "ADD TO LIST",
                            symbolKey = "spark",
                        ),
                    )
                }
            }
            blocks.add(WidgetRowBlock(complete, blockRows))
        }
        val ordered = orderBlocks(blocks, showAll)
        return ordered.flatMap(
            {
                block -> block.rows
            },
        )
    }

    private fun simpleSubtitle(
        id: String,
        time: String,
        sacred: Boolean,
        sankashti: Boolean,
    ): String
    {
        if (id == "temple")
        {
            return if (sankashti) "MUST DO · SANKASHTI" else "MUST DO"
        }
        val labels = ArrayList<String>(2)
        if (time.isNotEmpty())
        {
            labels.add(time.uppercase(Locale.ROOT))
        }
        if (sacred)
        {
            labels.add("SACRED")
        }
        return labels.joinToString(" · ")
    }

    internal fun orderBlocks(
        blocks: List<WidgetRowBlock>,
        showAll: Boolean,
    ): List<WidgetRowBlock>
    {
        if (!showAll)
        {
            return blocks
        }
        val remaining = blocks.filter(
            {
                block -> !block.completed
            },
        )
        val completed = blocks.filter(
            {
                block -> block.completed
            },
        )
        return remaining + completed
    }
}

internal data class WidgetRowBlock(
    val completed: Boolean,
    val rows: List<WidgetRow>,
)
