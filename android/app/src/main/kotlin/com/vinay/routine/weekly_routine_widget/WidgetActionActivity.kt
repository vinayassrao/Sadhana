package com.vinay.routine.weekly_routine_widget

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.app.TimePickerDialog
import android.content.DialogInterface
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.view.ContextThemeWrapper
import android.view.WindowManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TimePicker
import android.widget.TextView
import java.util.Calendar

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
                val store = SharedPrefsKeyValueStore(this, SchemaKeys.PREFS_NAME)
                if (store.readString(SchemaKeys.KEY_WIDGET_DATE) != rawDate)
                {
                    store.writeString(SchemaKeys.KEY_WIDGET_DATE, rawDate)
                }
                RoutineWidgetProvider.refreshInteractive(this)
            }
            closeQuietly()
            return
        }
        if (intent.action == SchemaKeys.ACTION_TOGGLE_FILTER)
        {
            val showAll = intent.getBooleanExtra("showAll", false)
            SharedPrefsKeyValueStore(this, SchemaKeys.PREFS_NAME)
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
        return (value * resources.displayMetrics.density).toInt()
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
        val input = buildTextInput(ctx, "Task or list name (e.g. Grocery)")
        val isListBox = CheckBox(ctx)
        isListBox.text = "Expandable list (with sub-items)"

        val box = LinearLayout(ctx)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(20), dp(12), dp(20), dp(4))
        box.addView(input)
        box.addView(isListBox)

        val onAdd = object : DialogInterface.OnClickListener
        {
            override fun onClick(dialog: DialogInterface?, which: Int)
            {
                repo.addCustom(date, input.text.toString(), isListBox.isChecked)
                RoutineWidgetProvider.refreshInteractive(this@WidgetActionActivity)
            }
        }

        val dialog = AlertDialog.Builder(ctx)
            .setTitle("Add for today")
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

    private fun showDeleteCustomDialog(repo: RoutineRepository, date: String, id: String)
    {
        val title = repo.titleFor(date, id) ?: "task"
        val dialog = AlertDialog.Builder(themedContext())
            .setTitle("Remove $title?")
            .setPositiveButton(
                "Remove",
                object : DialogInterface.OnClickListener
                {
                    override fun onClick(dialog: DialogInterface?, which: Int)
                    {
                        repo.removeCustom(date, id)
                        RoutineWidgetProvider.refreshInteractive(this@WidgetActionActivity)
                        RoutineWidgetProvider.rescheduleRemindersAsync(this@WidgetActionActivity)
                    }
                },
            )
            .setNegativeButton("Cancel", null)
            .create()
        attachCloseOnDismiss(dialog)
        trackDialog(dialog)
        dialog.show()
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
            .setNeutralButton(
                "Remove Task",
                object : DialogInterface.OnClickListener
                {
                    override fun onClick(dialogInterface: DialogInterface?, which: Int)
                    {
                        openingNext = true
                        showDeleteCustomDialog(repo, date, id)
                    }
                },
            )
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

        val onTimeSet = object : TimePickerDialog.OnTimeSetListener
        {
            override fun onTimeSet(view: TimePicker?, h: Int, m: Int)
            {
                val hhmm = ReminderCodec.formatTime(h, m)
                repo.setReminder(date, id, hhmm, true)
                RoutineWidgetProvider.refreshInteractive(this@WidgetActionActivity)
                RoutineWidgetProvider.rescheduleRemindersAsync(this@WidgetActionActivity)
            }
        }

        val picker = TimePickerDialog(themedContext(), onTimeSet, hour, minute, false)
        attachCloseOnDismiss(picker)
        trackDialog(picker)
        picker.show()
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
