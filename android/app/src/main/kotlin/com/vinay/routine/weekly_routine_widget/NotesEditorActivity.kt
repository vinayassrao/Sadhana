package com.vinay.routine.weekly_routine_widget

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import java.io.IOException

class NotesEditorActivity : AppCompatActivity()
{
    private lateinit var notesStore: MotivationNoteStore
    private lateinit var notesEditor: EditText

    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        notesStore = MotivationNoteStore(
            SharedPrefsKeyValueStore(this, SchemaKeys.PREFS_NAME),
            filesDir,
        )
        val settings = try
        {
            notesStore.readSettings()
        }
        catch (error: IOException)
        {
            Toast.makeText(
                this,
                "Could not open ${MotivationNoteStore.NOTES_FILE_NAME}: ${error.message}",
                Toast.LENGTH_LONG,
            ).show()
            finish()
            return
        }

        val theme = WidgetTheme.read(
            SharedPrefsKeyValueStore(this, SchemaKeys.PREFS_NAME)
                .readString(SchemaKeys.KEY_THEME),
        )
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
                    dp(16) + systemBars.bottom,
                )
                insets
            },
        )

        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        val titleColumn = LinearLayout(this)
        titleColumn.orientation = LinearLayout.VERTICAL
        val title = TextView(this)
        title.text = "Notes"
        title.textSize = 22f
        title.setTextColor(theme.text)
        title.setTypeface(title.typeface, android.graphics.Typeface.BOLD)
        titleColumn.addView(
            title,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )
        val fileName = TextView(this)
        fileName.text = MotivationNoteStore.NOTES_FILE_NAME
        fileName.textSize = 12f
        fileName.setTextColor(theme.mutedText)
        titleColumn.addView(
            fileName,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )
        header.addView(
            titleColumn,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f),
        )

        val saveButton = MaterialButton(this)
        saveButton.text = "Save"
        saveButton.isAllCaps = false
        saveButton.cornerRadius = dp(18)
        saveButton.minHeight = dp(44)
        saveButton.insetTop = 0
        saveButton.insetBottom = 0
        saveButton.backgroundTintList = android.content.res.ColorStateList.valueOf(theme.accent)
        saveButton.setTextColor(contrastColor(theme.accent))
        saveButton.setOnClickListener(
            {
                saveNotes()
            },
        )
        header.addView(saveButton, LinearLayout.LayoutParams(dp(82), dp(44)))
        root.addView(
            header,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )

        notesEditor = EditText(this)
        notesEditor.setText(settings.notesRaw)
        notesEditor.hint = "Write short quotes or wrap multi-line poems in quotes"
        notesEditor.setTextColor(theme.text)
        notesEditor.setHintTextColor(theme.mutedText)
        notesEditor.textSize = 15f
        notesEditor.gravity = Gravity.TOP or Gravity.START
        notesEditor.minLines = 12
        notesEditor.maxLines = 30
        notesEditor.inputType =
            android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        notesEditor.setPadding(dp(14), dp(14), dp(14), dp(14))
        notesEditor.setBackgroundColor(theme.surface)
        val editorParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f,
        )
        editorParams.topMargin = dp(16)
        root.addView(notesEditor, editorParams)
        setContentView(root)
        ViewCompat.requestApplyInsets(root)
    }

    private fun saveNotes()
    {
        try
        {
            notesStore.saveNotesFile(notesEditor.text.toString())
        }
        catch (error: IOException)
        {
            Toast.makeText(
                this,
                "Could not save ${MotivationNoteStore.NOTES_FILE_NAME}: ${error.message}",
                Toast.LENGTH_LONG,
            ).show()
            return
        }
        val inputMethod = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        inputMethod?.hideSoftInputFromWindow(notesEditor.windowToken, 0)
        setResult(Activity.RESULT_OK)
        RoutineWidgetProvider.refreshAll(this)
        Toast.makeText(this, "Notes saved", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun contrastColor(color: Int): Int
    {
        return if (androidx.core.graphics.ColorUtils.calculateLuminance(color) > 0.62)
        {
            android.graphics.Color.rgb(17, 24, 39)
        }
        else
        {
            android.graphics.Color.WHITE
        }
    }

    private fun dp(value: Int): Int
    {
        return (value * resources.displayMetrics.density).toInt()
    }
}
