package com.vinay.routine.weekly_routine_widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetThemeTest
{
    @Test
    fun jsonRoundTripPreservesThemeAndBlurRadius()
    {
        val palette = ThemeCatalog.paletteFor("midnight_ocean")
        val theme = WidgetTheme(
            themeId = palette.id,
            palette = palette,
            scrimOpacity = 0.63f,
            blurRadius = 27,
        )
        val restored = WidgetTheme.read(theme.toJson())

        assertEquals(palette.id, restored.themeId)
        assertEquals(palette, restored.palette)
        assertEquals(0.63f, restored.scrimOpacity)
        assertEquals(27, restored.blurRadius)
        assertNull(restored.widgetPhotoPath)
    }

    @Test
    fun legacyGlassBlurIsReadAndClamped()
    {
        val restored = WidgetTheme.read(
            """{"themeId":"solar_ember","glassBlur":40,"scrimOpacity":0.1}""",
        )

        assertEquals(WidgetTheme.MAX_BLUR_RADIUS, restored.blurRadius)
        assertEquals(WidgetTheme.MIN_SCRIM_OPACITY, restored.scrimOpacity)
    }

    @Test
    fun withAccentChangesOnlyThePaletteAccent()
    {
        val palette = ThemeCatalog.paletteFor("midnight_ocean")
        val theme = WidgetTheme(
            themeId = palette.id,
            palette = palette,
            scrimOpacity = 0.63f,
            blurRadius = 27,
        )
        val updated = theme.withAccent(0xfff43f5e.toInt())

        assertEquals(0xfff43f5e.toInt(), updated.accent)
        assertEquals(theme.palette.copy(accent = updated.accent), updated.palette)
        assertEquals(theme.themeId, updated.themeId)
        assertEquals(theme.scrimOpacity, updated.scrimOpacity)
        assertEquals(theme.blurRadius, updated.blurRadius)
    }

    @Test
    fun zeroBlurRadiusIsValidAndPreserved()
    {
        val palette = ThemeCatalog.paletteFor("midnight_ocean")
        val theme = WidgetTheme(
            themeId = palette.id,
            palette = palette,
            blurRadius = 0,
        )

        assertEquals(0, theme.blurRadius)
        assertEquals(0, theme.withBlurRadius(0).blurRadius)
    }
}
