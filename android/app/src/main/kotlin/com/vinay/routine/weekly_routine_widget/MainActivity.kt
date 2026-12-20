package com.vinay.routine.weekly_routine_widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.content.res.Resources
import android.text.TextUtils
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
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
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale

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
    private lateinit var appearanceTabButton: MaterialButton
    private lateinit var routineTabButton: MaterialButton
    private lateinit var routineTabController: RoutineTabController
    private val photoManager by lazy(
        {
            GalleryPhotoManager(this)
        },
    )
    private lateinit var preview: WidgetPreviewView
    private lateinit var scrimSlider: Slider
    private lateinit var blurSlider: Slider
    private lateinit var scrimValue: TextView
    private lateinit var blurValue: TextView
    private lateinit var saveButton: MaterialButton
    private lateinit var notesFileButton: MaterialButton
    private lateinit var motivationEnabledSwitch: SwitchCompat
    private lateinit var motivationCountSubtitle: TextView
    private lateinit var exportBackupButton: MaterialButton
    private lateinit var restoreBackupButton: MaterialButton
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
    private lateinit var savedTheme: WidgetTheme
    private val draftPhotoFiles = linkedSetOf<String>()
    private val sectionCards = mutableListOf<MaterialCardView>()
    private val primaryTextViews = mutableListOf<TextView>()
    private val mutedTextViews = mutableListOf<TextView>()
    private val accentTextViews = mutableListOf<TextView>()
    private val themeCards = linkedMapOf<String, ThemeCardBinding>()
    private val themeFilterButtons = linkedMapOf<ThemeFilter, MaterialButton>()
    private val accentSwatches = linkedMapOf<Int, AccentSwatchBinding>()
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
                val importedTheme = photoManager.importGalleryPhoto(uri, theme)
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

    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    )
    {
        uri ->
        if (uri != null)
        {
            writeBackupToUri(uri)
        }
    }

    private val restoreBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    )
    {
        uri ->
        if (uri != null)
        {
            confirmRestoreBackup(uri)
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
            SadhanaStoreFactory.prefsStore(this).readString(SchemaKeys.KEY_THEME),
        )
        motivationSettings = try
        {
            SadhanaStoreFactory.motivationStore(this).readSettings()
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
                motivationSettings = SadhanaStoreFactory.motivationStore(this).readSettings()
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
            photoManager.discardDraftPhotos(draftPhotoFiles)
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
        titleColumn.gravity = Gravity.CENTER_VERTICAL
        val title = primaryLabel("Sadhana Studio", 18f, true)
        title.typeface = wordmarkTypeface()
        title.maxLines = 1
        title.ellipsize = TextUtils.TruncateAt.END
        titleColumn.addView(title, matchWrap())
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
        appearanceTabButton = MaterialButton(this)
        appearanceTabButton.text = "Appearance"
        styleButton(appearanceTabButton)
        appearanceTabButton.minHeight = dp(40)
        appearanceTabButton.setOnClickListener(
            {
                activeStudioTab = StudioTab.APPEARANCE
                renderStudioTabs()
            },
        )
        routineTabButton = MaterialButton(this)
        routineTabButton.text = "Routine"
        styleButton(routineTabButton)
        routineTabButton.minHeight = dp(40)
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
        routineTabParams.marginStart = dp(8)
        tabs.addView(routineTabButton, routineTabParams)
        val tabsParams = matchWrap(top = 12)
        tabsParams.bottomMargin = dp(8)
        studioRoot.addView(tabs, tabsParams)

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
        routineTemplate = SadhanaStoreFactory.templateStore(this).loadTemplate()
        routineTabController = RoutineTabController(
            context = this,
            onOpenTaskEditor = ::openTaskEditor,
            onTemplateChanged = ::refreshRoutineTemplate,
        )
        routineTabController.buildRoutineSection(
            content = routineContent,
            initialTheme = theme,
            initialTemplate = routineTemplate,
            styleButton = ::styleButton,
        )
        buildBackupSection(routineContent)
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
        appearanceScroll.visibility = if (appearanceSelected) View.VISIBLE else View.GONE
        routineScroll.visibility = if (routineSelected) View.VISIBLE else View.GONE
        saveButton.visibility = if (appearanceSelected) View.VISIBLE else View.GONE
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

    private fun reloadRoutineTemplateAndRefresh()
    {
        val template = SadhanaStoreFactory.templateStore(this).loadTemplate()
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
                val notesIntent = Intent(this, NotesEditorActivity::class.java)
                notesIntent.putExtra(NotesEditorActivity.EXTRA_THEME_JSON, theme.toJson())
                startActivity(notesIntent)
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
                SadhanaStoreFactory.motivationStore(this).setEnabled(enabled)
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
            routineTemplate.modes,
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
        card.isClickable = true
        card.isFocusable = true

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
        SadhanaStoreFactory.prefsStore(this)
            .writeString(SchemaKeys.KEY_THEME, theme.toJson())
        photoManager.deleteUnusedPhotos(theme, savedTheme, draftPhotoFiles)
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

        exportBackupButton.backgroundTintList = ColorStateList.valueOf(theme.accent)
        exportBackupButton.setTextColor(accentTextColor)
        restoreBackupButton.backgroundTintList = ColorStateList.valueOf(theme.surface)
        restoreBackupButton.setTextColor(theme.accent)
        restoreBackupButton.strokeWidth = dp(1)
        restoreBackupButton.setStrokeColor(ColorStateList.valueOf(hairline(theme.mutedText)))

        scrimSlider.value = theme.scrimOpacity * 100f
        blurSlider.value = theme.blurRadius.toFloat()
        scrimValue.text = "${(theme.scrimOpacity * 100).toInt()}%"
        blurValue.text = "${theme.blurRadius}px"
        styleSlider(scrimSlider)
        styleSlider(blurSlider)
        renderStudioTabs()
        routineTabController.render(theme, routineTemplate)
        preview.update(
            theme,
            WidgetPhotoRenderer.render(theme),
            currentMotivationSlide(),
            routineTemplate.tasks,
            routineTemplate.modes,
        )
    }

    private fun buildBackupSection(content: LinearLayout)
    {
        val card = MaterialCardView(this)
        card.radius = dp(18).toFloat()
        card.cardElevation = 0f
        card.strokeWidth = dp(1)
        card.setCardBackgroundColor(theme.surface)
        card.setStrokeColor(ColorStateList.valueOf(hairline(theme.mutedText)))
        sectionCards.add(card)

        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(14), dp(14), dp(14), dp(14))

        val title = TextView(this)
        title.text = "Backup & Restore"
        title.textSize = 15f
        title.setTypeface(title.typeface, Typeface.BOLD)
        title.setTextColor(theme.text)
        primaryTextViews.add(title)
        body.addView(title, matchWrap())

        val subtitle = TextView(this)
        subtitle.text = "Save or restore your routine, history, theme, and notes as JSON."
        subtitle.textSize = 12f
        subtitle.setTextColor(theme.mutedText)
        mutedTextViews.add(subtitle)
        body.addView(subtitle, matchWrap(top = 4))

        val buttonRow = LinearLayout(this)
        buttonRow.orientation = LinearLayout.HORIZONTAL

        exportBackupButton = MaterialButton(this)
        exportBackupButton.text = "Export Backup"
        styleButton(exportBackupButton)
        exportBackupButton.setOnClickListener(
            {
                val fileName = "sadhana-backup-${LocalDate.now()}.json"
                exportBackupLauncher.launch(fileName)
            },
        )
        buttonRow.addView(exportBackupButton, LinearLayout.LayoutParams(0, dp(42), 1f))

        restoreBackupButton = MaterialButton(this)
        restoreBackupButton.text = "Restore Backup"
        styleButton(restoreBackupButton)
        restoreBackupButton.setOnClickListener(
            {
                restoreBackupLauncher.launch(arrayOf("application/json", "text/plain"))
            },
        )
        val restoreParams = LinearLayout.LayoutParams(0, dp(42), 1f)
        restoreParams.marginStart = dp(8)
        buttonRow.addView(restoreBackupButton, restoreParams)

        body.addView(buttonRow, matchWrap(top = 12))
        card.addView(
            body,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )
        content.addView(card, matchWrap(top = 16))
    }

    private fun writeBackupToUri(uri: android.net.Uri)
    {
        try
        {
            val manager = SadhanaBackupManager(
                SadhanaStoreFactory.prefsStore(this),
                SadhanaStoreFactory.motivationStore(this),
            )
            val json = manager.exportJson()
            val output = contentResolver.openOutputStream(uri)
                ?: throw IOException("Could not open backup destination")
            output.use(
                {
                    stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                },
            )
            Toast.makeText(this, "Backup exported", Toast.LENGTH_SHORT).show()
        }
        catch (error: IOException)
        {
            Toast.makeText(
                this,
                error.message ?: "Backup could not be exported",
                Toast.LENGTH_LONG,
            ).show()
        }
        catch (error: SecurityException)
        {
            Toast.makeText(
                this,
                error.message ?: "Backup write permission denied",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    private fun confirmRestoreBackup(uri: android.net.Uri)
    {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(dp(20), dp(18), dp(20), dp(16))
        card.background = roundedBackground(theme.background, 20)

        val title = TextView(this)
        title.text = "Restore backup?"
        title.textSize = 18f
        title.setTypeface(title.typeface, Typeface.BOLD)
        title.setTextColor(theme.text)
        card.addView(title, matchWrap())

        val message = TextView(this)
        message.text = "Current routine, history, theme, and notes will be replaced."
        message.textSize = 13f
        message.setTextColor(theme.mutedText)
        card.addView(message, matchWrap(top = 8))

        val dialog = UiThemeKit.createThemedDialog(this, card)

        val footer = LinearLayout(this)
        footer.orientation = LinearLayout.HORIZONTAL
        footer.gravity = Gravity.END

        val cancelButton = MaterialButton(this)
        cancelButton.text = "Cancel"
        styleButton(cancelButton)
        cancelButton.backgroundTintList = ColorStateList.valueOf(theme.surface)
        cancelButton.setTextColor(theme.mutedText)
        cancelButton.strokeWidth = dp(1)
        cancelButton.setStrokeColor(ColorStateList.valueOf(hairline(theme.mutedText)))
        cancelButton.setOnClickListener(
            {
                dialog.dismiss()
            },
        )
        footer.addView(
            cancelButton,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)),
        )

        val restoreButton = MaterialButton(this)
        restoreButton.text = "Restore"
        styleButton(restoreButton)
        restoreButton.backgroundTintList = ColorStateList.valueOf(theme.accent)
        restoreButton.setTextColor(contrastColor(theme.accent))
        restoreButton.setOnClickListener(
            {
                dialog.dismiss()
                restoreBackupFromUri(uri)
            },
        )
        val restoreParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            dp(38),
        )
        restoreParams.marginStart = dp(8)
        footer.addView(restoreButton, restoreParams)

        card.addView(footer, matchWrap(top = 16))
        dialog.show()
    }

    private fun restoreBackupFromUri(uri: android.net.Uri)
    {
        try
        {
            val input = contentResolver.openInputStream(uri)
                ?: throw IOException("Could not open backup file")
            val raw = input.use(
                {
                    stream ->
                    stream.readBytes().toString(Charsets.UTF_8)
                },
            )
            val store = SadhanaStoreFactory.prefsStore(this)
            val motivationStore = SadhanaStoreFactory.motivationStore(this)
            val imported = SadhanaBackupManager(store, motivationStore).importJson(raw)
            if (!imported)
            {
                Toast.makeText(this, "Invalid backup file", Toast.LENGTH_LONG).show()
                return
            }
            savedTheme = WidgetTheme.read(store.readString(SchemaKeys.KEY_THEME))
            theme = savedTheme
            routineTemplate = SadhanaStoreFactory.templateStore(this).loadTemplate()
            motivationSettings = motivationStore.readSettings()
            motivationEnabledSwitch.setOnCheckedChangeListener(null)
            motivationEnabledSwitch.isChecked = motivationSettings.enabled
            bindMotivationEnabledSwitch()
            updateMotivationCount()
            renderStudio()
            RoutineWidgetProvider.refreshAll(this)
            RoutineWidgetProvider.rescheduleRemindersAsync(this)
            Toast.makeText(this, "Backup restored", Toast.LENGTH_SHORT).show()
        }
        catch (error: IOException)
        {
            Toast.makeText(
                this,
                error.message ?: "Backup could not be restored",
                Toast.LENGTH_LONG,
            ).show()
        }
        catch (error: SecurityException)
        {
            Toast.makeText(
                this,
                error.message ?: "Backup read permission denied",
                Toast.LENGTH_LONG,
            ).show()
        }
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
        window.setBackgroundDrawable(ColorDrawable(theme.background))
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
        return UiThemeKit.hairline(color)
    }

    private fun roundedBackground(color: Int, radiusDp: Int): GradientDrawable
    {
        return UiThemeKit.roundedBackground(color, radiusDp, resources.displayMetrics.density)
    }

    private fun logoBadgeBackground(): GradientDrawable
    {
        val background = roundedBackground(Color.rgb(250, 245, 236), 10)
        background.setStroke(dp(1), Color.argb(36, 23, 22, 20))
        return background
    }

    private fun circleBackground(color: Int): GradientDrawable
    {
        return UiThemeKit.circleBackground(color)
    }

    private fun circleOutline(color: Int, strokeWidth: Int): GradientDrawable
    {
        return UiThemeKit.circleOutline(color, strokeWidth)
    }

    private fun contrastColor(background: Int): Int
    {
        return UiThemeKit.contrastColor(background)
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

    private fun dp(value: Int): Int
    {
        return UiThemeKit.dp(this, value)
    }

    private fun dp(value: Float): Int
    {
        return UiThemeKit.dp(this, value)
    }

    private fun matchWrap(top: Int = 0): LinearLayout.LayoutParams
    {
        return UiThemeKit.matchWrap(this, topDp = top)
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
