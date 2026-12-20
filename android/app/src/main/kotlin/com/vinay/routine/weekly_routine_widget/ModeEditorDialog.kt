package com.vinay.routine.weekly_routine_widget

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.switchmaterial.SwitchMaterial

object ModeEditorDialog
{
    private const val MAX_MODE_LABEL_LENGTH = 18
    const val MAX_PINNED_MODES = 4

    fun show(
        context: Context,
        theme: WidgetTheme,
        existingMode: ModeDefinition?,
        pinnedCount: Int,
        existingModeIds: Set<String>,
        onSave: (ModeDefinition) -> Unit,
        onDelete: ((ModeDefinition) -> Unit)? = null,
    )
    {
        val density = context.resources.displayMetrics.density
        var selectedSymbolKey = existingMode?.symbolKey ?: "spark"

        val root = LinearLayout(context)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(
            UiThemeKit.dp(context, 18),
            UiThemeKit.dp(context, 14),
            UiThemeKit.dp(context, 18),
            UiThemeKit.dp(context, 8),
        )
        root.background = UiThemeKit.roundedBackground(theme.background, 20, density)

        val title = TextView(context)
        title.text = if (existingMode == null) "Add day mode" else "Edit day mode"
        title.textSize = 18f
        title.setTypeface(title.typeface, Typeface.BOLD)
        title.setTextColor(theme.text)
        root.addView(title, UiThemeKit.matchWrap(context))

        val labelCaption = TextView(context)
        labelCaption.text = "Mode name"
        labelCaption.textSize = 12f
        labelCaption.setTextColor(theme.mutedText)
        root.addView(labelCaption, UiThemeKit.matchWrap(context, topDp = 12))

        val nameInput = EditText(context)
        nameInput.hint = "e.g. Ekadashi"
        nameInput.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
        nameInput.isSingleLine = true
        nameInput.filters = arrayOf(InputFilter.LengthFilter(MAX_MODE_LABEL_LENGTH))
        nameInput.setText(existingMode?.label.orEmpty())
        styleEditText(context, theme, nameInput)
        root.addView(nameInput, UiThemeKit.matchWrap(context, topDp = 6))

        val symbolRow = LinearLayout(context)
        symbolRow.orientation = LinearLayout.HORIZONTAL
        symbolRow.gravity = Gravity.CENTER_VERTICAL
        symbolRow.setPadding(
            UiThemeKit.dp(context, 10),
            UiThemeKit.dp(context, 8),
            UiThemeKit.dp(context, 10),
            UiThemeKit.dp(context, 8),
        )
        symbolRow.background = UiThemeKit.roundedBackground(theme.surface, 14, density)

        val symbolBadge = ImageView(context)
        symbolRow.addView(
            symbolBadge,
            LinearLayout.LayoutParams(
                UiThemeKit.dp(context, 38),
                UiThemeKit.dp(context, 38),
            ),
        )

        val symbolLabel = TextView(context)
        symbolLabel.textSize = 13f
        symbolLabel.setTextColor(theme.text)
        val symbolLabelParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        symbolLabelParams.marginStart = UiThemeKit.dp(context, 10)
        symbolRow.addView(symbolLabel, symbolLabelParams)

        val changeSymbolButton = MaterialButton(context)
        changeSymbolButton.text = "Change"
        changeSymbolButton.isAllCaps = false
        changeSymbolButton.cornerRadius = UiThemeKit.dp(context, 12)
        changeSymbolButton.minHeight = UiThemeKit.dp(context, 36)
        changeSymbolButton.insetTop = 0
        changeSymbolButton.insetBottom = 0
        changeSymbolButton.backgroundTintList = ColorStateList.valueOf(theme.background)
        changeSymbolButton.setTextColor(theme.accent)
        changeSymbolButton.strokeWidth = UiThemeKit.dp(context, 1)
        changeSymbolButton.setStrokeColor(
            ColorStateList.valueOf(UiThemeKit.hairline(theme.mutedText)),
        )
        symbolRow.addView(
            changeSymbolButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                UiThemeKit.dp(context, 36),
            ),
        )
        root.addView(symbolRow, UiThemeKit.matchWrap(context, topDp = 12))

        fun renderSymbol()
        {
            symbolBadge.setImageBitmap(
                WidgetIconRenderer.symbolBadgeBitmap(
                    context,
                    selectedSymbolKey,
                    theme,
                    completed = false,
                    sizeDp = 36,
                    iconDp = 18,
                ),
            )
            symbolLabel.text = SymbolPickerDialog.labelFor(selectedSymbolKey)
        }
        renderSymbol()

        changeSymbolButton.setOnClickListener(
            {
                SymbolPickerDialog.show(
                    context = context,
                    theme = theme,
                    selectedSymbolKey = selectedSymbolKey,
                    styleEditText =
                    {
                        input -> styleEditText(context, theme, input)
                    },
                    onSelected =
                    {
                        key ->
                        selectedSymbolKey = key
                        renderSymbol()
                    },
                )
            },
        )

        val pinnedSwitch = SwitchMaterial(context)
        pinnedSwitch.text = "Pin to widget bar"
        pinnedSwitch.setTextColor(theme.text)
        pinnedSwitch.isChecked = existingMode?.pinnedToWidget ?: (pinnedCount < MAX_PINNED_MODES)
        pinnedSwitch.setOnCheckedChangeListener(
            {
                _,
                checked ->
                val wasPinned = existingMode?.pinnedToWidget == true
                if (checked && !wasPinned && pinnedCount >= MAX_PINNED_MODES)
                {
                    pinnedSwitch.isChecked = false
                    Toast.makeText(
                        context,
                        "Up to $MAX_PINNED_MODES modes can be pinned to the widget",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            },
        )
        root.addView(pinnedSwitch, UiThemeKit.matchWrap(context, topDp = 12))

        val dialog = AlertDialog.Builder(context)
            .setView(root)
            .create()

        val footer = LinearLayout(context)
        footer.orientation = LinearLayout.HORIZONTAL
        footer.gravity = Gravity.CENTER_VERTICAL

        if (existingMode != null && onDelete != null)
        {
            val deleteButton = MaterialButton(context)
            deleteButton.text = "Delete"
            deleteButton.isAllCaps = false
            deleteButton.cornerRadius = UiThemeKit.dp(context, 14)
            deleteButton.minHeight = UiThemeKit.dp(context, 38)
            deleteButton.insetTop = 0
            deleteButton.insetBottom = 0
            deleteButton.backgroundTintList = ColorStateList.valueOf(theme.surface)
            deleteButton.setTextColor(theme.mutedText)
            deleteButton.strokeWidth = UiThemeKit.dp(context, 1)
            deleteButton.setStrokeColor(
                ColorStateList.valueOf(UiThemeKit.hairline(theme.mutedText)),
            )
            deleteButton.setOnClickListener(
                {
                    dialog.dismiss()
                    confirmDelete(context, theme, existingMode, onDelete)
                },
            )
            footer.addView(
                deleteButton,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    UiThemeKit.dp(context, 38),
                ),
            )
        }

        val spacer = LinearLayout(context)
        footer.addView(spacer, LinearLayout.LayoutParams(0, 1, 1f))

        val cancelButton = MaterialButton(context)
        cancelButton.text = "Cancel"
        cancelButton.isAllCaps = false
        cancelButton.cornerRadius = UiThemeKit.dp(context, 14)
        cancelButton.minHeight = UiThemeKit.dp(context, 38)
        cancelButton.insetTop = 0
        cancelButton.insetBottom = 0
        cancelButton.backgroundTintList = ColorStateList.valueOf(theme.surface)
        cancelButton.setTextColor(theme.accent)
        cancelButton.strokeWidth = UiThemeKit.dp(context, 1)
        cancelButton.setStrokeColor(
            ColorStateList.valueOf(UiThemeKit.hairline(theme.mutedText)),
        )
        cancelButton.setOnClickListener(
            {
                dialog.dismiss()
            },
        )
        footer.addView(
            cancelButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                UiThemeKit.dp(context, 38),
            ),
        )

        val saveButton = MaterialButton(context)
        saveButton.text = "Save"
        saveButton.isAllCaps = false
        saveButton.cornerRadius = UiThemeKit.dp(context, 14)
        saveButton.minHeight = UiThemeKit.dp(context, 38)
        saveButton.insetTop = 0
        saveButton.insetBottom = 0
        saveButton.backgroundTintList = ColorStateList.valueOf(theme.accent)
        saveButton.setTextColor(UiThemeKit.contrastColor(theme.accent))
        saveButton.setOnClickListener(
            {
                val rawLabel = InputSanitizer.sanitizeTitle(nameInput.text.toString())
                    ?.take(MAX_MODE_LABEL_LENGTH)
                    ?.trim()
                    .orEmpty()
                if (rawLabel.isEmpty())
                {
                    Toast.makeText(
                        context,
                        "Enter a mode name",
                        Toast.LENGTH_SHORT,
                    ).show()
                    return@setOnClickListener
                }
                val id = existingMode?.id ?: createModeId(existingModeIds)
                val mode = ModeDefinition(
                    id = id,
                    label = rawLabel,
                    symbolKey = selectedSymbolKey,
                    pinnedToWidget = pinnedSwitch.isChecked,
                )
                onSave(mode)
                dialog.dismiss()
            },
        )
        val saveParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            UiThemeKit.dp(context, 38),
        )
        saveParams.marginStart = UiThemeKit.dp(context, 8)
        footer.addView(saveButton, saveParams)

        root.addView(footer, UiThemeKit.matchWrap(context, topDp = 16))
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.show()
    }

    private fun confirmDelete(
        context: Context,
        theme: WidgetTheme,
        mode: ModeDefinition,
        onDelete: (ModeDefinition) -> Unit,
    )
    {
        val density = context.resources.displayMetrics.density
        val card = LinearLayout(context)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(
            UiThemeKit.dp(context, 20),
            UiThemeKit.dp(context, 18),
            UiThemeKit.dp(context, 20),
            UiThemeKit.dp(context, 16),
        )
        card.background = UiThemeKit.roundedBackground(theme.background, 20, density)

        val title = TextView(context)
        title.text = "Delete ${mode.label}?"
        title.textSize = 18f
        title.setTypeface(title.typeface, Typeface.BOLD)
        title.setTextColor(theme.text)
        card.addView(title, UiThemeKit.matchWrap(context))

        val message = TextView(context)
        message.text = "Tasks using this mode will reset to always show."
        message.textSize = 13f
        message.setTextColor(theme.mutedText)
        card.addView(message, UiThemeKit.matchWrap(context, topDp = 8))

        val dialog = AlertDialog.Builder(context)
            .setView(card)
            .create()

        val footer = LinearLayout(context)
        footer.orientation = LinearLayout.HORIZONTAL
        footer.gravity = Gravity.END

        val cancelButton = MaterialButton(context)
        cancelButton.text = "Cancel"
        cancelButton.isAllCaps = false
        cancelButton.cornerRadius = UiThemeKit.dp(context, 14)
        cancelButton.minHeight = UiThemeKit.dp(context, 38)
        cancelButton.insetTop = 0
        cancelButton.insetBottom = 0
        cancelButton.backgroundTintList = ColorStateList.valueOf(theme.surface)
        cancelButton.setTextColor(theme.accent)
        cancelButton.strokeWidth = UiThemeKit.dp(context, 1)
        cancelButton.setStrokeColor(
            ColorStateList.valueOf(UiThemeKit.hairline(theme.mutedText)),
        )
        cancelButton.setOnClickListener(
            {
                dialog.dismiss()
            },
        )
        footer.addView(
            cancelButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                UiThemeKit.dp(context, 38),
            ),
        )

        val deleteButton = MaterialButton(context)
        deleteButton.text = "Delete"
        deleteButton.isAllCaps = false
        deleteButton.cornerRadius = UiThemeKit.dp(context, 14)
        deleteButton.minHeight = UiThemeKit.dp(context, 38)
        deleteButton.insetTop = 0
        deleteButton.insetBottom = 0
        deleteButton.backgroundTintList = ColorStateList.valueOf(theme.accent)
        deleteButton.setTextColor(UiThemeKit.contrastColor(theme.accent))
        deleteButton.setOnClickListener(
            {
                dialog.dismiss()
                onDelete(mode)
            },
        )
        val deleteParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            UiThemeKit.dp(context, 38),
        )
        deleteParams.marginStart = UiThemeKit.dp(context, 8)
        footer.addView(deleteButton, deleteParams)

        card.addView(footer, UiThemeKit.matchWrap(context, topDp = 16))
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.show()
    }

    private fun createModeId(existingIds: Set<String>): String
    {
        val timestamp = System.currentTimeMillis()
        var candidate = "m_$timestamp"
        var suffix = 1
        while (candidate in existingIds)
        {
            candidate = "m_${timestamp}_$suffix"
            suffix += 1
        }
        return candidate
    }

    private fun styleEditText(context: Context, theme: WidgetTheme, input: EditText)
    {
        input.setTextColor(theme.text)
        input.setHintTextColor(theme.mutedText)
        input.textSize = 14f
        input.setPadding(
            UiThemeKit.dp(context, 12),
            UiThemeKit.dp(context, 10),
            UiThemeKit.dp(context, 12),
            UiThemeKit.dp(context, 10),
        )
        input.background = UiThemeKit.roundedBackground(
            theme.surface,
            12,
            context.resources.displayMetrics.density,
        )
    }
}
