package com.vinay.routine.weekly_routine_widget

import android.app.Activity
import android.app.AlertDialog
import android.content.DialogInterface
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputFilter
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.switchmaterial.SwitchMaterial
import java.util.Locale

class TaskEditorActivity : AppCompatActivity()
{
    private lateinit var theme: WidgetTheme
    private lateinit var template: RoutineTemplate
    private lateinit var taskTitle: EditText
    private lateinit var taskSubtitle: EditText
    private lateinit var taskTime: EditText
    private lateinit var symbolBadge: ImageView
    private lateinit var symbolLabel: TextView
    private lateinit var weekdayChips: LinearLayout
    private lateinit var modeSummary: TextView
    private lateinit var modeRuleButton: MaterialButton
    private lateinit var modePickerButton: MaterialButton
    private lateinit var subtasksList: LinearLayout
    private lateinit var subtaskInput: EditText
    private lateinit var sacredSwitch: SwitchMaterial
    private val selectedDays = linkedSetOf<Int>()
    private val subtasks = ArrayList<TemplateSubTask>()
    private var selectedSymbolKey = "spark"
    private var selectedModeRule = TaskModeRule.ALWAYS
    private var selectedModeId: String? = null
    private var editingIndex = -1
    private var editingTask: TemplateTask? = null
    private var isEditing = false

    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val store = SharedPrefsKeyValueStore(this, SchemaKeys.PREFS_NAME)
        theme = WidgetTheme.read(
            intent.getStringExtra(EXTRA_THEME_JSON) ?: store.readString(SchemaKeys.KEY_THEME),
        )
        template = RoutineTemplateStore(store).loadTemplate()
        loadExistingTask()
        buildEditor()
    }

    private fun loadExistingTask()
    {
        val taskId = intent.getStringExtra(EXTRA_TASK_ID)
        val requestedIndex = intent.getIntExtra(EXTRA_TASK_INDEX, -1)
        val indexedTask = template.tasks.getOrNull(requestedIndex)
        val task = if (taskId != null && indexedTask?.id == taskId)
        {
            indexedTask
        }
        else if (taskId != null)
        {
            template.tasks.firstOrNull(
                {
                    candidate -> candidate.id == taskId
                },
            )
        }
        else
        {
            null
        }
        if (task == null)
        {
            selectedDays.addAll(1..7)
            selectedSymbolKey = "spark"
            isEditing = false
            return
        }
        editingTask = task
        editingIndex = if (indexedTask === task) requestedIndex else template.tasks.indexOf(task)
        isEditing = true
        selectedSymbolKey = task.symbolKey
        if (task.daysOfWeek.isEmpty())
        {
            selectedDays.addAll(1..7)
        }
        else
        {
            selectedDays.addAll(task.daysOfWeek)
        }
        selectedModeRule = task.modeRule
        selectedModeId = task.modeId
        subtasks.addAll(task.subs)
    }

    private fun buildEditor()
    {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(theme.background)
        ViewCompat.setOnApplyWindowInsetsListener(
            root,
            {
                view,
                insets ->
                val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                view.setPadding(
                    dp(20) + systemBars.left,
                    dp(12) + systemBars.top,
                    dp(20) + systemBars.right,
                    dp(14) + systemBars.bottom,
                )
                insets
            },
        )

        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        val heading = TextView(this)
        heading.text = if (isEditing) "Edit Task" else "Add Task"
        heading.textSize = 22f
        heading.setTextColor(theme.text)
        heading.setTypeface(heading.typeface, Typeface.BOLD)
        header.addView(heading, LinearLayout.LayoutParams(0, dp(44), 1f))
        val cancelButton = actionButton("Cancel", false)
        cancelButton.setOnClickListener(
            {
                finish()
            },
        )
        header.addView(cancelButton, LinearLayout.LayoutParams(dp(88), dp(42)))
        root.addView(header, matchWrap())

        val scroll = ScrollView(this)
        scroll.clipToPadding = false
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL

        taskTitle = addEditField(content, "Title", "Required")
        taskSubtitle = addEditField(content, "Subtitle", "Shown in uppercase")
        taskSubtitle.filters = arrayOf(InputFilter.AllCaps())
        taskTime = addEditField(content, "Time / Slot label", "Morning, Daytime, Evening, Night")
        taskTitle.setText(editingTask?.title.orEmpty())
        taskSubtitle.setText(editingTask?.subtitle.orEmpty())
        taskTime.setText(editingTask?.timeLabel.orEmpty())

        addSectionTitle(content, "Symbol")
        val symbolCard = MaterialCardView(this)
        symbolCard.radius = dp(16).toFloat()
        symbolCard.cardElevation = 0f
        symbolCard.strokeWidth = dp(1)
        symbolCard.setCardBackgroundColor(theme.surface)
        symbolCard.setStrokeColor(ColorStateList.valueOf(hairline(theme.mutedText)))
        val symbolRow = LinearLayout(this)
        symbolRow.orientation = LinearLayout.HORIZONTAL
        symbolRow.gravity = Gravity.CENTER_VERTICAL
        symbolRow.setPadding(dp(12), dp(8), dp(12), dp(8))
        symbolBadge = ImageView(this)
        symbolRow.addView(symbolBadge, LinearLayout.LayoutParams(dp(40), dp(40)))
        symbolLabel = TextView(this)
        symbolLabel.textSize = 14f
        symbolLabel.setTextColor(theme.text)
        symbolLabel.setTypeface(symbolLabel.typeface, Typeface.BOLD)
        val symbolTextParams = LinearLayout.LayoutParams(0, dp(40), 1f)
        symbolTextParams.marginStart = dp(10)
        symbolRow.addView(symbolLabel, symbolTextParams)
        val symbolButton = actionButton("Choose", false)
        symbolButton.setOnClickListener(
            {
                showSymbolPicker()
            },
        )
        symbolRow.addView(symbolButton, LinearLayout.LayoutParams(dp(94), dp(38)))
        symbolCard.addView(
            symbolRow,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )
        content.addView(symbolCard, matchWrap(top = 8))
        renderSelectedSymbol()

        addSectionTitle(content, "Days of week")
        val presets = LinearLayout(this)
        presets.orientation = LinearLayout.HORIZONTAL
        val everyDayPreset = actionButton("Every day", false)
        everyDayPreset.setOnClickListener(
            {
                selectedDays.clear()
                selectedDays.addAll(1..7)
                renderWeekdayChips()
            },
        )
        presets.addView(everyDayPreset, LinearLayout.LayoutParams(0, dp(38), 1f))
        val weekdaysPreset = actionButton("Weekdays", false)
        weekdaysPreset.setOnClickListener(
            {
                selectedDays.clear()
                selectedDays.addAll(1..5)
                renderWeekdayChips()
            },
        )
        val weekdaysParams = LinearLayout.LayoutParams(0, dp(38), 1f)
        weekdaysParams.marginStart = dp(6)
        presets.addView(weekdaysPreset, weekdaysParams)
        val weekendPreset = actionButton("Weekends", false)
        weekendPreset.setOnClickListener(
            {
                selectedDays.clear()
                selectedDays.addAll(listOf(6, 7))
                renderWeekdayChips()
            },
        )
        val weekendParams = LinearLayout.LayoutParams(0, dp(38), 1f)
        weekendParams.marginStart = dp(6)
        presets.addView(weekendPreset, weekendParams)
        content.addView(presets, matchWrap(top = 8))

        val weekdayScroll = HorizontalScrollView(this)
        weekdayScroll.isHorizontalScrollBarEnabled = false
        weekdayChips = LinearLayout(this)
        weekdayChips.orientation = LinearLayout.HORIZONTAL
        weekdayScroll.addView(
            weekdayChips,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        content.addView(weekdayScroll, matchWrap(top = 8))
        renderWeekdayChips()

        sacredSwitch = SwitchMaterial(this)
        sacredSwitch.text = "Sacred / Highlight"
        sacredSwitch.setTextColor(theme.text)
        sacredSwitch.isChecked = editingTask?.sacred == true
        sacredSwitch.thumbTintList = ColorStateList.valueOf(theme.accent)
        sacredSwitch.trackTintList = ColorStateList.valueOf(hairline(theme.accent))
        content.addView(sacredSwitch, matchWrap(top = 10))

        addSectionTitle(content, "Day mode rule")
        val modeRow = LinearLayout(this)
        modeRow.orientation = LinearLayout.HORIZONTAL
        modeRuleButton = actionButton("Choose rule", false)
        modeRuleButton.setOnClickListener(
            {
                showModeRulePicker()
            },
        )
        modeRow.addView(modeRuleButton, LinearLayout.LayoutParams(0, dp(42), 1f))
        modePickerButton = actionButton("Choose mode", false)
        modePickerButton.setOnClickListener(
            {
                showModePicker()
            },
        )
        val modeParams = LinearLayout.LayoutParams(0, dp(42), 1f)
        modeParams.marginStart = dp(8)
        modeRow.addView(modePickerButton, modeParams)
        content.addView(modeRow, matchWrap(top = 8))
        modeSummary = TextView(this)
        modeSummary.textSize = 11f
        modeSummary.setTextColor(theme.mutedText)
        content.addView(modeSummary, matchWrap(top = 4))
        renderModeSummary()

        addSectionTitle(content, "Sub-tasks")
        subtaskInput = EditText(this)
        subtaskInput.hint = "Add a sub-task"
        styleEditText(subtaskInput)
        val subtaskAddRow = LinearLayout(this)
        subtaskAddRow.orientation = LinearLayout.HORIZONTAL
        subtaskAddRow.gravity = Gravity.CENTER_VERTICAL
        subtaskAddRow.addView(
            subtaskInput,
            LinearLayout.LayoutParams(0, dp(48), 1f),
        )
        val addSubtaskButton = actionButton("+", true)
        addSubtaskButton.contentDescription = "Add sub-task"
        addSubtaskButton.setOnClickListener(
            {
                addSubtask()
            },
        )
        val addSubtaskParams = LinearLayout.LayoutParams(dp(48), dp(44))
        addSubtaskParams.marginStart = dp(8)
        subtaskAddRow.addView(addSubtaskButton, addSubtaskParams)
        content.addView(subtaskAddRow, matchWrap(top = 8))
        subtasksList = LinearLayout(this)
        subtasksList.orientation = LinearLayout.VERTICAL
        content.addView(subtasksList, matchWrap(top = 6))
        renderSubtasks()

        scroll.addView(
            content,
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        val scrollParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f,
        )
        scrollParams.topMargin = dp(8)
        root.addView(scroll, scrollParams)

        val actions = LinearLayout(this)
        actions.orientation = LinearLayout.HORIZONTAL
        if (isEditing)
        {
            val deleteButton = actionButton("Delete", false)
            deleteButton.setTextColor(theme.mutedText)
            deleteButton.setOnClickListener(
                {
                    confirmDelete()
                },
            )
            actions.addView(deleteButton, LinearLayout.LayoutParams(0, dp(46), 1f))
        }
        val saveButton = actionButton("Save", true)
        saveButton.setOnClickListener(
            {
                saveTask()
            },
        )
        val saveParams = LinearLayout.LayoutParams(0, dp(46), 1f)
        if (isEditing)
        {
            saveParams.marginStart = dp(8)
        }
        actions.addView(saveButton, saveParams)
        root.addView(actions, matchWrap(top = 10))

        setContentView(root)
        ViewCompat.requestApplyInsets(root)
    }

    private fun addEditField(parent: LinearLayout, label: String, hint: String): EditText
    {
        addSectionTitle(parent, label)
        val editor = EditText(this)
        editor.hint = hint
        editor.setSingleLine(true)
        styleEditText(editor)
        parent.addView(editor, matchWrap(top = 5))
        return editor
    }

    private fun styleEditText(editor: EditText)
    {
        editor.setTextColor(theme.text)
        editor.setHintTextColor(theme.mutedText)
        editor.textSize = 14f
        editor.setPadding(dp(12), dp(10), dp(12), dp(10))
        editor.background = roundedBackground(theme.surface, 12)
        editor.backgroundTintList = ColorStateList.valueOf(theme.surface)
    }

    private fun addSectionTitle(parent: LinearLayout, text: String)
    {
        val title = TextView(this)
        title.text = text
        title.textSize = 13f
        title.setTextColor(theme.text)
        title.setTypeface(title.typeface, Typeface.BOLD)
        parent.addView(title, matchWrap(top = 14))
    }

    private fun renderSelectedSymbol()
    {
        symbolBadge.setImageBitmap(
            WidgetIconRenderer.symbolBadgeBitmap(
                this,
                selectedSymbolKey,
                theme,
                completed = false,
                sizeDp = 38,
                iconDp = 20,
            ),
        )
        val symbol = SymbolCatalog.byKey(selectedSymbolKey)
        symbolLabel.text = symbol?.label ?: builtInSymbolLabel(selectedSymbolKey)
    }

    private fun showSymbolPicker()
    {
        val options = LinkedHashMap<String, String>()
        for (category in SymbolCategory.values())
        {
            for (symbol in SymbolCatalog.byCategory(category))
            {
                options[symbol.key] = "${symbol.label} · ${category.name.lowercase(Locale.ROOT)}"
            }
        }
        val builtIns = listOf(
            "lotus",
            "diya",
            "tulsi",
            "runner",
            "temple",
            "laptop",
            "dumbbell",
            "book",
            "trophy",
            "terminal",
            "journal",
            "game",
            "spark",
        )
        for (key in builtIns)
        {
            options.putIfAbsent(key, builtInSymbolLabel(key))
        }
        val keys = options.keys.toList()
        val labels = options.values.toTypedArray()
        val currentIndex = keys.indexOf(selectedSymbolKey).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle("Choose a symbol")
            .setSingleChoiceItems(
                labels,
                currentIndex,
                {
                    dialog,
                    which ->
                    selectedSymbolKey = keys[which]
                    renderSelectedSymbol()
                    dialog.dismiss()
                },
            )
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun builtInSymbolLabel(key: String): String
    {
        return key.replace('_', ' ').split(' ').joinToString(" ")
        {
            word ->
            word.replaceFirstChar(
                {
                    character ->
                    character.uppercase()
                },
            )
        }
    }

    private fun renderWeekdayChips()
    {
        weekdayChips.removeAllViews()
        val labels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        for (day in 1..7)
        {
            val button = actionButton(labels[day - 1], selectedDays.contains(day))
            button.setOnClickListener(
                {
                    if (!selectedDays.add(day))
                    {
                        selectedDays.remove(day)
                    }
                    if (selectedDays.isEmpty())
                    {
                        selectedDays.addAll(1..7)
                    }
                    renderWeekdayChips()
                },
            )
            val params = LinearLayout.LayoutParams(dp(48), dp(36))
            if (day > 1)
            {
                params.marginStart = dp(6)
            }
            weekdayChips.addView(button, params)
        }
    }

    private fun showModeRulePicker()
    {
        val rules = TaskModeRule.values()
        val labels = arrayOf("Always", "Only when mode is on", "Hide when mode is on")
        AlertDialog.Builder(this)
            .setTitle("Day mode rule")
            .setItems(
                labels,
                {
                    _,
                    which ->
                    val rule = rules[which]
                    if (rule != TaskModeRule.ALWAYS && template.modes.isEmpty())
                    {
                        Toast.makeText(this, "Add a mode before using a mode rule", Toast.LENGTH_SHORT)
                            .show()
                        return@setItems
                    }
                    selectedModeRule = rule
                    if (rule == TaskModeRule.ALWAYS)
                    {
                        selectedModeId = null
                    }
                    else if (selectedModeId == null)
                    {
                        selectedModeId = template.modes.firstOrNull()?.id
                    }
                    renderModeSummary()
                },
            )
            .show()
    }

    private fun showModePicker()
    {
        if (template.modes.isEmpty())
        {
            Toast.makeText(this, "No day modes are available", Toast.LENGTH_SHORT).show()
            return
        }
        val modes = template.modes
        val labels = modes.map(ModeDefinition::label).toTypedArray()
        val currentIndex = modes.indexOfFirst(
            {
                mode -> mode.id == selectedModeId
            },
        ).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle("Choose a day mode")
            .setSingleChoiceItems(
                labels,
                currentIndex,
                {
                    dialog,
                    which ->
                    selectedModeId = modes[which].id
                    renderModeSummary()
                    dialog.dismiss()
                },
            )
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun renderModeSummary()
    {
        modeRuleButton.text = when (selectedModeRule)
        {
            TaskModeRule.ALWAYS -> "Always"
            TaskModeRule.ONLY_WHEN_ON -> "Only when on"
            TaskModeRule.HIDE_WHEN_ON -> "Hide when on"
        }
        modePickerButton.isEnabled = selectedModeRule != TaskModeRule.ALWAYS
        modePickerButton.alpha = if (modePickerButton.isEnabled) 1f else 0.55f
        val ruleLabel = when (selectedModeRule)
        {
            TaskModeRule.ALWAYS -> "Always included"
            TaskModeRule.ONLY_WHEN_ON -> "Only when selected mode is on"
            TaskModeRule.HIDE_WHEN_ON -> "Hidden when selected mode is on"
        }
        val mode = template.modes.firstOrNull(
            {
                item -> item.id == selectedModeId
            },
        )
        modePickerButton.text = mode?.label ?: "Choose mode"
        val modeLabel = if (selectedModeRule == TaskModeRule.ALWAYS)
        {
            ""
        }
        else
        {
            mode?.label ?: "Choose a mode"
        }
        modeSummary.text = if (modeLabel.isEmpty()) ruleLabel else "$ruleLabel · $modeLabel"
    }

    private fun addSubtask()
    {
        val title = InputSanitizer.sanitizeTitle(subtaskInput.text.toString())
        if (title == null)
        {
            Toast.makeText(this, "Enter a sub-task title", Toast.LENGTH_SHORT).show()
            return
        }
        val timestamp = System.currentTimeMillis()
        var id = "sub_$timestamp"
        var suffix = 1
        while (
            subtasks.any(
                {
                    item -> item.id == id
                },
            )
        )
        {
            id = "sub_${timestamp}_$suffix"
            suffix += 1
        }
        subtasks.add(TemplateSubTask(id, title))
        subtaskInput.text.clear()
        renderSubtasks()
    }

    private fun renderSubtasks()
    {
        subtasksList.removeAllViews()
        for (index in subtasks.indices)
        {
            val subtask = subtasks[index]
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            val title = TextView(this)
            title.text = subtask.title
            title.textSize = 12f
            title.setTextColor(theme.text)
            title.maxLines = 2
            val titleParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            row.addView(title, titleParams)
            val up = smallSubtaskButton("↑", "Move sub-task up")
            up.isEnabled = index > 0
            up.alpha = if (up.isEnabled) 1f else 0.45f
            up.setOnClickListener(
                {
                    swapSubtasks(index, index - 1)
                },
            )
            row.addView(up, LinearLayout.LayoutParams(dp(38), dp(34)))
            val down = smallSubtaskButton("↓", "Move sub-task down")
            down.isEnabled = index < subtasks.lastIndex
            down.alpha = if (down.isEnabled) 1f else 0.45f
            down.setOnClickListener(
                {
                    swapSubtasks(index, index + 1)
                },
            )
            val downParams = LinearLayout.LayoutParams(dp(38), dp(34))
            downParams.marginStart = dp(4)
            row.addView(down, downParams)
            val remove = smallSubtaskButton("×", "Remove sub-task")
            remove.setTextColor(theme.mutedText)
            remove.setOnClickListener(
                {
                    subtasks.removeAt(index)
                    renderSubtasks()
                },
            )
            val removeParams = LinearLayout.LayoutParams(dp(38), dp(34))
            removeParams.marginStart = dp(4)
            row.addView(remove, removeParams)
            val card = MaterialCardView(this)
            card.radius = dp(12).toFloat()
            card.cardElevation = 0f
            card.strokeWidth = dp(1)
            card.setCardBackgroundColor(theme.surface)
            card.setStrokeColor(ColorStateList.valueOf(hairline(theme.mutedText)))
            row.setPadding(dp(8), dp(5), dp(8), dp(5))
            card.addView(
                row,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ),
            )
            subtasksList.addView(card, matchWrap(top = if (index == 0) 0 else 6))
        }
    }

    private fun smallSubtaskButton(label: String, description: String): MaterialButton
    {
        val button = actionButton(label, false)
        button.textSize = 12f
        button.contentDescription = description
        return button
    }

    private fun swapSubtasks(from: Int, to: Int)
    {
        if (to !in subtasks.indices)
        {
            return
        }
        val moved = subtasks[from]
        subtasks[from] = subtasks[to]
        subtasks[to] = moved
        renderSubtasks()
    }

    private fun saveTask()
    {
        val title = InputSanitizer.sanitizeTitle(taskTitle.text.toString())
        if (title == null)
        {
            taskTitle.error = "Enter a task title"
            return
        }
        val subtitle = taskSubtitle.text.toString().trim().uppercase(Locale.ROOT)
        val timeLabel = InputSanitizer.sanitizeTitle(taskTime.text.toString()).orEmpty()
        if (selectedModeRule != TaskModeRule.ALWAYS &&
            template.modes.none(
                {
                    mode -> mode.id == selectedModeId
                },
            )
        )
        {
            Toast.makeText(this, "Choose a mode for this rule", Toast.LENGTH_SHORT).show()
            return
        }
        val existing = editingTask
        val taskId = existing?.id ?: createTaskId()
        val task = TemplateTask(
            id = taskId,
            title = title,
            subtitle = subtitle,
            timeLabel = timeLabel,
            symbolKey = selectedSymbolKey,
            daysOfWeek = selectedDays,
            sacred = sacredSwitch.isChecked,
            modeRule = selectedModeRule,
            modeId = if (selectedModeRule == TaskModeRule.ALWAYS) null else selectedModeId,
            subs = subtasks,
            detail = existing?.detail.orEmpty(),
        )
        val tasks = template.tasks.toMutableList()
        if (isEditing && editingIndex in tasks.indices)
        {
            tasks[editingIndex] = task
        }
        else
        {
            tasks.add(task)
        }
        RoutineTemplateStore(
            SharedPrefsKeyValueStore(this, SchemaKeys.PREFS_NAME),
        ).saveTemplate(template.copy(tasks = tasks))
        setResult(Activity.RESULT_OK)
        finish()
    }

    private fun createTaskId(): String
    {
        val existingIds = template.tasks.map(TemplateTask::id).toSet()
        val timestamp = System.currentTimeMillis()
        var candidate = "t_$timestamp"
        var suffix = 1
        while (candidate in existingIds)
        {
            candidate = "t_${timestamp}_$suffix"
            suffix += 1
        }
        return candidate
    }

    private fun confirmDelete()
    {
        val task = editingTask ?: return
        AlertDialog.Builder(this)
            .setTitle("Remove ${task.title}?")
            .setMessage("This task will be removed from your routine template.")
            .setPositiveButton(
                "Remove",
                {
                    _: DialogInterface,
                    _: Int ->
                    val tasks = template.tasks.toMutableList()
                    if (editingIndex in tasks.indices)
                    {
                        tasks.removeAt(editingIndex)
                    }
                    else
                    {
                        val taskIndex = tasks.indexOf(task)
                        if (taskIndex >= 0)
                        {
                            tasks.removeAt(taskIndex)
                        }
                    }
                    RoutineTemplateStore(
                        SharedPrefsKeyValueStore(this, SchemaKeys.PREFS_NAME),
                    ).saveTemplate(template.copy(tasks = tasks))
                    setResult(Activity.RESULT_OK)
                    finish()
                },
            )
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun actionButton(label: String, primary: Boolean): MaterialButton
    {
        val button = MaterialButton(this)
        button.text = label
        button.isAllCaps = false
        button.cornerRadius = dp(14)
        button.minHeight = dp(38)
        button.insetTop = 0
        button.insetBottom = 0
        button.textSize = 12f
        button.backgroundTintList = ColorStateList.valueOf(
            if (primary) theme.accent else theme.surface,
        )
        button.setTextColor(
            if (primary) contrastColor(theme.accent) else theme.accent,
        )
        button.strokeWidth = dp(1)
        button.setStrokeColor(
            ColorStateList.valueOf(
                if (primary) theme.accent else hairline(theme.mutedText),
            ),
        )
        return button
    }

    private fun roundedBackground(color: Int, radiusDp: Int): GradientDrawable
    {
        val background = GradientDrawable()
        background.shape = GradientDrawable.RECTANGLE
        background.cornerRadius = dp(radiusDp).toFloat()
        background.setColor(color)
        return background
    }

    private fun hairline(color: Int): Int
    {
        return Color.argb(74, Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun contrastColor(color: Int): Int
    {
        return if (androidx.core.graphics.ColorUtils.calculateLuminance(color) > 0.62)
        {
            Color.rgb(17, 24, 39)
        }
        else
        {
            Color.WHITE
        }
    }

    private fun matchWrap(top: Int = 0): LinearLayout.LayoutParams
    {
        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        if (top > 0)
        {
            params.topMargin = dp(top)
        }
        return params
    }

    private fun dp(value: Int): Int
    {
        return (value * resources.displayMetrics.density).toInt()
    }

    companion object
    {
        const val EXTRA_TASK_ID = "task_id"
        const val EXTRA_TASK_INDEX = "task_index"
        const val EXTRA_THEME_JSON = "theme_json"
    }
}
