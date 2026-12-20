package com.vinay.routine.weekly_routine_widget

import java.util.Locale

data class ModeDefinition(
    val id: String,
    val label: String,
    val symbolKey: String,
    val pinnedToWidget: Boolean = true,
)

enum class TaskModeRule
{
    ALWAYS,
    ONLY_WHEN_ON,
    HIDE_WHEN_ON,
}

data class TemplateSubTask(
    val id: String,
    val title: String,
)

class TemplateTask(
    val id: String,
    val title: String,
    subtitle: String,
    val timeLabel: String,
    val symbolKey: String,
    daysOfWeek: Set<Int>,
    val sacred: Boolean = false,
    val modeRule: TaskModeRule = TaskModeRule.ALWAYS,
    val modeId: String? = null,
    subs: List<TemplateSubTask> = emptyList(),
    val detail: String = "",
)
{
    val subtitle: String = subtitle.trim().uppercase(Locale.ROOT)
    val daysOfWeek: Set<Int> = daysOfWeek.toSet()
    val subs: List<TemplateSubTask> = subs.toList()

    override fun equals(other: Any?): Boolean
    {
        if (this === other)
        {
            return true
        }
        if (other !is TemplateTask)
        {
            return false
        }
        return id == other.id &&
            title == other.title &&
            subtitle == other.subtitle &&
            timeLabel == other.timeLabel &&
            symbolKey == other.symbolKey &&
            daysOfWeek == other.daysOfWeek &&
            sacred == other.sacred &&
            modeRule == other.modeRule &&
            modeId == other.modeId &&
            subs == other.subs &&
            detail == other.detail
    }

    override fun hashCode(): Int
    {
        var result = id.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + subtitle.hashCode()
        result = 31 * result + timeLabel.hashCode()
        result = 31 * result + symbolKey.hashCode()
        result = 31 * result + daysOfWeek.hashCode()
        result = 31 * result + sacred.hashCode()
        result = 31 * result + modeRule.hashCode()
        result = 31 * result + (modeId?.hashCode() ?: 0)
        result = 31 * result + subs.hashCode()
        result = 31 * result + detail.hashCode()
        return result
    }

    override fun toString(): String
    {
        return "TemplateTask(id=$id, title=$title, subtitle=$subtitle)"
    }
}

data class RoutineTemplate(
    val modes: List<ModeDefinition>,
    val tasks: List<TemplateTask>,
)
{
    fun withoutMode(modeId: String): RoutineTemplate
    {
        val remainingModes = modes.filterNot(
            {
                mode -> mode.id == modeId
            },
        )
        val cleanedTasks = tasks.map(
            {
                task ->
                if (task.modeId == modeId)
                {
                    TemplateTask(
                        id = task.id,
                        title = task.title,
                        subtitle = task.subtitle,
                        timeLabel = task.timeLabel,
                        symbolKey = task.symbolKey,
                        daysOfWeek = task.daysOfWeek,
                        sacred = task.sacred,
                        modeRule = TaskModeRule.ALWAYS,
                        modeId = null,
                        subs = task.subs,
                        detail = task.detail,
                    )
                }
                else
                {
                    task
                }
            },
        )
        return RoutineTemplate(modes = remainingModes, tasks = cleanedTasks)
    }

    fun tasksFor(dayOfWeek: Int, enabledModes: Set<String>): List<TemplateTask>
    {
        val modeIds = HashSet<String>()
        for (mode in modes)
        {
            modeIds.add(mode.id)
        }
        val enabled = enabledModes.intersect(modeIds)
        val selected = ArrayList<TemplateTask>()
        val seen = HashSet<String>()
        for (task in tasks)
        {
            val matchesDay = task.daysOfWeek.isEmpty() || dayOfWeek in task.daysOfWeek
            val modeIsOn = task.modeId != null && task.modeId in enabled
            val matchesMode = when (task.modeRule)
            {
                TaskModeRule.ALWAYS -> true
                TaskModeRule.ONLY_WHEN_ON -> modeIsOn
                TaskModeRule.HIDE_WHEN_ON -> !modeIsOn
            }
            if (matchesDay && matchesMode && seen.add(task.id))
            {
                selected.add(task)
            }
        }
        return selected
    }
}
