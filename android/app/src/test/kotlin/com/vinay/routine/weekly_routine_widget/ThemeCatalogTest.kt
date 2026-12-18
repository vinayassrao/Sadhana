package com.vinay.routine.weekly_routine_widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Test

class ThemeCatalogTest
{
    @Test
    fun exposesAllCuratedThemesInOrder()
    {
        assertEquals(
            listOf(
                "Solar Ember",
                "Electric Iris",
                "Porcelain Bloom",
                "Jade Sanctuary",
                "Glacier Sky",
                "Crimson Velvet",
                "Aurora Lotus",
                "Sandstone Temple",
                "Midnight Ocean",
                "Sakura Silk",
                "Cyber Moss",
            ),
            ThemeCatalog.curatedThemes.take(11).map(
                {
                    palette -> palette.name
                },
            ),
        )
    }

    @Test
    fun exposesThirtyOneUniqueThemesWithExpectedLightAndDarkCounts()
    {
        val themes = ThemeCatalog.curatedThemes

        assertEquals(31, themes.size)
        assertEquals(
            31,
            themes.map(
                {
                    palette -> palette.id
                },
            ).toSet().size,
        )
        assertEquals(
            17,
            themes.count(
                {
                    palette -> palette.isDark
                },
            ),
        )
        assertEquals(
            14,
            themes.count(
                {
                    palette -> !palette.isDark
                },
            ),
        )
        assertEquals(0xffc81d25.toInt(), ThemeCatalog.paletteFor("sacred_kumkum").accent)
    }

    @Test
    fun emptyPhotoSamplesUseTheFallbackPalette()
    {
        val fallback = ThemeCatalog.paletteFor("jade_sanctuary")
        assertSame(fallback, ThemeCatalog.photoPaletteFromSamples(emptyList(), fallback))
    }

    @Test
    fun photoSamplesProduceAContrastingGalleryPalette()
    {
        val fallback = ThemeCatalog.curatedThemes.first()
        val extracted = ThemeCatalog.photoPaletteFromSamples(
            listOf(0xffcc3322.toInt(), 0xff2255cc.toInt(), 0xfff0d090.toInt()),
            fallback,
        )

        assertEquals(WidgetTheme.GALLERY_THEME_ID, extracted.id)
        assertNotEquals(fallback.accent, extracted.accent)
        assertEquals(0xffffffff.toInt(), extracted.text)
    }
}
