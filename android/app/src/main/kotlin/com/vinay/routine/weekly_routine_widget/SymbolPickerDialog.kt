package com.vinay.routine.weekly_routine_widget

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.button.MaterialButton
import java.util.Locale

object SymbolPickerDialog
{
    private data class Item(
        val key: String,
        val label: String,
    )

    fun show(
        context: Context,
        theme: WidgetTheme,
        selectedSymbolKey: String,
        styleEditText: (EditText) -> Unit,
        onSelected: (String) -> Unit,
    )
    {
        val featuredKeys = WidgetIconRenderer.featuredSymbolKeys
        val density = context.resources.displayMetrics.density
        val pickerRoot = LinearLayout(context)
        pickerRoot.orientation = LinearLayout.VERTICAL
        pickerRoot.setPadding(dp(context, 16), dp(context, 12), dp(context, 16), dp(context, 8))
        pickerRoot.background = UiThemeKit.roundedBackground(theme.background, 20, density)
        val title = TextView(context)
        title.text = "Choose a symbol"
        title.textSize = 18f
        title.setTextColor(theme.text)
        title.setTypeface(title.typeface, Typeface.BOLD)
        pickerRoot.addView(title, UiThemeKit.matchWrap(context))

        val searchInput = EditText(context)
        searchInput.hint = "Search symbols..."
        searchInput.inputType = InputType.TYPE_CLASS_TEXT
        styleEditText(searchInput)
        pickerRoot.addView(searchInput, UiThemeKit.matchWrap(context, topDp = 10))

        val filterScroll = HorizontalScrollView(context)
        filterScroll.isHorizontalScrollBarEnabled = false
        val filterRow = LinearLayout(context)
        filterRow.orientation = LinearLayout.HORIZONTAL
        filterScroll.addView(
            filterRow,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        pickerRoot.addView(filterScroll, UiThemeKit.matchWrap(context, topDp = 12))

        val gridScroll = ScrollView(context)
        gridScroll.isVerticalScrollBarEnabled = false
        val grid = LinearLayout(context)
        grid.orientation = LinearLayout.VERTICAL
        gridScroll.addView(
            grid,
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        val availableGridHeight = context.resources.displayMetrics.heightPixels
            .minus(dp(context, 210))
            .coerceAtLeast(dp(context, 180))
            .coerceAtMost(dp(context, 420))
        val gridScrollParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            availableGridHeight,
        )
        gridScrollParams.topMargin = dp(context, 10)
        pickerRoot.addView(gridScroll, gridScrollParams)

        val dialog = AlertDialog.Builder(context)
            .setView(pickerRoot)
            .create()
        val footer = LinearLayout(context)
        footer.orientation = LinearLayout.HORIZONTAL
        footer.gravity = Gravity.END
        val cancelButton = MaterialButton(context)
        cancelButton.text = "Cancel"
        cancelButton.isAllCaps = false
        cancelButton.cornerRadius = dp(context, 14)
        cancelButton.minHeight = dp(context, 38)
        cancelButton.insetTop = 0
        cancelButton.insetBottom = 0
        cancelButton.backgroundTintList = ColorStateList.valueOf(theme.surface)
        cancelButton.setTextColor(theme.accent)
        cancelButton.strokeWidth = dp(context, 1)
        cancelButton.setStrokeColor(ColorStateList.valueOf(UiThemeKit.hairline(theme.mutedText)))
        cancelButton.setOnClickListener(
            {
                dialog.dismiss()
            },
        )
        footer.addView(
            cancelButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                dp(context, 38),
            ),
        )
        pickerRoot.addView(footer, UiThemeKit.matchWrap(context, topDp = 10))
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        var featuredSelected = selectedSymbolKey in featuredKeys ||
            SymbolCatalog.byKey(selectedSymbolKey) == null
        var selectedCategory = if (featuredSelected)
        {
            null
        }
        else
        {
            SymbolCatalog.byKey(selectedSymbolKey)?.category
        }
        val filterOptions = ArrayList<Pair<String, SymbolCategory?>>()
        filterOptions.add("Featured" to null)
        for (category in SymbolCategory.values())
        {
            filterOptions.add(
                category.name.lowercase(Locale.ROOT).replaceFirstChar(
                    {
                        character -> character.uppercase()
                    },
                ) to category,
            )
        }

        fun renderPicker()
        {
            filterRow.removeAllViews()
            for ((label, category) in filterOptions)
            {
                val selected = if (category == null)
                {
                    featuredSelected
                }
                else
                {
                    !featuredSelected && category == selectedCategory
                }
                val pill = TextView(context)
                pill.text = label
                pill.gravity = Gravity.CENTER
                pill.textSize = 12f
                pill.setPadding(dp(context, 12), 0, dp(context, 12), 0)
                pill.setTextColor(
                    if (selected) UiThemeKit.contrastColor(theme.accent) else theme.mutedText,
                )
                pill.background = pillBackground(context, theme, selected)
                pill.isClickable = true
                pill.isFocusable = true
                pill.setOnClickListener(
                    {
                        if (category == null)
                        {
                            featuredSelected = true
                            selectedCategory = null
                        }
                        else
                        {
                            featuredSelected = false
                            selectedCategory = category
                        }
                        renderPicker()
                    },
                )
                val pillParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    dp(context, 34),
                )
                if (filterRow.childCount > 0)
                {
                    pillParams.marginStart = dp(context, 6)
                }
                filterRow.addView(pill, pillParams)
            }

            val query = searchInput.text.toString()
            val symbols = if (featuredSelected && query.isBlank())
            {
                featuredKeys.map(
                    {
                        key ->
                        Item(
                            key,
                            SymbolCatalog.byKey(key)?.label ?: builtInSymbolLabel(key),
                        )
                    },
                )
            }
            else
            {
                SymbolCatalog.search(
                    query,
                    if (featuredSelected) null else selectedCategory,
                ).map(
                    {
                        symbol -> Item(symbol.key, symbol.label)
                    },
                )
            }
            renderSymbolGrid(context, theme, selectedSymbolKey, grid, symbols, dialog, onSelected)
        }

        searchInput.doAfterTextChanged(
            {
                renderPicker()
            },
        )
        renderPicker()
        dialog.show()
    }

    private fun renderSymbolGrid(
        context: Context,
        theme: WidgetTheme,
        selectedSymbolKey: String,
        grid: LinearLayout,
        symbols: List<Item>,
        dialog: AlertDialog,
        onSelected: (String) -> Unit,
    )
    {
        grid.removeAllViews()
        var index = 0
        while (index < symbols.size)
        {
            val row = LinearLayout(context)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            for (column in 0 until 4)
            {
                val cell = if (index < symbols.size)
                {
                    symbolPickerTile(
                        context,
                        theme,
                        selectedSymbolKey,
                        symbols[index],
                        dialog,
                        onSelected,
                    )
                }
                else
                {
                    View(context)
                }
                val cellParams = LinearLayout.LayoutParams(0, dp(context, 94), 1f)
                if (column > 0)
                {
                    cellParams.marginStart = dp(context, 6)
                }
                row.addView(cell, cellParams)
                index += 1
            }
            grid.addView(
                row,
                UiThemeKit.matchWrap(context, topDp = if (grid.childCount == 0) 0 else 6),
            )
        }
    }

    private fun symbolPickerTile(
        context: Context,
        theme: WidgetTheme,
        selectedSymbolKey: String,
        item: Item,
        dialog: AlertDialog,
        onSelected: (String) -> Unit,
    ): LinearLayout
    {
        val selected = item.key == selectedSymbolKey
        val tile = LinearLayout(context)
        tile.orientation = LinearLayout.VERTICAL
        tile.gravity = Gravity.CENTER
        tile.setPadding(dp(context, 3), dp(context, 5), dp(context, 3), dp(context, 4))
        tile.background = tileBackground(context, theme, selected)
        tile.isClickable = true
        tile.isFocusable = true
        val badge = ImageView(context)
        badge.contentDescription = item.label
        badge.setImageBitmap(
            WidgetIconRenderer.symbolBadgeBitmap(
                context,
                item.key,
                theme,
                selected,
                sizeDp = 36,
                iconDp = 18,
            ),
        )
        tile.addView(badge, LinearLayout.LayoutParams(dp(context, 36), dp(context, 36)))
        val label = TextView(context)
        label.text = item.label
        label.textSize = 10f
        label.gravity = Gravity.CENTER
        label.setTextColor(if (selected) theme.accent else theme.text)
        label.maxLines = 1
        label.ellipsize = TextUtils.TruncateAt.END
        val labelParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        labelParams.topMargin = dp(context, 3)
        tile.addView(label, labelParams)
        tile.setOnClickListener(
            {
                onSelected(item.key)
                dialog.dismiss()
            },
        )
        return tile
    }

    private fun pillBackground(
        context: Context,
        theme: WidgetTheme,
        selected: Boolean,
    ): GradientDrawable
    {
        val background = GradientDrawable()
        background.shape = GradientDrawable.RECTANGLE
        background.cornerRadius = dp(context, 17).toFloat()
        background.setColor(if (selected) theme.accent else theme.surface)
        if (!selected)
        {
            background.setStroke(dp(context, 1), UiThemeKit.hairline(theme.mutedText))
        }
        return background
    }

    private fun tileBackground(
        context: Context,
        theme: WidgetTheme,
        selected: Boolean,
    ): GradientDrawable
    {
        val background = GradientDrawable()
        background.shape = GradientDrawable.RECTANGLE
        background.cornerRadius = dp(context, 12).toFloat()
        background.setColor(theme.surface)
        background.setStroke(
            if (selected) dp(context, 2) else dp(context, 1),
            if (selected) theme.accent else UiThemeKit.hairline(theme.mutedText),
        )
        return background
    }

    fun labelFor(key: String): String
    {
        return SymbolCatalog.byKey(key)?.label ?: builtInSymbolLabel(key)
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

    private fun dp(context: Context, value: Int): Int
    {
        return UiThemeKit.dp(context, value)
    }
}
