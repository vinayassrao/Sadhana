package com.vinay.routine.weekly_routine_widget

import android.graphics.Color
import org.json.JSONObject

data class WidgetTheme(
    val background: Int,
    val surface: Int,
    val text: Int,
    val mutedText: Int,
    val accent: Int,
    val secondaryAccent: Int,
    val tertiaryAccent: Int,
    val scrimOpacity: Float,
    val widgetPhotoPath: String?,
)
{
    companion object
    {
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
                catch (_: Exception)
                {
                    JSONObject()
                }
            }
            val fallback = WidgetTheme(
                background = Color.rgb(10, 8, 16),
                surface = Color.rgb(26, 20, 38),
                text = Color.rgb(249, 247, 252),
                mutedText = Color.rgb(170, 163, 180),
                accent = Color.rgb(255, 107, 53),
                secondaryAccent = Color.rgb(255, 184, 77),
                tertiaryAccent = Color.rgb(255, 62, 127),
                scrimOpacity = 0.52f,
                widgetPhotoPath = null,
            )
            val themeId = json.optString("themeId")
            return WidgetTheme(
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
                scrimOpacity = json.optDouble("scrimOpacity", 0.52)
                    .toFloat()
                    .coerceIn(0.20f, 0.85f),
                widgetPhotoPath = if (themeId == "gallery_photo")
                {
                    json.optString("widgetPhotoPath").takeIf(
                        {
                            path -> path.isNotEmpty()
                        },
                    )
                }
                else
                {
                    null
                },
            )
        }
    }
}
