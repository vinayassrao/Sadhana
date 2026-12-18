package com.vinay.routine.weekly_routine_widget

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.DialogInterface
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.content.res.Resources
import android.text.TextUtils
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.SwitchCompat
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.slider.Slider
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.time.LocalDateTime
import java.util.Locale
import kotlin.math.roundToInt

private data class ThemeCardBinding(
    val card: MaterialCardView,
    val palette: ThemePalette,
    val check: TextView,
)

private data class AccentSwatchBinding(
    val palette: ThemePalette,
    val ring: FrameLayout,
    val check: TextView,
)

private enum class ThemeFilter(val label: String)
{
    ALL("All"),
    DARK("Dark"),
    LIGHT("Light"),
}

private enum class StudioTab
{
    APPEARANCE,
    ROUTINE,
}

class MainActivity : AppCompatActivity()
{
    private lateinit var studioRoot: LinearLayout
    private lateinit var appearanceScroll: ScrollView
    private lateinit var routineScroll: ScrollView
    private lateinit var routineContent: LinearLayout
    private lateinit var routineTaskList: LinearLayout
    private lateinit var appearanceTabButton: MaterialButton
    private lateinit var routineTabButton: MaterialButton
    private lateinit var routineAddButton: MaterialButton
    private lateinit var routineResetButton: MaterialButton
    private lateinit var preview: WidgetPreviewView
    private lateinit var scrimSlider: Slider
    private lateinit var blurSlider: Slider
    private lateinit var scrimValue: TextView
    private lateinit var blurValue: TextView
    private lateinit var saveButton: MaterialButton
    private lateinit var notesFileButton: MaterialButton
    private lateinit var motivationEnabledSwitch: SwitchCompat
    private lateinit var motivationCountSubtitle: TextView
    private lateinit var galleryButton: MaterialButton
    private lateinit var removeButton: MaterialButton
    private lateinit var accentNameView: TextView
    private lateinit var themeGrid: LinearLayout
    private lateinit var logoBadge: FrameLayout
    private lateinit var motivationSettings: MotivationNoteSettings
    private lateinit var routineTemplate: RoutineTemplate
    private var theme = WidgetTheme.initial()
    private var selectedThemeFilter = ThemeFilter.ALL
    private var activeStudioTab = StudioTab.APPEARANCE
    private var selectedRoutineWeekday: Int? = null
    private lateinit var savedTheme: WidgetTheme
    private val draftPhotoFiles = linkedSetOf<String>()
    private val sectionCards = mutableListOf<MaterialCardView>()
    private val primaryTextViews = mutableListOf<TextView>()
    private val mutedTextViews = mutableListOf<TextView>()
    private val accentTextViews = mutableListOf<TextView>()
    private val themeCards = linkedMapOf<String, ThemeCardBinding>()
    private val themeFilterButtons = linkedMapOf<ThemeFilter, MaterialButton>()
    private val accentSwatches = linkedMapOf<Int, AccentSwatchBinding>()
    private val routineWeekdayButtons = linkedMapOf<Int?, MaterialButton>()
    private val accentPalettes = listOf(
        "solar_ember",
        "sacred_kumkum",
        "sandstone_temple",
        "crimson_velvet",
        "sakura_silk",
        "aurora_lotus",
        "electric_iris",
        "glacier_sky",
        "midnight_ocean",
        "jade_sanctuary",
        "cyber_moss",
    ).map(ThemeCatalog::paletteFor)

    private val photoPicker = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    )
    {
        uri ->
        if (uri != null)
        {
            try
            {
                val importedTheme = importGalleryPhoto(uri)
                draftPhotoFiles.addAll(
                    listOfNotNull(importedTheme.photoPath, importedTheme.widgetPhotoPath),
                )
                theme = importedTheme
                renderStudio()
            }
            catch (error: IOException)
            {
                Toast.makeText(this, error.message ?: "Photo could not be imported", Toast.LENGTH_LONG)
                    .show()
            }
            catch (error: SecurityException)
            {
                Toast.makeText(this, error.message ?: "Photo access was denied", Toast.LENGTH_LONG)
                    .show()
            }
        }
    }

    private val taskEditorLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    )
    {
        result ->
        if (result.resultCode == Activity.RESULT_OK)
        {
            reloadRoutineTemplateAndRefresh()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        )
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID)
        {
            setResult(
                Activity.RESULT_OK,
                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId),
            )
            RoutineWidgetProvider.refreshAll(this)
        }
        savedTheme = WidgetTheme.read(
            SharedPrefsKeyValueStore(this, SchemaKeys.PREFS_NAME)
                .readString(SchemaKeys.KEY_THEME),
        )
        motivationSettings = try
        {
            MotivationNoteStore(
                SharedPrefsKeyValueStore(this, SchemaKeys.PREFS_NAME),
                filesDir,
            ).readSettings()
        }
        catch (error: IOException)
        {
            Toast.makeText(
                this,
                "Could not read ${MotivationNoteStore.NOTES_FILE_NAME}: ${error.message}",
                Toast.LENGTH_LONG,
            ).show()
            MotivationNoteSettings(false, "", "")
        }
        theme = savedInstanceState?.getString(DRAFT_THEME_STATE)
            ?.let(
                {
                    WidgetTheme.read(it)
                },
            ) ?: savedTheme
        draftPhotoFiles.addAll(
            savedInstanceState?.getStringArrayList(DRAFT_PHOTO_FILES_STATE).orEmpty(),
        )
        buildStudio()
        renderStudio()
    }

    override fun onSaveInstanceState(outState: Bundle)
    {
        super.onSaveInstanceState(outState)
        outState.putString(DRAFT_THEME_STATE, theme.toJson())
        outState.putStringArrayList(DRAFT_PHOTO_FILES_STATE, ArrayList(draftPhotoFiles))
    }

    override fun onResume()
    {
        super.onResume()
        if (this::motivationEnabledSwitch.isInitialized)
        {
            try
            {
                motivationSettings = MotivationNoteStore(
                    SharedPrefsKeyValueStore(this, SchemaKeys.PREFS_NAME),
                    filesDir,
                ).readSettings()
                motivationEnabledSwitch.setOnCheckedChangeListener(null)
                motivationEnabledSwitch.isChecked = motivationSettings.enabled
                bindMotivationEnabledSwitch()
                updateMotivationCount()
                refreshMotivationPreview()
            }
            catch (error: IOException)
            {
                Toast.makeText(
                    this,
                    "Could not read ${MotivationNoteStore.NOTES_FILE_NAME}: ${error.message}",
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    override fun onDestroy()
    {
        if (isFinishing)
        {
            discardDraftPhotos()
        }
        super.onDestroy()
    }

    private fun buildStudio()
    {
        studioRoot = LinearLayout(this)
        studioRoot.orientation = LinearLayout.VERTICAL
        studioRoot.clipToPadding = false
        ViewCompat.setOnApplyWindowInsetsListener(
            studioRoot,
            {
                view,
                insets ->
                val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                view.setPadding(
                    dp(20) + systemBars.left,
                    dp(8) + systemBars.top,
                    dp(20) + systemBars.right,
                    dp(12) + systemBars.bottom,
                )
                insets
            },
        )

        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        logoBadge = FrameLayout(this)
        logoBadge.background = logoBadgeBackground()
        val logo = ImageView(this)
        logo.setImageResource(R.drawable.ic_logo_lotus_bindu)
        logo.scaleType = ImageView.ScaleType.FIT_CENTER
        logo.setPadding(dp(5), dp(5), dp(5), dp(5))
        logoBadge.addView(
            logo,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        val logoParams = LinearLayout.LayoutParams(dp(40), dp(40))
        logoParams.marginEnd = dp(10)
        header.addView(logoBadge, logoParams)

        val titleColumn = LinearLayout(this)
        titleColumn.orientation = LinearLayout.VERTICAL
        val title = primaryLabel("Sadhana Studio", 18f, true)
        title.typeface = wordmarkTypeface()
        title.maxLines = 1
        title.ellipsize = TextUtils.TruncateAt.END
        val subtitle = mutedLabel("Customize your full-screen home widget", 11f)
        subtitle.maxLines = 2
        subtitle.ellipsize = TextUtils.TruncateAt.END
        subtitle.setLineSpacing(dp(2).toFloat(), 1f)
        titleColumn.addView(title, matchWrap())
        titleColumn.addView(subtitle, matchWrap(top = 4))
        titleColumn.setPadding(0, 0, 0, dp(2))
        val titleColumnParams = LinearLayout.LayoutParams(
            0,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            1f,
        )
        titleColumnParams.marginEnd = dp(8)
        header.addView(titleColumn, titleColumnParams)

        saveButton = MaterialButton(this)
        saveButton.text = "Save"
        styleButton(saveButton)
        saveButton.setOnClickListener(
            {
                saveDraft()
            },
        )
        header.addView(saveButton, LinearLayout.LayoutParams(dp(82), dp(42)))
        studioRoot.addView(header, matchWrap())

        val tabs = LinearLayout(this)
        tabs.orientation = LinearLayout.HORIZONTAL
        tabs.setPadding(dp(4), dp(4), dp(4), dp(4))
        tabs.background = roundedBackground(theme.surface, 18)
        appearanceTabButton = MaterialButton(this)
        appearanceTabButton.text = "Appearance"
        styleButton(appearanceTabButton)
        appearanceTabButton.setOnClickListener(
            {
                activeStudioTab = StudioTab.APPEARANCE
                renderStudioTabs()
            },
        )
        routineTabButton = MaterialButton(this)
        routineTabButton.text = "Routine"
        styleButton(routineTabButton)
        routineTabButton.setOnClickListener(
            {
                activeStudioTab = StudioTab.ROUTINE
                renderStudioTabs()
            },
        )
        tabs.addView(
            appearanceTabButton,
            LinearLayout.LayoutParams(0, dp(40), 1f),
        )
        val routineTabParams = LinearLayout.LayoutParams(0, dp(40), 1f)
        routineTabParams.marginStart = dp(4)
        tabs.addView(routineTabButton, routineTabParams)
        studioRoot.addView(tabs, matchWrap(top = 12))

        appearanceScroll = ScrollView(this)
        appearanceScroll.clipToPadding = false
        appearanceScroll.isFillViewport = false
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL

        buildPreviewSection(content)
        buildAccentSection(content)
        buildThemeSection(content)
        buildPhotoControlsSection(content)
        buildMotivationSection(content)

        appearanceScroll.addView(
            content,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )
        routineScroll = ScrollView(this)
        routineScroll.clipToPadding = false
        routineScroll.isFillViewport = false
        routineContent = LinearLayout(this)
        routineContent.orientation = LinearLayout.VERTICAL
        routineTemplate = RoutineTemplateStore(
            SharedPrefsKeyValueStore(this, SchemaKeys.PREFS_NAME),
        ).loadTemplate()
        buildRoutineSection(routineContent)
        routineScroll.addView(
            routineContent,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )
        studioRoot.addView(
            appearanceScroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f,
            ),
        )
        studioRoot.addView(
            routineScroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f,
            ),
        )
        setContentView(studioRoot)
        ViewCompat.requestApplyInsets(studioRoot)
    }

    private fun buildRoutineSection(content: LinearLayout)
    {
        val actionRow = LinearLayout(this)
        actionRow.orientation = LinearLayout.HORIZONTAL
        routineAddButton = MaterialButton(this)
        routineAddButton.text = "+ Add Task"
        styleButton(routineAddButton)
        routineAddButton.setOnClickListener(
            {
                openTaskEditor(null, -1)
            },
        )
        actionRow.addView(routineAddButton, LinearLayout.LayoutParams(0, dp(44), 1f))
        routineResetButton = MaterialButton(this)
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
        content.addView(actionRow, matchWrap(top = 14))

        val weekdayScroll = HorizontalScrollView(this)
        weekdayScroll.isHorizontalScrollBarEnabled = false
        val weekdayRow = LinearLayout(this)
        weekdayRow.orientation = LinearLayout.HORIZONTAL
        val weekdays = listOf(
            null to "All",
            1 to "Mon",
            2 to "Tue",
            3 to "Wed",
            4 to "Thu",
            5 to "Fri",
            6 to "Sat",
            7 to "Sun",
        )
        for ((day, label) in weekdays)
        {
            val button = MaterialButton(this)
            button.text = label
            button.isAllCaps = false
            button.cornerRadius = dp(16)
            button.minHeight = dp(36)
            button.insetTop = 0
            button.insetBottom = 0
            button.textSize = 12f
            button.setOnClickListener(
                {
                    selectedRoutineWeekday = day
                    renderRoutineWeekdayButtons()
                    renderRoutineTasks()
                },
            )
            val buttonParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                dp(36),
            )
            if (weekdayRow.childCount > 0)
            {
                buttonParams.marginStart = dp(6)
            }
            weekdayRow.addView(button, buttonParams)
            routineWeekdayButtons[day] = button
        }
        weekdayScroll.addView(
            weekdayRow,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        content.addView(weekdayScroll, matchWrap(top = 12))
        routineTaskList = LinearLayout(this)
        routineTaskList.orientation = LinearLayout.VERTICAL
        content.addView(routineTaskList, matchWrap(top = 10))
        renderRoutineWeekdayButtons()
        renderRoutineTasks()
    }

    private fun renderStudioTabs()
    {
        val activeAccentText = contrastColor(theme.accent)
        val appearanceSelected = activeStudioTab == StudioTab.APPEARANCE
        val routineSelected = activeStudioTab == StudioTab.ROUTINE
        appearanceTabButton.backgroundTintList = ColorStateList.valueOf(
            if (appearanceSelected) theme.accent else theme.surface,
        )
        appearanceTabButton.setTextColor(
            if (appearanceSelected) activeAccentText else theme.mutedText,
        )
        appearanceTabButton.strokeWidth = dp(1)
        appearanceTabButton.setStrokeColor(
            ColorStateList.valueOf(
                if (appearanceSelected) theme.accent else hairline(theme.mutedText),
            ),
        )
        routineTabButton.backgroundTintList = ColorStateList.valueOf(
            if (routineSelected) theme.accent else theme.surface,
        )
        routineTabButton.setTextColor(
            if (routineSelected) activeAccentText else theme.mutedText,
        )
        routineTabButton.strokeWidth = dp(1)
        routineTabButton.setStrokeColor(
            ColorStateList.valueOf(
                if (routineSelected) theme.accent else hairline(theme.mutedText),
            ),
        )
        (appearanceTabButton.parent as? View)?.background = roundedBackground(theme.surface, 18)
        appearanceScroll.visibility = if (appearanceSelected) View.VISIBLE else View.GONE
        routineScroll.visibility = if (routineSelected) View.VISIBLE else View.GONE
        saveButton.visibility = if (appearanceSelected) View.VISIBLE else View.GONE

        routineAddButton.backgroundTintList = ColorStateList.valueOf(theme.accent)
        routineAddButton.setTextColor(activeAccentText)
        routineResetButton.backgroundTintList = ColorStateList.valueOf(theme.surface)
        routineResetButton.setTextColor(theme.accent)
        routineResetButton.strokeWidth = dp(1)
        routineResetButton.setStrokeColor(ColorStateList.valueOf(hairline(theme.mutedText)))
    }

    private fun renderRoutineWeekdayButtons()
    {
        routineWeekdayButtons.forEach(
            {
                (day, button) ->
                val selected = day == selectedRoutineWeekday
                button.backgroundTintList = ColorStateList.valueOf(
                    if (selected) theme.accent else theme.surface,
                )
                button.setTextColor(
                    if (selected) contrastColor(theme.accent) else theme.mutedText,
                )
                button.strokeWidth = dp(1)
                button.setStrokeColor(
                    ColorStateList.valueOf(
                        if (selected) theme.accent else hairline(theme.mutedText),
                    ),
                )
            },
        )
    }

    private fun renderRoutineTasks()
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
                matchWrap(top = if (routineTaskList.childCount == 0) 0 else 8),
            )
        }
        if (routineTaskList.childCount == 0)
        {
            val empty = routineTextLabel("No tasks for this day", 13f, false, theme.mutedText)
            empty.setPadding(dp(8), dp(12), dp(8), dp(12))
            routineTaskList.addView(empty, matchWrap())
        }
    }

    private fun routineTaskCard(task: TemplateTask, index: Int): MaterialCardView
    {
        val card = MaterialCardView(this)
        card.radius = dp(18).toFloat()
        card.cardElevation = 0f
        card.strokeWidth = dp(1)
        card.setCardBackgroundColor(theme.surface)
        card.setStrokeColor(ColorStateList.valueOf(hairline(theme.mutedText)))

        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(12), dp(11), dp(12), dp(10))

        val titleRow = LinearLayout(this)
        titleRow.orientation = LinearLayout.HORIZONTAL
        titleRow.gravity = Gravity.CENTER_VERTICAL
        val badge = ImageView(this)
        badge.setImageBitmap(
            WidgetIconRenderer.symbolBadgeBitmap(
                this,
                task.symbolKey,
                theme,
                completed = false,
                sizeDp = 38,
                iconDp = 20,
            ),
        )
        titleRow.addView(badge, LinearLayout.LayoutParams(dp(42), dp(42)))

        val titleColumn = LinearLayout(this)
        titleColumn.orientation = LinearLayout.VERTICAL
        val title = routineTextLabel(task.title, 14f, true, theme.text)
        title.maxLines = 2
        title.ellipsize = TextUtils.TruncateAt.END
        titleColumn.addView(title, matchWrap())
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
            matchWrap(top = 2),
        )
        titleColumn.addView(
            routineTextLabel(weekdaySummary(task.daysOfWeek), 10f, false, theme.mutedText),
            matchWrap(top = 2),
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
            val modeBadge = TextView(this)
            modeBadge.text = "$ruleLabel ${mode?.label ?: task.modeId.orEmpty()}"
            modeBadge.textSize = 9f
            modeBadge.setTypeface(modeBadge.typeface, Typeface.BOLD)
            modeBadge.setTextColor(theme.accent)
            modeBadge.background = roundedBackground(
                Color.argb(
                    24,
                    Color.red(theme.accent),
                    Color.green(theme.accent),
                    Color.blue(theme.accent),
                ),
                8,
            )
            modeBadge.setPadding(dp(7), dp(3), dp(7), dp(3))
            titleColumn.addView(modeBadge, matchWrap(top = 5))
        }
        val titleParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        titleParams.marginStart = dp(9)
        titleRow.addView(titleColumn, titleParams)
        body.addView(titleRow, matchWrap())

        val actions = LinearLayout(this)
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
        body.addView(actions, matchWrap(top = 8))
        card.addView(
            body,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )
        card.setOnClickListener(
            {
                openTaskEditor(task.id, index)
            },
        )
        return card
    }

    private fun routineActionButton(label: String, description: String): MaterialButton
    {
        val button = MaterialButton(this)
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
        button.setStrokeColor(ColorStateList.valueOf(hairline(theme.mutedText)))
        return button
    }

    private fun routineTextLabel(
        text: String,
        size: Float,
        bold: Boolean,
        color: Int,
    ): TextView
    {
        val view = TextView(this)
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

    private fun openTaskEditor(taskId: String?, index: Int)
    {
        val editorIntent = Intent(this, TaskEditorActivity::class.java)
        if (taskId != null)
        {
            editorIntent.putExtra(TaskEditorActivity.EXTRA_TASK_ID, taskId)
        }
        editorIntent.putExtra(TaskEditorActivity.EXTRA_TASK_INDEX, index)
        editorIntent.putExtra(TaskEditorActivity.EXTRA_THEME_JSON, theme.toJson())
        taskEditorLauncher.launch(editorIntent)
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
        saveRoutineTemplate(routineTemplate.copy(tasks = tasks))
    }

    private fun confirmDeleteRoutineTask(index: Int)
    {
        val task = routineTemplate.tasks[index]
        AlertDialog.Builder(this)
            .setTitle("Remove ${task.title}?")
            .setMessage("This task will be removed from your routine template.")
            .setPositiveButton(
                "Remove",
                {
                    _: DialogInterface,
                    _: Int ->
                    val tasks = routineTemplate.tasks.toMutableList()
                    tasks.removeAt(index)
                    saveRoutineTemplate(routineTemplate.copy(tasks = tasks))
                },
            )
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmResetTemplate()
    {
        AlertDialog.Builder(this)
            .setTitle("Reset routine?")
            .setMessage("Restore the default weekly routine template?")
            .setPositiveButton(
                "Reset",
                {
                    _: DialogInterface,
                    _: Int ->
                    val template = RoutineTemplateStore(
                        SharedPrefsKeyValueStore(this, SchemaKeys.PREFS_NAME),
                    ).resetToDefault()
                    refreshRoutineTemplate(template)
                },
            )
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun saveRoutineTemplate(template: RoutineTemplate)
    {
        RoutineTemplateStore(
            SharedPrefsKeyValueStore(this, SchemaKeys.PREFS_NAME),
        ).saveTemplate(template)
        refreshRoutineTemplate(template)
    }

    private fun reloadRoutineTemplateAndRefresh()
    {
        val template = RoutineTemplateStore(
            SharedPrefsKeyValueStore(this, SchemaKeys.PREFS_NAME),
        ).loadTemplate()
        refreshRoutineTemplate(template)
    }

    private fun refreshRoutineTemplate(template: RoutineTemplate)
    {
        routineTemplate = template
        RoutineRepository.create(this).syncPlansWithTemplate()
        renderStudio()
        RoutineWidgetProvider.refreshAll(this)
        RoutineWidgetProvider.rescheduleRemindersAsync(this)
    }

    private fun buildPreviewSection(content: LinearLayout)
    {
        val card = createSectionCard()
        val body = sectionBody(card)
        addSectionHeading(
            body,
            "Live widget preview",
            "A close look at the home-screen layout",
        )
        preview = WidgetPreviewView(this)
        body.addView(
            preview,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(460),
            ).applyMargin(top = 12),
        )
        content.addView(card, matchWrap(top = 16))
    }

    private fun buildThemeSection(content: LinearLayout)
    {
        val card = createSectionCard()
        val body = sectionBody(card)
        addSectionHeading(body, "Curated themes", "Choose a palette for your widget")
        val filterRow = LinearLayout(this)
        filterRow.orientation = LinearLayout.HORIZONTAL
        for (filter in ThemeFilter.values())
        {
            val button = MaterialButton(this)
            button.text = filter.label
            button.isAllCaps = false
            button.cornerRadius = dp(16)
            button.minHeight = dp(36)
            button.insetTop = 0
            button.insetBottom = 0
            button.textSize = 12f
            button.setOnClickListener(
                {
                    selectedThemeFilter = filter
                    renderThemeFilterButtons()
                    renderThemeGrid()
                },
            )
            val params = LinearLayout.LayoutParams(0, dp(36), 1f)
            if (filter != ThemeFilter.ALL)
            {
                params.marginStart = dp(8)
            }
            filterRow.addView(button, params)
            themeFilterButtons[filter] = button
        }
        body.addView(filterRow, matchWrap(top = 10))
        themeGrid = LinearLayout(this)
        themeGrid.orientation = LinearLayout.VERTICAL
        body.addView(themeGrid, matchWrap(top = 8))
        for (palette in ThemeCatalog.curatedThemes)
        {
            themeCard(palette)
        }
        renderThemeFilterButtons()
        renderThemeGrid()
        content.addView(card, matchWrap(top = 16))
    }

    private fun renderThemeGrid()
    {
        themeGrid.removeAllViews()
        val palettes = when (selectedThemeFilter)
        {
            ThemeFilter.ALL -> ThemeCatalog.curatedThemes
            ThemeFilter.DARK -> ThemeCatalog.curatedThemes.filter(
                {
                    palette -> palette.isDark
                },
            )
            ThemeFilter.LIGHT -> ThemeCatalog.curatedThemes.filter(
                {
                    palette -> !palette.isDark
                },
            )
        }
        var index = 0
        while (index < palettes.size)
        {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            val leftCard = themeCards.getValue(palettes[index].id).card
            (leftCard.parent as? ViewGroup)?.removeView(leftCard)
            row.addView(leftCard, themeCardParams(true))
            if (index + 1 < palettes.size)
            {
                val rightCard = themeCards.getValue(palettes[index + 1].id).card
                (rightCard.parent as? ViewGroup)?.removeView(rightCard)
                row.addView(
                    rightCard,
                    themeCardParams(false),
                )
            }
            else
            {
                row.addView(View(this), themeCardParams(false))
            }
            themeGrid.addView(row, matchWrap(top = if (index == 0) 0 else 8))
            index += 2
        }
    }

    private fun renderThemeFilterButtons()
    {
        themeFilterButtons.forEach(
            {
                (filter, button) ->
                val selected = filter == selectedThemeFilter
                button.backgroundTintList = ColorStateList.valueOf(
                    if (selected) theme.accent else theme.surface,
                )
                button.setTextColor(
                    if (selected) contrastColor(theme.accent) else theme.mutedText,
                )
                button.strokeWidth = dp(1)
                button.setStrokeColor(
                    ColorStateList.valueOf(
                        if (selected) theme.accent else hairline(theme.mutedText),
                    ),
                )
            },
        )
    }

    private fun buildAccentSection(content: LinearLayout)
    {
        val card = createSectionCard()
        val body = sectionBody(card)
        val heading = LinearLayout(this)
        heading.orientation = LinearLayout.HORIZONTAL
        heading.gravity = Gravity.CENTER_VERTICAL
        heading.addView(
            primaryLabel("Accent Color", 17f, true),
            LinearLayout.LayoutParams(0, dp(26), 1f),
        )
        accentNameView = accentLabel("", 12f, true)
        accentNameView.gravity = Gravity.END
        heading.addView(
            accentNameView,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(26)),
        )
        body.addView(heading, matchWrap())

        var paletteIndex = 0
        while (paletteIndex < accentPalettes.size)
        {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER
            val rowEnd = minOf(paletteIndex + 5, accentPalettes.size)
            for (index in paletteIndex until rowEnd)
            {
                val palette = accentPalettes[index]
                row.addView(
                    accentSwatch(palette),
                    LinearLayout.LayoutParams(0, dp(46), 1f),
                )
            }
            repeat(5 - (rowEnd - paletteIndex))
            {
                row.addView(View(this), LinearLayout.LayoutParams(0, dp(46), 1f))
            }
            body.addView(row, matchWrap(top = if (paletteIndex == 0) 8 else 2))
            paletteIndex += 5
        }
        content.addView(card, matchWrap(top = 16))
    }

    private fun accentSwatch(palette: ThemePalette): FrameLayout
    {
        val button = FrameLayout(this)
        button.isClickable = true
        button.isFocusable = true
        button.contentDescription = "Select ${palette.name} accent"

        val ring = FrameLayout(this)
        val swatch = View(this)
        swatch.background = circleBackground(palette.accent)
        ring.addView(
            swatch,
            FrameLayout.LayoutParams(dp(34), dp(34), Gravity.CENTER),
        )
        val check = TextView(this)
        check.text = "✓"
        check.textSize = 16f
        check.setTypeface(check.typeface, Typeface.BOLD)
        check.gravity = Gravity.CENTER
        check.visibility = View.GONE
        ring.addView(
            check,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        button.addView(
            ring,
            FrameLayout.LayoutParams(dp(42), dp(42), Gravity.CENTER),
        )
        accentSwatches[palette.accent] = AccentSwatchBinding(palette, ring, check)
        button.setOnClickListener(
            {
                theme = theme.withAccent(palette.accent)
                renderStudio()
            },
        )
        return button
    }

    private fun buildPhotoControlsSection(content: LinearLayout)
    {
        val card = createSectionCard()
        val body = sectionBody(card)
        addSectionHeading(body, "Photo & glass", "Tune contrast and background softness")

        val buttonRow = LinearLayout(this)
        buttonRow.orientation = LinearLayout.HORIZONTAL
        galleryButton = MaterialButton(this)
        galleryButton.text = "Gallery Photo"
        styleButton(galleryButton)
        galleryButton.setOnClickListener(
            {
                photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
        )
        buttonRow.addView(
            galleryButton,
            LinearLayout.LayoutParams(0, dp(46), 1f),
        )

        removeButton = MaterialButton(this)
        removeButton.text = "Remove"
        styleButton(removeButton)
        removeButton.strokeWidth = dp(1)
        removeButton.setOnClickListener(
            {
                removeGalleryPhoto()
            },
        )
        val removeParams = LinearLayout.LayoutParams(0, dp(46), 1f)
        removeParams.marginStart = dp(8)
        buttonRow.addView(removeButton, removeParams)
        body.addView(buttonRow, matchWrap(top = 14))

        val scrimRow = sliderHeading("Photo Scrim Contrast", "55%")
        scrimValue = scrimRow.second
        body.addView(scrimRow.first, matchWrap(top = 16))
        scrimSlider = slider(
            WidgetTheme.MIN_SCRIM_OPACITY * 100f,
            WidgetTheme.MAX_SCRIM_OPACITY * 100f,
            theme.scrimOpacity * 100f,
        )
        scrimSlider.addOnChangeListener(
            {
                _,
                value,
                fromUser ->
                if (fromUser)
                {
                    theme = theme.withScrimOpacity(value / 100f)
                    renderStudio()
                }
            },
        )
        body.addView(scrimSlider, matchWrap(top = 2))

        val blurRow = sliderHeading("Widget Glass Blur", "18px")
        blurValue = blurRow.second
        body.addView(blurRow.first, matchWrap(top = 8))
        blurSlider = slider(
            WidgetTheme.MIN_BLUR_RADIUS.toFloat(),
            WidgetTheme.MAX_BLUR_RADIUS.toFloat(),
            theme.blurRadius.toFloat(),
        )
        blurSlider.addOnChangeListener(
            {
                _,
                value,
                fromUser ->
                if (fromUser)
                {
                    theme = theme.withBlurRadius(value.toInt())
                    renderStudio()
                }
            },
        )
        body.addView(blurSlider, matchWrap(top = 2))
        content.addView(card, matchWrap(top = 16))
    }

    private fun buildMotivationSection(content: LinearLayout)
    {
        val card = createSectionCard()
        val body = sectionBody(card)
        addSectionHeading(body, "Notes", "Motivation text for your widget")

        motivationEnabledSwitch = SwitchCompat(this)
        motivationEnabledSwitch.text = "Show on widget"
        motivationEnabledSwitch.isChecked = motivationSettings.enabled
        motivationEnabledSwitch.setTextColor(theme.text)
        bindMotivationEnabledSwitch()
        motivationCountSubtitle = mutedLabel("", 11f)
        body.addView(motivationEnabledSwitch, matchWrap(top = 8))
        body.addView(
            motivationCountSubtitle,
            matchWrap(top = 1),
        )

        notesFileButton = MaterialButton(this)
        notesFileButton.text = "Open Notes File"
        styleButton(notesFileButton)
        notesFileButton.setOnClickListener(
            {
                startActivity(Intent(this, NotesEditorActivity::class.java))
            },
        )
        body.addView(notesFileButton, matchWrap(top = 8))
        updateMotivationCount()
        content.addView(card, matchWrap(top = 16))
    }

    private fun bindMotivationEnabledSwitch()
    {
        motivationEnabledSwitch.setOnCheckedChangeListener(
            {
                _,
                enabled ->
                MotivationNoteStore(
                    SharedPrefsKeyValueStore(this, SchemaKeys.PREFS_NAME),
                    filesDir,
                ).setEnabled(enabled)
                motivationSettings = motivationSettings.copy(enabled = enabled)
                refreshMotivationPreview()
                RoutineWidgetProvider.refreshAll(this)
            },
        )
    }

    private fun updateMotivationCount()
    {
        val noteCount = MotivationNoteStore.parseNotes(motivationSettings.notesRaw).size
        val noteLabel = if (noteCount == 1) "note" else "notes"
        motivationCountSubtitle.text =
            "$noteCount $noteLabel in ${MotivationNoteStore.NOTES_FILE_NAME}"
    }

    private fun currentMotivationSlide(): MotivationSlide?
    {
        if (!motivationSettings.enabled)
        {
            return null
        }
        return MotivationNoteStore.createCurrentSlide(
            MotivationNoteStore.parseNotes(motivationSettings.notesRaw),
            MotivationNoteStore.parseHeaders(motivationSettings.headersRaw),
            LocalDateTime.now(),
        )
    }

    private fun refreshMotivationPreview()
    {
        preview.update(
            theme,
            WidgetPhotoRenderer.render(theme),
            currentMotivationSlide(),
            routineTemplate.tasks,
        )
    }

    private fun createSectionCard(): MaterialCardView
    {
        val card = MaterialCardView(this)
        card.radius = dp(20).toFloat()
        card.cardElevation = 0f
        card.strokeWidth = dp(1)
        card.setCardBackgroundColor(theme.surface)
        card.setStrokeColor(ColorStateList.valueOf(hairline(theme.mutedText)))
        sectionCards.add(card)
        return card
    }

    private fun sectionBody(card: MaterialCardView): LinearLayout
    {
        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(16), dp(16), dp(16), dp(16))
        card.addView(
            body,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )
        return body
    }

    private fun addSectionHeading(parent: LinearLayout, title: String, subtitle: String)
    {
        parent.addView(primaryLabel(title, 17f, true), matchWrap())
        parent.addView(mutedLabel(subtitle, 12f), matchWrap(top = 3))
    }

    private fun themeCard(palette: ThemePalette): MaterialCardView
    {
        val card = MaterialCardView(this)
        card.radius = dp(18).toFloat()
        card.cardElevation = 0f
        card.strokeWidth = dp(1)
        card.setCardBackgroundColor(palette.surface)

        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(11), dp(9), dp(11), dp(9))

        val titleRow = LinearLayout(this)
        titleRow.orientation = LinearLayout.HORIZONTAL
        titleRow.gravity = Gravity.CENTER_VERTICAL
        val name = TextView(this)
        name.text = palette.name
        name.textSize = 12f
        name.setTextColor(palette.text)
        name.setTypeface(name.typeface, Typeface.BOLD)
        name.maxLines = 1
        name.ellipsize = TextUtils.TruncateAt.END
        titleRow.addView(name, LinearLayout.LayoutParams(0, dp(20), 1f))

        val check = TextView(this)
        check.text = "✓"
        check.textSize = 12f
        check.gravity = Gravity.CENTER
        check.visibility = View.GONE
        titleRow.addView(check, LinearLayout.LayoutParams(dp(21), dp(21)))
        body.addView(titleRow, matchWrap())

        val swatchBar = LinearLayout(this)
        swatchBar.orientation = LinearLayout.HORIZONTAL
        swatchBar.gravity = Gravity.CENTER_VERTICAL
        swatchBar.setPadding(dp(7), 0, dp(6), 0)
        swatchBar.background = roundedBackground(palette.background, 14)
        val dotColors = intArrayOf(
            palette.surface,
            palette.accent,
            palette.secondaryAccent,
        )
        for (color in dotColors)
        {
            val dot = View(this)
            dot.background = circleBackground(color)
            val dotParams = LinearLayout.LayoutParams(dp(11), dp(11))
            dotParams.marginEnd = dp(5)
            swatchBar.addView(dot, dotParams)
        }
        val toneBadge = TextView(this)
        toneBadge.text = if (palette.isDark) "DARK" else "LIGHT"
        toneBadge.textSize = 8f
        toneBadge.setTypeface(toneBadge.typeface, Typeface.BOLD)
        toneBadge.setTextColor(palette.text)
        toneBadge.gravity = Gravity.CENTER
        toneBadge.background = roundedBackground(palette.surface, 9)
        toneBadge.setPadding(dp(6), dp(2), dp(6), dp(2))
        val badgeParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            dp(17),
        )
        badgeParams.marginStart = dp(2)
        swatchBar.addView(toneBadge, badgeParams)
        body.addView(swatchBar, matchWrap(top = 7))
        card.addView(
            body,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        themeCards[palette.id] = ThemeCardBinding(card, palette, check)
        card.setOnClickListener(
            {
                theme = WidgetTheme(
                    themeId = palette.id,
                    palette = palette,
                    scrimOpacity = theme.scrimOpacity,
                    blurRadius = theme.blurRadius,
                )
                renderStudio()
            },
        )
        return card
    }

    private fun themeCardParams(leftColumn: Boolean): LinearLayout.LayoutParams
    {
        val params = LinearLayout.LayoutParams(0, dp(82), 1f)
        if (leftColumn)
        {
            params.marginEnd = dp(8)
        }
        return params
    }

    private fun sliderHeading(title: String, value: String): Pair<LinearLayout, TextView>
    {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.addView(primaryLabel(title, 13f, true), LinearLayout.LayoutParams(0, dp(22), 1f))
        val valueView = accentLabel(value, 12f, true)
        row.addView(valueView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            dp(22),
        ))
        return Pair(row, valueView)
    }

    private fun primaryLabel(text: String, size: Float, bold: Boolean): TextView
    {
        val view = TextView(this)
        view.text = text
        view.textSize = size
        if (bold)
        {
            view.setTypeface(view.typeface, Typeface.BOLD)
        }
        primaryTextViews.add(view)
        return view
    }

    private fun mutedLabel(text: String, size: Float): TextView
    {
        val view = TextView(this)
        view.text = text
        view.textSize = size
        mutedTextViews.add(view)
        return view
    }

    private fun accentLabel(text: String, size: Float, bold: Boolean): TextView
    {
        val view = TextView(this)
        view.text = text
        view.textSize = size
        if (bold)
        {
            view.setTypeface(view.typeface, Typeface.BOLD)
        }
        accentTextViews.add(view)
        return view
    }

    private fun styleButton(button: MaterialButton)
    {
        button.isAllCaps = false
        button.cornerRadius = dp(18)
        button.minHeight = dp(44)
        button.insetTop = 0
        button.insetBottom = 0
        button.textSize = 13f
    }

    private fun slider(from: Float, to: Float, value: Float): Slider
    {
        val slider = Slider(this)
        slider.valueFrom = from
        slider.valueTo = to
        slider.stepSize = 1f
        slider.value = value.coerceIn(from, to)
        return slider
    }

    private fun saveDraft()
    {
        SharedPrefsKeyValueStore(this, SchemaKeys.PREFS_NAME)
            .writeString(SchemaKeys.KEY_THEME, theme.toJson())
        deleteUnusedPhotos()
        savedTheme = theme
        draftPhotoFiles.clear()
        RoutineWidgetProvider.refreshAll(this)
        Toast.makeText(this, "Widget updated", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun renderStudio()
    {
        updateSystemBars()
        studioRoot.setBackgroundColor(theme.background)
        primaryTextViews.forEach(
            {
                it.setTextColor(theme.text)
            },
        )
        mutedTextViews.forEach(
            {
                it.setTextColor(theme.mutedText)
            },
        )
        accentTextViews.forEach(
            {
                it.setTextColor(theme.accent)
            },
        )
        sectionCards.forEach(
            {
                it.setCardBackgroundColor(theme.surface)
                it.setStrokeColor(ColorStateList.valueOf(hairline(theme.mutedText)))
            },
        )
        themeCards.values.forEach(
            {
                binding ->
                val selected = binding.palette.id == theme.themeId
                binding.card.strokeWidth = dp(if (selected) 2.5f else 1f)
                binding.card.setStrokeColor(ColorStateList.valueOf(
                    if (selected) theme.accent else hairline(binding.palette.mutedText),
                ))
                binding.check.visibility = if (selected) View.VISIBLE else View.GONE
                binding.check.background = circleBackground(theme.accent)
                binding.check.setTextColor(binding.palette.text)
            },
        )
        val activeAccent = accentPalettes.firstOrNull(
            {
                palette -> palette.accent == theme.accent
            },
        )
        accentNameView.text = activeAccent?.name ?: if (theme.usesGalleryPhoto)
        {
            "Gallery Photo"
        }
        else
        {
            "Custom"
        }
        accentSwatches.values.forEach(
            {
                binding ->
                val selected = binding.palette.accent == theme.accent
                binding.ring.background = circleOutline(
                    if (selected) theme.text else hairline(theme.mutedText),
                    dp(if (selected) 2 else 1),
                )
                binding.check.visibility = if (selected) View.VISIBLE else View.GONE
                binding.check.setTextColor(contrastColor(binding.palette.accent))
            },
        )
        renderThemeFilterButtons()

        val accentTextColor = if (ColorUtils.calculateLuminance(theme.accent) > 0.55)
        {
            Color.rgb(17, 24, 39)
        }
        else
        {
            Color.WHITE
        }
        saveButton.backgroundTintList = ColorStateList.valueOf(theme.accent)
        saveButton.setTextColor(accentTextColor)
        notesFileButton.backgroundTintList = ColorStateList.valueOf(theme.surface)
        notesFileButton.strokeWidth = dp(1)
        notesFileButton.setStrokeColor(ColorStateList.valueOf(hairline(theme.mutedText)))
        notesFileButton.setTextColor(theme.accent)
        logoBadge.background = logoBadgeBackground()
        motivationEnabledSwitch.setTextColor(theme.text)
        val switchStates = arrayOf(
            intArrayOf(android.R.attr.state_checked),
            intArrayOf(),
        )
        motivationEnabledSwitch.thumbTintList = ColorStateList(
            switchStates,
            intArrayOf(theme.accent, theme.mutedText),
        )
        motivationEnabledSwitch.trackTintList = ColorStateList(
            switchStates,
            intArrayOf(
                ColorUtils.setAlphaComponent(theme.accent, 115),
                ColorUtils.setAlphaComponent(theme.mutedText, 72),
            ),
        )
        galleryButton.backgroundTintList = ColorStateList.valueOf(theme.accent)
        galleryButton.setTextColor(accentTextColor)
        removeButton.backgroundTintList = ColorStateList.valueOf(theme.surface)
        removeButton.setStrokeColor(ColorStateList.valueOf(theme.accent))
        removeButton.setTextColor(theme.accent)
        removeButton.visibility = if (theme.widgetPhotoPath == null) View.GONE else View.VISIBLE

        scrimSlider.value = theme.scrimOpacity * 100f
        blurSlider.value = theme.blurRadius.toFloat()
        scrimValue.text = "${(theme.scrimOpacity * 100).toInt()}%"
        blurValue.text = "${theme.blurRadius}px"
        styleSlider(scrimSlider)
        styleSlider(blurSlider)
        renderStudioTabs()
        renderRoutineWeekdayButtons()
        renderRoutineTasks()
        preview.update(
            theme,
            WidgetPhotoRenderer.render(theme),
            currentMotivationSlide(),
            routineTemplate.tasks,
        )
    }

    private fun wordmarkTypeface(): Typeface
    {
        return try
        {
            ResourcesCompat.getFont(this, R.font.cinzel_semibold)
                ?: Typeface.create("serif", Typeface.NORMAL)
        }
        catch (_: Resources.NotFoundException)
        {
            Typeface.create("serif", Typeface.NORMAL)
        }
    }

    @Suppress("DEPRECATION")
    private fun updateSystemBars()
    {
        window.statusBarColor = theme.background
        window.navigationBarColor = theme.background
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = !theme.palette.isDark
        controller.isAppearanceLightNavigationBars = !theme.palette.isDark
    }

    private fun styleSlider(slider: Slider)
    {
        slider.thumbTintList = ColorStateList.valueOf(theme.accent)
        slider.trackActiveTintList = ColorStateList.valueOf(theme.accent)
        slider.trackInactiveTintList = ColorStateList.valueOf(hairline(theme.mutedText))
    }

    private fun hairline(color: Int): Int
    {
        return Color.argb(
            74,
            Color.red(color),
            Color.green(color),
            Color.blue(color),
        )
    }

    private fun roundedBackground(color: Int, radiusDp: Int): GradientDrawable
    {
        val background = GradientDrawable()
        background.shape = GradientDrawable.RECTANGLE
        background.cornerRadius = dp(radiusDp).toFloat()
        background.setColor(color)
        return background
    }

    private fun logoBadgeBackground(): GradientDrawable
    {
        val background = roundedBackground(Color.rgb(250, 245, 236), 10)
        background.setStroke(dp(1), Color.argb(36, 23, 22, 20))
        return background
    }

    private fun circleBackground(color: Int): GradientDrawable
    {
        val background = GradientDrawable()
        background.shape = GradientDrawable.OVAL
        background.setColor(color)
        return background
    }

    private fun circleOutline(color: Int, strokeWidth: Int): GradientDrawable
    {
        val background = GradientDrawable()
        background.shape = GradientDrawable.OVAL
        background.setColor(Color.TRANSPARENT)
        background.setStroke(strokeWidth, color)
        return background
    }

    private fun contrastColor(background: Int): Int
    {
        return if (ColorUtils.calculateLuminance(background) > 0.55)
        {
            Color.rgb(17, 24, 39)
        }
        else
        {
            Color.WHITE
        }
    }

    private fun importGalleryPhoto(uri: Uri): WidgetTheme
    {
        val directory = File(filesDir, "theme")
        if (!directory.exists() && !directory.mkdirs())
        {
            throw IOException("Could not create photo storage")
        }
        val suffix = System.currentTimeMillis().toString()
        val photo = File(directory, "gallery_$suffix.source")
        val widgetPhoto = File(directory, "widget_$suffix.jpg")
        val input = contentResolver.openInputStream(uri)
            ?: throw IOException("Could not read the selected photo")
        try
        {
            input.use(
                {
                    source ->
                    photo.outputStream().use(
                        {
                            target ->
                            source.copyTo(target)
                        },
                    )
                },
            )
        }
        catch (error: IOException)
        {
            photo.delete()
            throw error
        }
        val bounds = BitmapFactory.Options()
        bounds.inJustDecodeBounds = true
        BitmapFactory.decodeFile(photo.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0)
        {
            photo.delete()
            throw IOException("The selected file is not a supported image")
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > 1080 || bounds.outHeight / sampleSize > 1080)
        {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options()
        options.inSampleSize = sampleSize
        val bitmap = BitmapFactory.decodeFile(photo.absolutePath, options)
        if (bitmap == null)
        {
            photo.delete()
            throw IOException("Could not decode the selected photo")
        }
        val palette: ThemePalette
        try
        {
            palette = ThemeCatalog.photoPaletteFromBitmap(bitmap)
            FileOutputStream(widgetPhoto).use(
                {
                    output ->
                    if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 92, output))
                    {
                        throw IOException("Could not create the widget photo")
                    }
                },
            )
        }
        catch (error: IOException)
        {
            photo.delete()
            widgetPhoto.delete()
            throw error
        }
        finally
        {
            bitmap.recycle()
        }
        return WidgetTheme(
            themeId = WidgetTheme.GALLERY_THEME_ID,
            palette = palette,
            photoPath = photo.absolutePath,
            widgetPhotoPath = widgetPhoto.absolutePath,
            scrimOpacity = theme.scrimOpacity,
            blurRadius = theme.blurRadius,
        )
    }

    private fun removeGalleryPhoto()
    {
        val palette = if (theme.themeId == WidgetTheme.GALLERY_THEME_ID)
        {
            ThemeCatalog.curatedThemes.first()
        }
        else
        {
            theme.palette
        }
        theme = WidgetTheme(
            themeId = palette.id,
            palette = palette,
            scrimOpacity = theme.scrimOpacity,
            blurRadius = theme.blurRadius,
        )
        renderStudio()
    }

    private fun deleteUnusedPhotos()
    {
        val activePaths = listOfNotNull(theme.photoPath, theme.widgetPhotoPath).toSet()
        val storedPaths = listOfNotNull(savedTheme.photoPath, savedTheme.widgetPhotoPath)
        val unusedPaths = (storedPaths + draftPhotoFiles).distinct().filterNot(
            {
                it in activePaths
            },
        )
        for (path in unusedPaths)
        {
            try
            {
                deleteThemePhoto(path)
            }
            catch (error: IOException)
            {
                Log.e(TAG, "Could not delete an unused theme photo", error)
            }
        }
    }

    private fun discardDraftPhotos()
    {
        for (path in draftPhotoFiles)
        {
            try
            {
                deleteThemePhoto(path)
            }
            catch (error: IOException)
            {
                Log.e(TAG, "Could not discard a temporary theme photo", error)
            }
        }
        draftPhotoFiles.clear()
    }

    private fun deleteThemePhoto(path: String)
    {
        val directory = File(filesDir, "theme").canonicalFile
        val file = File(path).canonicalFile
        if (file.parentFile != directory)
        {
            throw IOException("Theme photo is outside the theme directory")
        }
        if (file.exists() && !file.delete())
        {
            throw IOException("Could not delete a theme photo")
        }
    }

    private fun dp(value: Int): Int
    {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun dp(value: Float): Int
    {
        return (value * resources.displayMetrics.density).roundToInt()
    }

    private fun matchWrap(top: Int = 0): LinearLayout.LayoutParams
    {
        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        params.topMargin = dp(top)
        return params
    }

    private fun LinearLayout.LayoutParams.applyMargin(top: Int): LinearLayout.LayoutParams
    {
        topMargin = dp(top)
        return this
    }

    companion object
    {
        private const val DRAFT_THEME_STATE = "draft_theme"
        private const val DRAFT_PHOTO_FILES_STATE = "draft_photo_files"
        private const val TAG = "SadhanaStudio"
    }
}
