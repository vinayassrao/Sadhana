package com.vinay.routine.weekly_routine_widget

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.GradientDrawable
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.slider.Slider
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class MainActivity : AppCompatActivity()
{
    private lateinit var preview: WidgetPreviewView
    private lateinit var scrimSlider: Slider
    private lateinit var blurSlider: Slider
    private var theme = WidgetTheme.initial()

    private val photoPicker = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    )
    {
        uri ->
        if (uri != null)
        {
            try
            {
                theme = importGalleryPhoto(uri)
                persistTheme()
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

    override fun onCreate(savedInstanceState: Bundle?)
    {
        super.onCreate(savedInstanceState)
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
        }
        theme = WidgetTheme.read(
            SharedPrefsKeyValueStore(this, SchemaKeys.PREFS_NAME)
                .readString(SchemaKeys.KEY_THEME),
        )
        buildStudio()
        renderStudio()
    }

    private fun buildStudio()
    {
        val scroll = ScrollView(this)
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        val padding = dp(20)
        content.setPadding(padding, padding, padding, padding)

        content.addView(
            label("Widget Theme & Photo Studio", 24f, true),
            matchWrap(),
        )
        content.addView(
            label("Live 4×4 preview", 14f, false),
            matchWrap(top = 12),
        )
        preview = WidgetPreviewView(this)
        content.addView(preview, LinearLayout.LayoutParams(matchWidth(), dp(300)))

        content.addView(label("Curated themes", 18f, true), matchWrap(top = 20))
        val themes = ThemeCatalog.curatedThemes
        var index = 0
        while (index < themes.size)
        {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.weightSum = 2f
            val first = themes[index]
            row.addView(themeCard(first), weightedCardParams())
            if (index + 1 < themes.size)
            {
                row.addView(themeCard(themes[index + 1]), weightedCardParams())
            }
            else
            {
                row.addView(View(this), weightedCardParams())
            }
            content.addView(row, matchWrap(top = 8))
            index += 2
        }

        val choosePhoto = MaterialButton(this)
        choosePhoto.text = "Choose Gallery Photo"
        choosePhoto.setOnClickListener(
            {
                photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
        )
        content.addView(choosePhoto, matchWrap(top = 20))

        content.addView(label("Photo Scrim Contrast", 15f, true), matchWrap(top = 12))
        scrimSlider = slider(
            WidgetTheme.MIN_SCRIM_OPACITY * 100f,
            WidgetTheme.MAX_SCRIM_OPACITY * 100f,
            theme.scrimOpacity * 100f,
            1f,
        )
        scrimSlider.addOnChangeListener(
            {
                _, value, fromUser ->
                if (fromUser)
                {
                    theme = theme.withScrimOpacity(value / 100f)
                    persistTheme()
                    renderStudio()
                }
            },
        )
        content.addView(scrimSlider, matchWrap())

        content.addView(label("Widget Glass Blur", 15f, true), matchWrap(top = 8))
        blurSlider = slider(
            WidgetTheme.MIN_BLUR_RADIUS.toFloat(),
            WidgetTheme.MAX_BLUR_RADIUS.toFloat(),
            theme.blurRadius.toFloat(),
            1f,
        )
        blurSlider.addOnChangeListener(
            {
                _, value, fromUser ->
                if (fromUser)
                {
                    theme = theme.withBlurRadius(value.toInt())
                    persistTheme()
                    renderStudio()
                }
            },
        )
        content.addView(blurSlider, matchWrap())

        val removePhoto = MaterialButton(this)
        removePhoto.text = "Remove Photo"
        removePhoto.setOnClickListener(
            {
                removeGalleryPhoto()
            },
        )
        content.addView(removePhoto, matchWrap(top = 8))

        scroll.addView(content)
        setContentView(scroll)
    }

    private fun themeCard(palette: ThemePalette): MaterialCardView
    {
        val card = MaterialCardView(this)
        card.radius = dp(14).toFloat()
        card.cardElevation = dp(2).toFloat()
        card.setCardBackgroundColor(palette.surface)
        val layout = LinearLayout(this)
        layout.gravity = android.view.Gravity.CENTER_VERTICAL
        layout.orientation = LinearLayout.HORIZONTAL
        layout.setPadding(dp(10), 0, dp(8), 0)
        val swatch = View(this)
        val swatchBackground = GradientDrawable()
        swatchBackground.shape = GradientDrawable.OVAL
        swatchBackground.setColor(palette.accent)
        swatch.background = swatchBackground
        layout.addView(
            swatch,
            LinearLayout.LayoutParams(dp(8), dp(32)),
        )
        val title = TextView(this)
        title.text = palette.name
        title.setTextColor(palette.text)
        title.textSize = 12f
        title.setPadding(dp(8), 0, 0, 0)
        layout.addView(title, LinearLayout.LayoutParams(0, matchHeight(), 1f))
        card.addView(layout)
        card.setOnClickListener(
            {
                theme = WidgetTheme(
                    themeId = palette.id,
                    palette = palette,
                    scrimOpacity = theme.scrimOpacity,
                    blurRadius = theme.blurRadius,
                )
                persistTheme()
                renderStudio()
            },
        )
        return card
    }

    private fun label(text: String, size: Float, bold: Boolean): TextView
    {
        val view = TextView(this)
        view.text = text
        view.textSize = size
        view.setTextColor(ContextCompat.getColor(this, R.color.studio_text))
        if (bold)
        {
            view.setTypeface(view.typeface, android.graphics.Typeface.BOLD)
        }
        return view
    }

    private fun slider(from: Float, to: Float, value: Float, step: Float): Slider
    {
        val slider = Slider(this)
        slider.valueFrom = from
        slider.valueTo = to
        slider.stepSize = step
        slider.value = value.coerceIn(from, to)
        return slider
    }

    private fun persistTheme()
    {
        SharedPrefsKeyValueStore(this, SchemaKeys.PREFS_NAME)
            .writeString(SchemaKeys.KEY_THEME, theme.toJson())
        RoutineWidgetProvider.refreshAll(this)
    }

    private fun renderStudio()
    {
        scrimSlider.value = theme.scrimOpacity * 100f
        blurSlider.value = theme.blurRadius.toFloat()
        preview.update(theme, WidgetPhotoRenderer.render(theme))
    }

    private fun importGalleryPhoto(uri: android.net.Uri): WidgetTheme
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
        while (bounds.outWidth / sampleSize > 640 || bounds.outHeight / sampleSize > 640)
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
                    if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 86, output))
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
        val paths = listOfNotNull(theme.photoPath, theme.widgetPhotoPath)
        val directory = File(filesDir, "theme").canonicalFile
        for (path in paths)
        {
            try
            {
                val file = File(path).canonicalFile
                if (file.parentFile == directory && file.exists() && !file.delete())
                {
                    throw IOException("Could not delete a stored photo")
                }
            }
            catch (error: IOException)
            {
                Toast.makeText(this, error.message, Toast.LENGTH_LONG).show()
                return
            }
        }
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
        persistTheme()
        renderStudio()
    }

    private fun dp(value: Int): Int
    {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun matchWidth(): Int
    {
        return LinearLayout.LayoutParams.MATCH_PARENT
    }

    private fun matchHeight(): Int
    {
        return LinearLayout.LayoutParams.MATCH_PARENT
    }

    private fun matchWrap(top: Int = 0): LinearLayout.LayoutParams
    {
        val params = LinearLayout.LayoutParams(matchWidth(), LinearLayout.LayoutParams.WRAP_CONTENT)
        params.topMargin = dp(top)
        return params
    }

    private fun weightedCardParams(): LinearLayout.LayoutParams
    {
        val params = LinearLayout.LayoutParams(0, dp(56), 1f)
        params.marginEnd = dp(8)
        return params
    }
}
