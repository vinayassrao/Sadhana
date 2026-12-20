package com.vinay.routine.weekly_routine_widget

import org.junit.Assert.assertEquals
import org.junit.Test

class UiThemeKitTest
{
    @Test
    fun contrastColorReturnsDarkTextOnBrightBackground()
    {
        assertEquals(0xFF111827.toInt(), UiThemeKit.contrastColor(0xFFFFFFFF.toInt()))
        assertEquals(0xFF111827.toInt(), UiThemeKit.contrastColor(0xFFF5E6C8.toInt()))
    }

    @Test
    fun contrastColorReturnsWhiteTextOnDarkBackground()
    {
        assertEquals(0xFFFFFFFF.toInt(), UiThemeKit.contrastColor(0xFF000000.toInt()))
        assertEquals(0xFFFFFFFF.toInt(), UiThemeKit.contrastColor(0xFF1E293B.toInt()))
        assertEquals(0xFFFFFFFF.toInt(), UiThemeKit.contrastColor(0xFF9A3412.toInt()))
    }

    @Test
    fun relativeLuminanceMatchesBlackAndWhiteEndpoints()
    {
        assertEquals(0.0, UiThemeKit.relativeLuminance(0xFF000000.toInt()), 0.0001)
        assertEquals(1.0, UiThemeKit.relativeLuminance(0xFFFFFFFF.toInt()), 0.0001)
    }
}
