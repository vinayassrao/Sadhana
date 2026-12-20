package com.vinay.routine.weekly_routine_widget

import android.content.Context
import android.content.DialogInterface
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.text.TextUtils
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import java.util.Locale

class RoutineTabController(
    private val context: Context,
    private val onOpenTaskEditor: (taskId: String?, index: Int) -> Unit,
    private val onTemplateChanged: (RoutineTemplate) -> Unit,
)
{
    private var selectedRoutineWeekday: Int? = null
    private var theme: WidgetTheme = WidgetTheme.initial()
    private var routineTemplate: RoutineTemplate = RoutineTemplateStore.defaultTemplate()
    private val routineWeekdayButtons = linkedMapOf<Int?, ImageView>()
    private lateinit var routineAddButton: MaterialButton
    private lateinit var routineResetButton: MaterialButton
    private lateinit var routineTaskList: LinearLayout

    fun buildRoutineSection(
        content: LinearLayout,
        initialTheme: WidgetTheme,
        initialTemplate: RoutineTemplate,
        styleButton: (MaterialButton) -> Unit,
    )
    {
        theme = initialTheme
        routineTemplate = initialTemplate
        routineWeekdayButtons.clear()

        val actionRow = LinearLayout(context)
        actionRow.orientation = LinearLayout.HORIZONTAL
        routineAddButton = MaterialButton(context)
        routineAddButton.text = "+ Add Task"
        styleButton(routineAddButton)
        routineAddButton.setOnClickListener(
            {
                onOpenTaskEditor(null, -1)
            },
        )
        actionRow.addView(routineAddButton, LinearLayout.LayoutParams(0, dp(44), 1f))
        routineResetButton = MaterialButton(context)
        routineResetButton.text = "Reset"
        styleButton(routineResetButton)
        routineResetButton.setOnClickListener(
            {
                confirmResetTemplate()
            },
        )
        val resetParams = LinearLayout.LayoutParams(0, dp(44), 1f)
        resetParams.marginStart = dp(8)
        actionRow.addView(routineResetButton, resetParams)
        content.addView(actionRow, UiThemeKit.matchWrap(context, topDp = 14))

        val weekdayRow = LinearLayout(context)
        weekdayRow.orientation = LinearLayout.HORIZONTAL
        val weekdays = listOf(
            Triple(null, "ALL", "All days"),
            Triple(7, "S", "Sunday"),
            Triple(1, "M", "Monday"),
            Triple(2, "T", "Tuesday"),
            Triple(3, "W", "Wednesday"),
            Triple(4, "T", "Thursday"),
            Triple(5, "F", "Friday"),
            Triple(6, "S", "Saturday"),
        )
        for ((day, _, contentDescription) in weekdays)
        {
            val button = ImageView(context)
            button.scaleType = ImageView.ScaleType.CENTER_INSIDE
            button.contentDescription = contentDescription
            button.isClickable = true
            button.isFocusable = true
            button.setOnClickListener(
                {
                    selectedRoutineWeekday = day
                    renderRoutineWeekdayButtons()
                    renderRoutineTasks()
                },
            )
            weekdayRow.addView(button, LinearLayout.LayoutParams(0, dp(40), 1f))
            routineWeekdayButtons[day] = button
        }
        content.addView(weekdayRow, UiThemeKit.matchWrap(context, topDp = 12))
        routineTaskList = LinearLayout(context)
        routineTaskList.orientation = LinearLayout.VERTICAL
        content.addView(routineTaskList, UiThemeKit.matchWrap(context, topDp = 10))
        renderRoutineWeekdayButtons()
        renderRoutineTasks()
    }

    fun render(currentTheme: WidgetTheme, currentTemplate: RoutineTemplate)
    {
        theme = currentTheme
        routineTemplate = currentTemplate
        val activeAccentText = UiThemeKit.contrastColor(theme.accent)
        routineAddButton.backgroundTintList = ColorStateList.valueOf(theme.accent)
        routineAddButton.setTextColor(activeAccentText)
        routineResetButton.backgroundTintList = ColorStateList.valueOf(theme.surface)
        routineResetButton.setTextColor(theme.accent)
        routineResetButton.strokeWidth = dp(1)
        routineResetButton.setStrokeColor(ColorStateList.valueOf(UiThemeKit.hairline(theme.mutedText)))
        renderRoutineWeekdayButtons()
        renderRoutineTasks()
    }

    fun renderRoutineWeekdayButtons()
    {
        routineWeekdayButtons.forEach(
            {
                (day, button) ->
                val selected = day == selectedRoutineWeekday
                val label = when (day)
                {
                    null -> "ALL"
                    7, 6 -> "S"
                    1 -> "M"
                    2 -> "T"
                    3 -> "W"
                    4 -> "T"
                    5 -> "F"
                    else -> ""
                }
                button.setImageBitmap(
                    WidgetIconRenderer.weekDashBitmap(
                        context,
                        label,
                        0,
                        0,
                        selected,
                        theme,
                    ),
                )
            },
        )
    }

    fun renderRoutineTasks()
    {
        routineTaskList.removeAllViews()
        val templateTasks = routineTemplate.tasks
        for (index in templateTasks.indices)
        {
            val task = templateTasks[index]
            val selectedDay = selectedRoutineWeekday
            if (selectedDay != null &&
                task.daysOfWeek.isNotEmpty() &&
                selectedDay !in task.daysOfWeek
            )
            {
                continue
            }
            routineTaskList.addView(
                routineTaskCard(task, index),
                UiThemeKit.matchWrap(context, topDp = if (routineTaskList.childCount == 0) 0 else 8),
            )
        }
        if (routineTaskList.childCount == 0)
        {
            val empty = routineTextLabel("No tasks for this day", 13f, false, theme.mutedText)
            empty.setPadding(dp(8), dp(12), dp(8), dp(12))
            routineTaskList.addView(empty, UiThemeKit.matchWrap(context))
        }
    }

    private fun routineTaskCard(task: TemplateTask, index: Int): MaterialCardView
    {
        val card = MaterialCardView(context)
        card.radius = dp(18).toFloat()
        card.cardElevation = 0f
        card.strokeWidth = dp(1)
        card.setCardBackgroundColor(theme.surface)
        card.setStrokeColor(ColorStateList.valueOf(UiThemeKit.hairline(theme.mutedText)))

        val body = LinearLayout(context)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(12), dp(11), dp(12), dp(10))

        val titleRow = LinearLayout(context)
        titleRow.orientation = LinearLayout.HORIZONTAL
        titleRow.gravity = Gravity.CENTER_VERTICAL
        val badge = ImageView(context)
        badge.setImageBitmap(
            WidgetIconRenderer.symbolBadgeBitmap(
                context,
                task.symbolKey,
                theme,
                completed = false,
                sizeDp = 38,
                iconDp = 20,
            ),
        )
        titleRow.addView(badge, LinearLayout.LayoutParams(dp(42), dp(42)))

        val titleColumn = LinearLayout(context)
        titleColumn.orientation = LinearLayout.VERTICAL
        val title = routineTextLabel(task.title, 14f, true, theme.text)
        title.maxLines = 2
        title.ellipsize = TextUtils.TruncateAt.END
        titleColumn.addView(title, UiThemeKit.matchWrap(context))
        val timeText = if (task.timeLabel.isBlank())
        {
            task.subtitle
        }
        else
        {
            "${task.subtitle} · ${task.timeLabel.uppercase(Locale.ROOT)}"
        }
        titleColumn.addView(
            routineTextLabel(timeText, 10f, false, theme.mutedText),
            UiThemeKit.matchWrap(context, topDp = 2),
        )
        titleColumn.addView(
            routineTextLabel(weekdaySummary(task.daysOfWeek), 10f, false, theme.mutedText),
            UiThemeKit.matchWrap(context, topDp = 2),
        )
        if (task.modeRule != TaskModeRule.ALWAYS)
        {
            val mode = routineTemplate.modes.firstOrNull(
                {
                    item -> item.id == task.modeId
                },
            )
            val ruleLabel = if (task.modeRule == TaskModeRule.ONLY_WHEN_ON)
            {
                "ONLY WHEN"
            }
            else
            {
                "HIDE WHEN"
            }
            val modeBadge = TextView(context)
            modeBadge.text = "$ruleLabel ${mode?.label ?: task.modeId.orEmpty()}"
            modeBadge.textSize = 9f
            modeBadge.setTypeface(modeBadge.typeface, Typeface.BOLD)
            modeBadge.setTextColor(theme.accent)
            modeBadge.background = UiThemeKit.roundedBackground(
                Color.argb(
                    24,
                    Color.red(theme.accent),
                    Color.green(theme.accent),
                    Color.blue(theme.accent),
                ),
                8,
                context.resources.displayMetrics.density,
            )
            modeBadge.setPadding(dp(7), dp(3), dp(7), dp(3))
            titleColumn.addView(modeBadge, UiThemeKit.matchWrap(context, topDp = 5))
        }
        val titleParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        titleParams.marginStart = dp(9)
        titleRow.addView(titleColumn, titleParams)
        body.addView(titleRow, UiThemeKit.matchWrap(context))

        val actions = LinearLayout(context)
        actions.orientation = LinearLayout.HORIZONTAL
        actions.gravity = Gravity.END or Gravity.CENTER_VERTICAL
        val upButton = routineActionButton("Up", "Move task up")
        upButton.isEnabled = index > 0
        upButton.alpha = if (upButton.isEnabled) 1f else 0.45f
        upButton.setOnClickListener(
            {
                moveRoutineTask(index, index - 1)
            },
        )
        actions.addView(upButton, ViewGroup.LayoutParams.WRAP_CONTENT, dp(32))
        val downButton = routineActionButton("Down", "Move task down")
        downButton.isEnabled = index < routineTemplate.tasks.lastIndex
        downButton.alpha = if (downButton.isEnabled) 1f else 0.45f
        downButton.setOnClickListener(
            {
                moveRoutineTask(index, index + 1)
            },
        )
        val downParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            dp(32),
        )
        downParams.marginStart = dp(5)
        actions.addView(downButton, downParams)
        val deleteButton = routineActionButton("Delete", "Delete task")
        deleteButton.setTextColor(theme.mutedText)
        val deleteParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            dp(32),
        )
        deleteParams.marginStart = dp(5)
        actions.addView(deleteButton, deleteParams)
        deleteButton.setOnClickListener(
            {
                confirmDeleteRoutineTask(index)
            },
        )
        body.addView(actions, UiThemeKit.matchWrap(context, topDp = 8))
        card.addView(
            body,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )
        card.setOnClickListener(
            {
                onOpenTaskEditor(task.id, index)
            },
        )
        return card
    }

    private fun routineActionButton(label: String, description: String): MaterialButton
    {
        val button = MaterialButton(context)
        button.text = label
        button.contentDescription = description
        button.isAllCaps = false
        button.cornerRadius = dp(12)
        button.minHeight = dp(32)
        button.minWidth = dp(44)
        button.insetTop = 0
        button.insetBottom = 0
        button.setPadding(dp(7), 0, dp(7), 0)
        button.textSize = 10f
        button.backgroundTintList = ColorStateList.valueOf(theme.surface)
        button.setTextColor(theme.accent)
        button.strokeWidth = dp(1)
        button.setStrokeColor(ColorStateList.valueOf(UiThemeKit.hairline(theme.mutedText)))
        return button
    }

    private fun routineTextLabel(
        text: String,
        size: Float,
        bold: Boolean,
        color: Int,
    ): TextView
    {
        val view = TextView(context)
        view.text = text
        view.textSize = size
        view.setTextColor(color)
        if (bold)
        {
            view.setTypeface(view.typeface, Typeface.BOLD)
        }
        return view
    }

    private fun weekdaySummary(days: Set<Int>): String
    {
        if (days.isEmpty() || days.size == 7)
        {
            return "Every day"
        }
        if (days == setOf(1, 2, 3, 4, 5))
        {
            return "Weekdays"
        }
        if (days == setOf(6, 7))
        {
            return "Sat · Sun"
        }
        val labels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        return days.sorted().map(
            {
                day -> labels[day - 1]
            },
        ).joinToString(" · ")
    }

    private fun moveRoutineTask(fromIndex: Int, toIndex: Int)
    {
        if (toIndex !in routineTemplate.tasks.indices)
        {
            return
        }
        val tasks = routineTemplate.tasks.toMutableList()
        val moved = tasks[fromIndex]
        tasks[fromIndex] = tasks[toIndex]
        tasks[toIndex] = moved
        saveTemplate(routineTemplate.copy(tasks = tasks))
    }

    private fun confirmDeleteRoutineTask(index: Int)
    {
        val task = routineTemplate.tasks[index]
        AlertDialog.Builder(context)
            .setTitle("Remove ${task.title}?")
            .setMessage("This task will be removed from your routine template.")
            .setPositiveButton(
                "Remove",
                {
                    _: DialogInterface,
                    _: Int ->
                    val tasks = routineTemplate.tasks.toMutableList()
                    tasks.removeAt(index)
                    saveTemplate(routineTemplate.copy(tasks = tasks))
                },
            )
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmResetTemplate()
    {
        AlertDialog.Builder(context)
            .setTitle("Reset routine?")
            .setMessage("Restore the default weekly routine template?")
            .setPositiveButton(
                "Reset",
                {
                    _: DialogInterface,
                    _: Int ->
                    val template = SadhanaStoreFactory.templateStore(context).resetToDefault()
                    routineTemplate = template
                    onTemplateChanged(template)
                },
            )
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun saveTemplate(template: RoutineTemplate)
    {
        SadhanaStoreFactory.templateStore(context).saveTemplate(template)
        routineTemplate = template
        onTemplateChanged(template)
    }

    private fun dp(value: Int): Int
    {
        return UiThemeKit.dp(context, value)
    }
}
