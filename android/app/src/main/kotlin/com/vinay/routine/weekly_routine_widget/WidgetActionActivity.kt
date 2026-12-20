package com.vinay.routine.weekly_routine_widget

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.DialogInterface
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import java.util.Calendar
import java.time.LocalDate

// Transparent trampoline so widget taps toggle or show dialogs over the home screen
class WidgetActionActivity : Activity()
{
    private var pendingDate: String = ""
    private var pendingId: String? = null
    private var activeDialog: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)
        val repo = RoutineRepository.create(this)
        val kind = intent.getStringExtra("kind")
        val rawDate = intent.getStringExtra("date")
        val date = if (kind == "add")
        {
            RoutineWidgetProvider.selectedWidgetDate(this)
        }
        else if (InputSanitizer.isValidDateKey(rawDate) && rawDate != null)
        {
            rawDate
        }
        else
        {
            InputSanitizer.todayKey()
        }
        val id = intent.getStringExtra("id")

        if (intent.action == SchemaKeys.ACTION_SELECT_DAY)
        {
            if (InputSanitizer.isValidDateKey(rawDate) && rawDate != null)
            {
                val store = SadhanaStoreFactory.prefsStore(this)
                if (store.readString(SchemaKeys.KEY_WIDGET_DATE) != rawDate)
                {
                    store.writeString(SchemaKeys.KEY_WIDGET_DATE, rawDate)
                }
                store.writeString(
                    SchemaKeys.KEY_WIDGET_LAST_TODAY,
                    LocalDate.now().toString(),
                )
                RoutineWidgetProvider.refreshInteractive(this)
            }
            closeQuietly()
            return
        }
        if (intent.action == SchemaKeys.ACTION_TOGGLE_FILTER)
        {
            val showAll = intent.getBooleanExtra("showAll", false)
            SadhanaStoreFactory.prefsStore(this)
                .writeString(SchemaKeys.KEY_WIDGET_SHOW_ALL, showAll.toString())
            RoutineWidgetProvider.refreshInteractive(this)
            closeQuietly()
            return
        }

        when (kind)
        {
            "task" ->
            {
                if (id != null)
                {
                    repo.toggleDone(date, id)
                    RoutineWidgetProvider.refreshInteractive(this)
                    RoutineWidgetProvider.rescheduleRemindersAsync(this)
                }
                closeQuietly()
            }
            "group_done" ->
            {
                if (id != null)
                {
                    repo.toggleGroupDone(date, id)
                    RoutineWidgetProvider.refreshInteractive(this)
                    RoutineWidgetProvider.rescheduleRemindersAsync(this)
                }
                closeQuietly()
            }
            "group" ->
            {
                if (id != null)
                {
                    repo.toggleExpanded(date, id)
                    RoutineWidgetProvider.refreshInteractive(this)
                }
                closeQuietly()
            }
            "mode" ->
            {
                val mode = intent.getStringExtra("mode")
                val selectedDate = RoutineWidgetProvider.selectedWidgetDate(this)
                if (mode != null && repo.toggleMode(selectedDate, mode) != null)
                {
                    RoutineWidgetProvider.refreshInteractive(this)
                    RoutineWidgetProvider.rescheduleRemindersAsync(this)
                }
                closeQuietly()
            }
            "add" ->
            {
                showAddCustomDialog(repo, date)
            }
            "add_sub" ->
            {
                if (id != null)
                {
                    showAddSubDialog(repo, date, id)
                }
                else
                {
                    closeQuietly()
                }
            }
            "remind" ->
            {
                handleRemindTap(repo, date, id)
            }
            "delete_custom" ->
            {
                if (id != null && repo.isCustomTask(date, id))
                {
                    showDeleteCustomDialog(repo, date, id)
                }
                else
                {
                    closeQuietly()
                }
            }
            else ->
            {
                closeQuietly()
            }
        }
    }

    private fun handleRemindTap(repo: RoutineRepository, date: String, id: String?)
    {
        if (id == null)
        {
            closeQuietly()
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        )
        {
            pendingDate = date
            pendingId = id
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIF)
            return
        }
        showRemindDialog(repo, date, id)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    )
    {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val id = pendingId
        if (requestCode == REQ_NOTIF && id != null)
        {
            val repo = RoutineRepository.create(this)
            showRemindDialog(repo, pendingDate, id)
        }
        else
        {
            closeQuietly()
        }
    }

    override fun onDestroy()
    {
        releaseDialog()
        super.onDestroy()
    }

    private fun releaseDialog()
    {
        val current = activeDialog
        activeDialog = null
        if (current != null)
        {
            current.setOnDismissListener(null)
            if (current.isShowing)
            {
                current.dismiss()
            }
        }
    }

    private fun trackDialog(dialog: Dialog)
    {
        releaseDialog()
        activeDialog = dialog
    }

    private fun themedContext(): ContextThemeWrapper
    {
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val style = if (night)
        {
            android.R.style.Theme_DeviceDefault_Dialog_Alert
        }
        else
        {
            android.R.style.Theme_DeviceDefault_Light_Dialog_Alert
        }
        return ContextThemeWrapper(this, style)
    }

    private fun dp(value: Int): Int
    {
        return UiThemeKit.dp(this, value)
    }

    private fun buildTextInput(ctx: ContextThemeWrapper, hintText: String): EditText
    {
        val input = EditText(ctx)
        input.hint = hintText
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        input.isSingleLine = true
        input.filters = arrayOf(InputFilter.LengthFilter(SchemaKeys.MAX_TITLE_LENGTH))
        return input
    }

    private fun showAddCustomDialog(repo: RoutineRepository, date: String)
    {
        val ctx = themedContext()
        val widgetTheme = WidgetTheme.read(
            SadhanaStoreFactory.prefsStore(this)
                .readString(SchemaKeys.KEY_THEME),
        )
        val input = buildTextInput(ctx, "Task or list name (e.g. Grocery)")
        val isListBox = CheckBox(ctx)
        isListBox.text = "As checklist"
        val addButton = Button(ctx)
        addButton.text = "Add task"
        addButton.setTextColor(
            if (ColorUtils.calculateLuminance(widgetTheme.accent) > 0.62)
            {
                Color.BLACK
            }
            else
            {
                Color.WHITE
            },
        )
        addButton.backgroundTintList = ColorStateList.valueOf(widgetTheme.accent)

        val extraTasksSection = LinearLayout(ctx)
        extraTasksSection.orientation = LinearLayout.VERTICAL
        val extraTasksTitle = TextView(ctx)
        extraTasksTitle.text = "Extra tasks"
        extraTasksTitle.textSize = 12f
        extraTasksTitle.setTextColor(widgetTheme.mutedText)
        extraTasksSection.addView(
            extraTasksTitle,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ),
        )
        val extraTasksList = LinearLayout(ctx)
        extraTasksList.orientation = LinearLayout.VERTICAL
        extraTasksSection.addView(
            extraTasksList,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ),
        )

        val box = LinearLayout(ctx)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(20), dp(12), dp(20), dp(4))
        box.addView(input)
        box.addView(isListBox)
        val addButtonParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(44),
        )
        addButtonParams.topMargin = dp(6)
        box.addView(addButton, addButtonParams)
        val extraTasksParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        )
        extraTasksParams.topMargin = dp(12)
        box.addView(extraTasksSection, extraTasksParams)

        fun renderExtraTasks()
        {
            extraTasksList.removeAllViews()
            val tasks = repo.customTasksFor(date)
            extraTasksSection.visibility = if (tasks.isEmpty()) View.GONE else View.VISIBLE
            for ((taskId, title) in tasks)
            {
                val row = LinearLayout(ctx)
                row.orientation = LinearLayout.HORIZONTAL
                row.gravity = Gravity.CENTER_VERTICAL
                val titleView = TextView(ctx)
                titleView.text = title
                val titleParams = LinearLayout.LayoutParams(0, dp(40), 1f)
                row.addView(titleView, titleParams)
                val removeButton = Button(ctx)
                removeButton.text = "Remove"
                removeButton.textSize = 12f
                removeButton.isAllCaps = false
                removeButton.minHeight = 0
                removeButton.minWidth = 0
                removeButton.setPadding(dp(8), 0, dp(8), 0)
                removeButton.setTextColor(widgetTheme.accent)
                removeButton.backgroundTintList = ColorStateList.valueOf(widgetTheme.surface)
                removeButton.setOnClickListener(
                    {
                        repo.removeCustom(date, taskId)
                        RoutineWidgetProvider.refreshInteractive(this@WidgetActionActivity)
                        RoutineWidgetProvider.rescheduleRemindersAsync(this@WidgetActionActivity)
                        renderExtraTasks()
                    },
                )
                row.addView(
                    removeButton,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        dp(36),
                    ),
                )
                extraTasksList.addView(
                    row,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ),
                )
            }
        }
        addButton.setOnClickListener(
            {
                repo.addCustom(date, input.text.toString(), isListBox.isChecked)
                input.text.clear()
                RoutineWidgetProvider.refreshInteractive(this@WidgetActionActivity)
                renderExtraTasks()
            },
        )
        renderExtraTasks()

        val dialog = AlertDialog.Builder(ctx)
            .setTitle("Add extra tasks")
            .setView(box)
            .setPositiveButton("Done", null)
            .setNegativeButton("Cancel", null)
            .create()

        attachCloseOnDismiss(dialog)
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)
        trackDialog(dialog)
        dialog.show()
        input.requestFocus()
    }

    private fun showAddSubDialog(repo: RoutineRepository, date: String, parentId: String)
    {
        val ctx = themedContext()
        val parentTitle = repo.titleFor(date, parentId) ?: "list"
        val input = buildTextInput(ctx, "Item")

        val box = LinearLayout(ctx)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(20), dp(12), dp(20), dp(4))
        box.addView(input)

        val onAdd = object : DialogInterface.OnClickListener
        {
            override fun onClick(dialog: DialogInterface?, which: Int)
            {
                repo.addSub(date, parentId, input.text.toString())
                RoutineWidgetProvider.refreshInteractive(this@WidgetActionActivity)
            }
        }

        val dialog = AlertDialog.Builder(ctx)
            .setTitle("Add to $parentTitle")
            .setView(box)
            .setPositiveButton("Add", onAdd)
            .setNegativeButton("Cancel", null)
            .create()

        attachCloseOnDismiss(dialog)
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)
        trackDialog(dialog)
        dialog.show()
        input.requestFocus()
    }

    private fun showRemindDialog(repo: RoutineRepository, date: String, id: String)
    {
        val existing = repo.reminderFor(date, id)
        if (repo.isCustomTask(date, id))
        {
            showCustomReminderDialog(repo, date, id, existing)
            return
        }
        if (existing == null)
        {
            openTimePicker(repo, date, id, null)
            return
        }

        val title = repo.titleFor(date, id) ?: "Reminder"
        val statusText = if (existing.enabled) "ON" else "OFF"
        var openingPicker = false

        val onToggle = object : DialogInterface.OnClickListener
        {
            override fun onClick(dialog: DialogInterface?, which: Int)
            {
                repo.setReminder(date, id, existing.time, !existing.enabled)
                RoutineWidgetProvider.refreshInteractive(this@WidgetActionActivity)
                RoutineWidgetProvider.rescheduleRemindersAsync(this@WidgetActionActivity)
            }
        }
        val onChangeTime = object : DialogInterface.OnClickListener
        {
            override fun onClick(dialog: DialogInterface?, which: Int)
            {
                openingPicker = true
                openTimePicker(repo, date, id, existing.time)
            }
        }
        val onRemove = object : DialogInterface.OnClickListener
        {
            override fun onClick(dialog: DialogInterface?, which: Int)
            {
                repo.setReminder(date, id, null, false)
                RoutineWidgetProvider.refreshInteractive(this@WidgetActionActivity)
                RoutineWidgetProvider.rescheduleRemindersAsync(this@WidgetActionActivity)
            }
        }

        val dialog = AlertDialog.Builder(themedContext())
            .setTitle(title)
            .setMessage("Alarm at ${existing.time} ($statusText)")
            .setPositiveButton(if (existing.enabled) "Turn Off" else "Turn On", onToggle)
            .setNeutralButton("Change Time", onChangeTime)
            .setNegativeButton("Remove", onRemove)
            .create()

        dialog.setOnDismissListener(
            object : DialogInterface.OnDismissListener
            {
                override fun onDismiss(d: DialogInterface?)
                {
                    if (!openingPicker)
                    {
                        closeQuietly()
                    }
                }
            },
        )
        trackDialog(dialog)
        dialog.show()
    }

    private fun showCustomReminderDialog(
        repo: RoutineRepository,
        date: String,
        id: String,
        existing: ReminderSpec?,
    )
    {
        val ctx = themedContext()
        val title = repo.titleFor(date, id) ?: "Reminder"
        val content = LinearLayout(ctx)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(20), dp(12), dp(20), dp(4))
        val status = TextView(ctx)
        status.text = if (existing == null)
        {
            "No reminder set"
        }
        else
        {
            "Alarm at ${existing.time} (${if (existing.enabled) "ON" else "OFF"})"
        }
        content.addView(
            status,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ),
        )

        var openingNext = false
        var dialog: AlertDialog? = null
        fun addAction(label: String, action: () -> Unit)
        {
            val button = Button(ctx)
            button.text = label
            button.setOnClickListener(
                {
                    action()
                },
            )
            content.addView(
                button,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ),
            )
        }

        if (existing != null)
        {
            addAction(if (existing.enabled) "Turn Off" else "Turn On")
            {
                repo.setReminder(date, id, existing.time, !existing.enabled)
                RoutineWidgetProvider.refreshInteractive(this)
                RoutineWidgetProvider.rescheduleRemindersAsync(this)
                dialog?.dismiss()
            }
        }
        addAction(if (existing == null) "Set Reminder" else "Change Time")
        {
            openingNext = true
            dialog?.dismiss()
            openTimePicker(repo, date, id, existing?.time)
        }
        if (existing != null)
        {
            addAction("Remove Reminder")
            {
                repo.setReminder(date, id, null, false)
                RoutineWidgetProvider.refreshInteractive(this)
                RoutineWidgetProvider.rescheduleRemindersAsync(this)
                dialog?.dismiss()
            }
        }

        val builtDialog = AlertDialog.Builder(ctx)
            .setTitle(title)
            .setView(content)
            .setNegativeButton("Cancel", null)
            .create()
        dialog = builtDialog
        builtDialog.setOnDismissListener(
            {
                if (!openingNext)
                {
                    closeQuietly()
                }
            },
        )
        trackDialog(builtDialog)
        builtDialog.show()
    }

    private fun showDeleteCustomDialog(repo: RoutineRepository, date: String, id: String)
    {
        val theme = WidgetTheme.read(
            SadhanaStoreFactory.prefsStore(this).readString(SchemaKeys.KEY_THEME),
        )
        val density = resources.displayMetrics.density
        val title = repo.titleFor(date, id) ?: "task"

        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(dp(20), dp(18), dp(20), dp(16))
        card.background = UiThemeKit.roundedBackground(theme.background, 20, density)

        val titleView = TextView(this)
        titleView.text = "Remove $title?"
        titleView.textSize = 18f
        titleView.setTypeface(titleView.typeface, Typeface.BOLD)
        titleView.setTextColor(theme.text)
        card.addView(titleView, UiThemeKit.matchWrap(this))

        val dialog = AlertDialog.Builder(this)
            .setView(card)
            .create()

        val footer = LinearLayout(this)
        footer.orientation = LinearLayout.HORIZONTAL
        footer.gravity = Gravity.END

        val cancelButton = dialogFooterPill(
            label = "Cancel",
            bgColor = theme.surface,
            textColor = theme.mutedText,
            strokeColor = UiThemeKit.hairline(theme.mutedText),
        )
        cancelButton.setOnClickListener(
            {
                dialog.dismiss()
            },
        )
        footer.addView(
            cancelButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(38),
            ),
        )

        val removeButton = dialogFooterPill(
            label = "Remove",
            bgColor = theme.accent,
            textColor = UiThemeKit.contrastColor(theme.accent),
            strokeColor = null,
        )
        removeButton.setOnClickListener(
            {
                repo.removeCustom(date, id)
                RoutineWidgetProvider.refreshInteractive(this@WidgetActionActivity)
                RoutineWidgetProvider.rescheduleRemindersAsync(this@WidgetActionActivity)
                dialog.dismiss()
            },
        )
        val removeParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            dp(38),
        )
        removeParams.marginStart = dp(8)
        footer.addView(removeButton, removeParams)

        card.addView(footer, UiThemeKit.matchWrap(this, topDp = 18))
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        attachCloseOnDismiss(dialog)
        trackDialog(dialog)
        dialog.show()
    }

    private fun dialogFooterPill(
        label: String,
        bgColor: Int,
        textColor: Int,
        strokeColor: Int?,
    ): TextView
    {
        val view = TextView(this)
        view.text = label
        view.gravity = Gravity.CENTER
        view.textSize = 13f
        view.setTypeface(view.typeface, Typeface.BOLD)
        view.setTextColor(textColor)
        view.setPadding(dp(16), 0, dp(16), 0)
        val background = UiThemeKit.roundedBackground(
            bgColor,
            14,
            resources.displayMetrics.density,
        )
        if (strokeColor != null)
        {
            background.setStroke(dp(1), strokeColor)
        }
        view.background = background
        view.isClickable = true
        view.isFocusable = true
        return view
    }

    private fun openTimePicker(
        repo: RoutineRepository,
        date: String,
        id: String,
        initial: String?,
    )
    {
        val cal = Calendar.getInstance()
        var hour = cal.get(Calendar.HOUR_OF_DAY)
        var minute = cal.get(Calendar.MINUTE)
        if (initial != null && ReminderCodec.isValidTime(initial))
        {
            hour = initial.substring(0, 2).toIntOrNull() ?: hour
            minute = initial.substring(3, 5).toIntOrNull() ?: minute
        }
        val theme = WidgetTheme.read(
            SadhanaStoreFactory.prefsStore(this).readString(SchemaKeys.KEY_THEME),
        )
        val picker = ThemedTimePickerDialog.show(
            context = this,
            theme = theme,
            initialHour24 = hour,
            initialMinute = minute,
            onTimeSelected =
            {
                h, m ->
                val hhmm = ReminderCodec.formatTime(h, m)
                repo.setReminder(date, id, hhmm, true)
                RoutineWidgetProvider.refreshInteractive(this@WidgetActionActivity)
                RoutineWidgetProvider.rescheduleRemindersAsync(this@WidgetActionActivity)
            },
            onDismiss =
            {
                closeQuietly()
            },
        )
        trackDialog(picker)
    }

    private fun attachCloseOnDismiss(dialog: Dialog)
    {
        dialog.setOnDismissListener(
            object : DialogInterface.OnDismissListener
            {
                override fun onDismiss(d: DialogInterface?)
                {
                    closeQuietly()
                }
            },
        )
    }

    private fun closeQuietly()
    {
        releaseDialog()
        if (!isFinishing)
        {
            finish()
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    companion object
    {
        private const val REQ_NOTIF = 101
    }
}
