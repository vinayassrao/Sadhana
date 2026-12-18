package com.vinay.routine.weekly_routine_widget

import org.json.JSONException
import org.json.JSONObject
import kotlin.math.roundToInt

data class WidgetTheme(
    val themeId: String,
    val palette: ThemePalette,
    val photoPath: String? = null,
    val widgetPhotoPath: String? = null,
    val scrimOpacity: Float = DEFAULT_SCRIM_OPACITY,
    val blurRadius: Int = DEFAULT_BLUR_RADIUS,
)
{
    init
    {
        require(scrimOpacity.isFinite())
        require(scrimOpacity in MIN_SCRIM_OPACITY..MAX_SCRIM_OPACITY)
        require(blurRadius in MIN_BLUR_RADIUS..MAX_BLUR_RADIUS)
    }

    val background: Int
        get() = palette.background

    val surface: Int
        get() = palette.surface

    val text: Int
        get() = palette.text

    val mutedText: Int
        get() = palette.mutedText

    val accent: Int
        get() = palette.accent

    val secondaryAccent: Int
        get() = palette.secondaryAccent

    val tertiaryAccent: Int
        get() = palette.tertiaryAccent

    val usesGalleryPhoto: Boolean
        get() = themeId == GALLERY_THEME_ID &&
            !photoPath.isNullOrEmpty() &&
            !widgetPhotoPath.isNullOrEmpty()

    fun withScrimOpacity(value: Float): WidgetTheme
    {
        return copy(scrimOpacity = value.coerceIn(MIN_SCRIM_OPACITY, MAX_SCRIM_OPACITY))
    }

    fun withBlurRadius(value: Int): WidgetTheme
    {
        return copy(blurRadius = value.coerceIn(MIN_BLUR_RADIUS, MAX_BLUR_RADIUS))
    }

    fun withAccent(accentColor: Int): WidgetTheme
    {
        return copy(palette = palette.copy(accent = accentColor))
    }

    fun toJson(): String
    {
        val json = JSONObject()
        json.put("themeId", themeId)
        json.put("photoPath", photoPath)
        json.put("widgetPhotoPath", widgetPhotoPath)
        json.put("scrimOpacity", scrimOpacity)
        json.put("blurRadius", blurRadius)
        json.put("background", palette.background)
        json.put("surface", palette.surface)
        json.put("text", palette.text)
        json.put("mutedText", palette.mutedText)
        json.put("accent", palette.accent)
        json.put("secondaryAccent", palette.secondaryAccent)
        json.put("tertiaryAccent", palette.tertiaryAccent)
        json.put("isDark", palette.isDark)
        return json.toString()
    }

    companion object
    {
        const val GALLERY_THEME_ID = "gallery_photo"
        const val DEFAULT_SCRIM_OPACITY = 0.52f
        const val MIN_SCRIM_OPACITY = 0.20f
        const val MAX_SCRIM_OPACITY = 0.85f
        const val DEFAULT_BLUR_RADIUS = 18
        const val MIN_BLUR_RADIUS = 6
        const val MAX_BLUR_RADIUS = 32

        fun initial(): WidgetTheme
        {
            val palette = ThemeCatalog.curatedThemes.first()
            return WidgetTheme(palette.id, palette)
        }

        fun read(raw: String?): WidgetTheme
        {
            val json = if (raw.isNullOrEmpty())
            {
                JSONObject()
            }
            else
            {
                try
                {
                    JSONObject(raw)
                }
                catch (_: JSONException)
                {
                    JSONObject()
                }
            }
            val requestedId = json.optString("themeId", "")
            val fallback = ThemeCatalog.paletteFor(requestedId)
            val photoPath = json.optString("photoPath").takeIf(
                {
                    path -> path.isNotEmpty()
                },
            )
            val widgetPhotoPath = json.optString("widgetPhotoPath")
                .takeIf(
                    {
                        path -> path.isNotEmpty()
                    },
                )
            val galleryTheme = requestedId == GALLERY_THEME_ID &&
                !photoPath.isNullOrEmpty() &&
                !widgetPhotoPath.isNullOrEmpty()
            val themeId = if (galleryTheme) GALLERY_THEME_ID else fallback.id
            val palette = ThemePalette(
                id = themeId,
                name = if (galleryTheme) "Gallery Photo" else fallback.name,
                isDark = json.optBoolean("isDark", fallback.isDark),
                background = json.optInt("background", fallback.background),
                surface = json.optInt("surface", fallback.surface),
                text = json.optInt("text", fallback.text),
                mutedText = json.optInt("mutedText", fallback.mutedText),
                accent = json.optInt("accent", fallback.accent),
                secondaryAccent = json.optInt(
                    "secondaryAccent",
                    fallback.secondaryAccent,
                ),
                tertiaryAccent = json.optInt(
                    "tertiaryAccent",
                    fallback.tertiaryAccent,
                ),
            )
            val parsedScrim = json.optDouble(
                "scrimOpacity",
                DEFAULT_SCRIM_OPACITY.toDouble(),
            )
            val scrim = if (parsedScrim.isFinite())
            {
                parsedScrim.toFloat().coerceIn(MIN_SCRIM_OPACITY, MAX_SCRIM_OPACITY)
            }
            else
            {
                DEFAULT_SCRIM_OPACITY
            }
            val blurKey = if (json.has("blurRadius"))
            {
                "blurRadius"
            }
            else
            {
                "glassBlur"
            }
            val parsedBlur = json.optDouble(blurKey, DEFAULT_BLUR_RADIUS.toDouble())
            val storedBlur = if (parsedBlur.isFinite()) parsedBlur.roundToInt() else
            {
                DEFAULT_BLUR_RADIUS
            }
            return WidgetTheme(
                themeId = themeId,
                palette = palette,
                photoPath = if (galleryTheme) photoPath else null,
                widgetPhotoPath = if (galleryTheme) widgetPhotoPath else null,
                scrimOpacity = scrim,
                blurRadius = storedBlur.coerceIn(MIN_BLUR_RADIUS, MAX_BLUR_RADIUS),
            )
        }
    }
}
