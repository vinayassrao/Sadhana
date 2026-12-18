package com.vinay.routine.weekly_routine_widget

import android.graphics.Bitmap
import kotlin.math.roundToInt

data class ThemePalette(
    val id: String,
    val name: String,
    val isDark: Boolean,
    val background: Int,
    val surface: Int,
    val text: Int,
    val mutedText: Int,
    val accent: Int,
    val secondaryAccent: Int,
    val tertiaryAccent: Int,
)

object ThemeCatalog
{
    val curatedThemes = listOf(
        ThemePalette(
            id = "solar_ember",
            name = "Solar Ember",
            isDark = true,
            background = 0xff0a0810.toInt(),
            surface = 0xff1a1426.toInt(),
            text = 0xfff9f7fc.toInt(),
            mutedText = 0xffaaa3b4.toInt(),
            accent = 0xffff6b35.toInt(),
            secondaryAccent = 0xffffb84d.toInt(),
            tertiaryAccent = 0xffff3e7f.toInt(),
        ),
        ThemePalette(
            id = "electric_iris",
            name = "Electric Iris",
            isDark = true,
            background = 0xff080914.toInt(),
            surface = 0xff14162c.toInt(),
            text = 0xfff7f7ff.toInt(),
            mutedText = 0xffa3a4ba.toInt(),
            accent = 0xff8b5cf6.toInt(),
            secondaryAccent = 0xff38bdf8.toInt(),
            tertiaryAccent = 0xffec4899.toInt(),
        ),
        ThemePalette(
            id = "porcelain_bloom",
            name = "Porcelain Bloom",
            isDark = false,
            background = 0xfff7f4f1.toInt(),
            surface = 0xffffffff.toInt(),
            text = 0xff181622.toInt(),
            mutedText = 0xff686572.toInt(),
            accent = 0xfff43f5e.toInt(),
            secondaryAccent = 0xffea580c.toInt(),
            tertiaryAccent = 0xff9333ea.toInt(),
        ),
        ThemePalette(
            id = "jade_sanctuary",
            name = "Jade Sanctuary",
            isDark = true,
            background = 0xff06110e.toInt(),
            surface = 0xff0e221c.toInt(),
            text = 0xfff2fbf6.toInt(),
            mutedText = 0xffa1b8ac.toInt(),
            accent = 0xff10b981.toInt(),
            secondaryAccent = 0xfffbbf24.toInt(),
            tertiaryAccent = 0xff06b6d4.toInt(),
        ),
        ThemePalette(
            id = "glacier_sky",
            name = "Glacier Sky",
            isDark = false,
            background = 0xffeef5fb.toInt(),
            surface = 0xffffffff.toInt(),
            text = 0xff0f172a.toInt(),
            mutedText = 0xff526176.toInt(),
            accent = 0xff2563eb.toInt(),
            secondaryAccent = 0xff0284c7.toInt(),
            tertiaryAccent = 0xff7c3aed.toInt(),
        ),
        ThemePalette(
            id = "crimson_velvet",
            name = "Crimson Velvet",
            isDark = true,
            background = 0xff12070c.toInt(),
            surface = 0xff26101a.toInt(),
            text = 0xfffff5f7.toInt(),
            mutedText = 0xffbfa6af.toInt(),
            accent = 0xfff43f5e.toInt(),
            secondaryAccent = 0xfffbbf24.toInt(),
            tertiaryAccent = 0xffc026d3.toInt(),
        ),
        ThemePalette(
            id = "aurora_lotus",
            name = "Aurora Lotus",
            isDark = true,
            background = 0xff0d0716.toInt(),
            surface = 0xff1d1230.toInt(),
            text = 0xfffbf5ff.toInt(),
            mutedText = 0xffb5a5c8.toInt(),
            accent = 0xffe879f9.toInt(),
            secondaryAccent = 0xff2dd4bf.toInt(),
            tertiaryAccent = 0xff818cf8.toInt(),
        ),
        ThemePalette(
            id = "sandstone_temple",
            name = "Sandstone Temple",
            isDark = false,
            background = 0xfff6efe6.toInt(),
            surface = 0xfffffdf9.toInt(),
            text = 0xff241a12.toInt(),
            mutedText = 0xff76685b.toInt(),
            accent = 0xffd97706.toInt(),
            secondaryAccent = 0xffc2410c.toInt(),
            tertiaryAccent = 0xff92400e.toInt(),
        ),
        ThemePalette(
            id = "midnight_ocean",
            name = "Midnight Ocean",
            isDark = true,
            background = 0xff050e17.toInt(),
            surface = 0xff0d2033.toInt(),
            text = 0xfff2f9ff.toInt(),
            mutedText = 0xff9bb2c5.toInt(),
            accent = 0xff06b6d4.toInt(),
            secondaryAccent = 0xff38bdf8.toInt(),
            tertiaryAccent = 0xff34d399.toInt(),
        ),
        ThemePalette(
            id = "sakura_silk",
            name = "Sakura Silk",
            isDark = false,
            background = 0xfffdf2f6.toInt(),
            surface = 0xffffffff.toInt(),
            text = 0xff2a1520.toInt(),
            mutedText = 0xff795c69.toInt(),
            accent = 0xffec4899.toInt(),
            secondaryAccent = 0xffdb2777.toInt(),
            tertiaryAccent = 0xff9333ea.toInt(),
        ),
        ThemePalette(
            id = "cyber_moss",
            name = "Cyber Moss",
            isDark = true,
            background = 0xff0b100a.toInt(),
            surface = 0xff162015.toInt(),
            text = 0xfff4faf0.toInt(),
            mutedText = 0xffa8b69e.toInt(),
            accent = 0xff84cc16.toInt(),
            secondaryAccent = 0xff22c55e.toInt(),
            tertiaryAccent = 0xfff59e0b.toInt(),
        ),
        ThemePalette(
            id = "obsidian_signal",
            name = "Obsidian Signal",
            isDark = true,
            background = 0xff0b0b0d.toInt(),
            surface = 0xff16161a.toInt(),
            text = 0xfff6f6f8.toInt(),
            mutedText = 0xff9a9aa3.toInt(),
            accent = 0xffd94a2a.toInt(),
            secondaryAccent = 0xffff8a65.toInt(),
            tertiaryAccent = 0xfff4c7b8.toInt(),
        ),
        ThemePalette(
            id = "sacred_kumkum",
            name = "Sacred Kumkum",
            isDark = true,
            background = 0xff13080a.toInt(),
            surface = 0xff221013.toInt(),
            text = 0xfffff6f5.toInt(),
            mutedText = 0xffbc9e9f.toInt(),
            accent = 0xffc81d25.toInt(),
            secondaryAccent = 0xfff06a57.toInt(),
            tertiaryAccent = 0xffffc2a8.toInt(),
        ),
        ThemePalette(
            id = "espresso_bronze",
            name = "Espresso Bronze",
            isDark = true,
            background = 0xff110d0a.toInt(),
            surface = 0xff201813.toInt(),
            text = 0xfffaf4ee.toInt(),
            mutedText = 0xffb3a192.toInt(),
            accent = 0xffd98a3c.toInt(),
            secondaryAccent = 0xfff2b66d.toInt(),
            tertiaryAccent = 0xffb86b45.toInt(),
        ),
        ThemePalette(
            id = "graphite_mono",
            name = "Graphite Mono",
            isDark = true,
            background = 0xff0e0f11.toInt(),
            surface = 0xff1a1c20.toInt(),
            text = 0xfff5f6f7.toInt(),
            mutedText = 0xff989da6.toInt(),
            accent = 0xffe2e8f0.toInt(),
            secondaryAccent = 0xffaab4c0.toInt(),
            tertiaryAccent = 0xff75808e.toInt(),
        ),
        ThemePalette(
            id = "indigo_dusk",
            name = "Indigo Dusk",
            isDark = true,
            background = 0xff090b1a.toInt(),
            surface = 0xff131833.toInt(),
            text = 0xfff4f6ff.toInt(),
            mutedText = 0xff9ca5c7.toInt(),
            accent = 0xff6366f1.toInt(),
            secondaryAccent = 0xffa5b4fc.toInt(),
            tertiaryAccent = 0xffc4b5fd.toInt(),
        ),
        ThemePalette(
            id = "pine_sanctum",
            name = "Pine Sanctum",
            isDark = true,
            background = 0xff07100c.toInt(),
            surface = 0xff102019.toInt(),
            text = 0xfff1f9f4.toInt(),
            mutedText = 0xff98b0a3.toInt(),
            accent = 0xff22c55e.toInt(),
            secondaryAccent = 0xff86efac.toInt(),
            tertiaryAccent = 0xfffacc15.toInt(),
        ),
        ThemePalette(
            id = "amethyst_night",
            name = "Amethyst Night",
            isDark = true,
            background = 0xff0f0a17.toInt(),
            surface = 0xff1e142d.toInt(),
            text = 0xfff9f5ff.toInt(),
            mutedText = 0xffb2a3c7.toInt(),
            accent = 0xffa855f7.toInt(),
            secondaryAccent = 0xffd8b4fe.toInt(),
            tertiaryAccent = 0xfff0abfc.toInt(),
        ),
        ThemePalette(
            id = "copper_forge",
            name = "Copper Forge",
            isDark = true,
            background = 0xff110b08.toInt(),
            surface = 0xff221610.toInt(),
            text = 0xfffdf6f0.toInt(),
            mutedText = 0xffb8a295.toInt(),
            accent = 0xffea580c.toInt(),
            secondaryAccent = 0xfffb923c.toInt(),
            tertiaryAccent = 0xfffcd34d.toInt(),
        ),
        ThemePalette(
            id = "nordic_slate",
            name = "Nordic Slate",
            isDark = true,
            background = 0xff0b1117.toInt(),
            surface = 0xff15202b.toInt(),
            text = 0xfff2f7fc.toInt(),
            mutedText = 0xff96a8ba.toInt(),
            accent = 0xff38bdf8.toInt(),
            secondaryAccent = 0xff7dd3fc.toInt(),
            tertiaryAccent = 0xffcbd5e1.toInt(),
        ),
        ThemePalette(
            id = "velvet_plum",
            name = "Velvet Plum",
            isDark = true,
            background = 0xff120912.toInt(),
            surface = 0xff231223.toInt(),
            text = 0xfffdf4fd.toInt(),
            mutedText = 0xffb9a0b9.toInt(),
            accent = 0xffd946ef.toInt(),
            secondaryAccent = 0xfff0abfc.toInt(),
            tertiaryAccent = 0xffffc4e1.toInt(),
        ),
        ThemePalette(
            id = "warm_paper",
            name = "Warm Paper",
            isDark = false,
            background = 0xfff6f3ec.toInt(),
            surface = 0xfffffdf9.toInt(),
            text = 0xff171614.toInt(),
            mutedText = 0xff6e6a63.toInt(),
            accent = 0xffd94a2a.toInt(),
            secondaryAccent = 0xffe07a1f.toInt(),
            tertiaryAccent = 0xff8c5a3c.toInt(),
        ),
        ThemePalette(
            id = "ivory_saffron",
            name = "Ivory Saffron",
            isDark = false,
            background = 0xfffaf5ec.toInt(),
            surface = 0xfffffdf8.toInt(),
            text = 0xff231a10.toInt(),
            mutedText = 0xff786958.toInt(),
            accent = 0xffe07a1f.toInt(),
            secondaryAccent = 0xffd97706.toInt(),
            tertiaryAccent = 0xffb45309.toInt(),
        ),
        ThemePalette(
            id = "sage_linen",
            name = "Sage Linen",
            isDark = false,
            background = 0xffeef3ee.toInt(),
            surface = 0xfffafdf9.toInt(),
            text = 0xff162219.toInt(),
            mutedText = 0xff5a6d5e.toInt(),
            accent = 0xff15803d.toInt(),
            secondaryAccent = 0xff65a30d.toInt(),
            tertiaryAccent = 0xff0f766e.toInt(),
        ),
        ThemePalette(
            id = "terracotta_clay",
            name = "Terracotta Clay",
            isDark = false,
            background = 0xfff8f0eb.toInt(),
            surface = 0xfffffbf8.toInt(),
            text = 0xff261813.toInt(),
            mutedText = 0xff7a635a.toInt(),
            accent = 0xffc2410c.toInt(),
            secondaryAccent = 0xffd97706.toInt(),
            tertiaryAccent = 0xff9a3412.toInt(),
        ),
        ThemePalette(
            id = "lavender_chalk",
            name = "Lavender Chalk",
            isDark = false,
            background = 0xfff4f1fa.toInt(),
            surface = 0xfffdfcff.toInt(),
            text = 0xff1e172b.toInt(),
            mutedText = 0xff6a607d.toInt(),
            accent = 0xff7c3aed.toInt(),
            secondaryAccent = 0xffa78bfa.toInt(),
            tertiaryAccent = 0xffc026d3.toInt(),
        ),
        ThemePalette(
            id = "coastal_mist",
            name = "Coastal Mist",
            isDark = false,
            background = 0xffecf6f7.toInt(),
            surface = 0xfff9feff.toInt(),
            text = 0xff102329.toInt(),
            mutedText = 0xff546e75.toInt(),
            accent = 0xff0891b2.toInt(),
            secondaryAccent = 0xff06b6d4.toInt(),
            tertiaryAccent = 0xff2563eb.toInt(),
        ),
        ThemePalette(
            id = "matcha_cream",
            name = "Matcha Cream",
            isDark = false,
            background = 0xfff3f6ec.toInt(),
            surface = 0xfffcfdf9.toInt(),
            text = 0xff1c2314.toInt(),
            mutedText = 0xff646f58.toInt(),
            accent = 0xff65a30d.toInt(),
            secondaryAccent = 0xff15803d.toInt(),
            tertiaryAccent = 0xffca8a04.toInt(),
        ),
        ThemePalette(
            id = "nordic_frost",
            name = "Nordic Frost",
            isDark = false,
            background = 0xfff1f5f9.toInt(),
            surface = 0xffffffff.toInt(),
            text = 0xff0f172a.toInt(),
            mutedText = 0xff5b6b7f.toInt(),
            accent = 0xff475569.toInt(),
            secondaryAccent = 0xff64748b.toInt(),
            tertiaryAccent = 0xff0f766e.toInt(),
        ),
        ThemePalette(
            id = "rose_quartz",
            name = "Rose Quartz",
            isDark = false,
            background = 0xfffaf1f3.toInt(),
            surface = 0xfffffbfd.toInt(),
            text = 0xff29161d.toInt(),
            mutedText = 0xff7a5e68.toInt(),
            accent = 0xffbe123c.toInt(),
            secondaryAccent = 0xffe11d48.toInt(),
            tertiaryAccent = 0xff9f1239.toInt(),
        ),
        ThemePalette(
            id = "champagne_gold",
            name = "Champagne Gold",
            isDark = false,
            background = 0xfff8f5ec.toInt(),
            surface = 0xfffffefa.toInt(),
            text = 0xff241e12.toInt(),
            mutedText = 0xff776d58.toInt(),
            accent = 0xffb45309.toInt(),
            secondaryAccent = 0xffd97706.toInt(),
            tertiaryAccent = 0xffa16207.toInt(),
        ),
    )

    fun paletteFor(id: String): ThemePalette
    {
        return curatedThemes.firstOrNull(
            {
                palette -> palette.id == id
            },
        )
            ?: curatedThemes.first()
    }

    fun photoPaletteFromBitmap(
        bitmap: Bitmap?,
        fallback: ThemePalette = curatedThemes.first(),
    ): ThemePalette
    {
        if (bitmap == null || bitmap.width <= 0 || bitmap.height <= 0)
        {
            return fallback
        }
        val samples = ArrayList<Int>()
        val stepX = (bitmap.width / 24).coerceAtLeast(1)
        val stepY = (bitmap.height / 24).coerceAtLeast(1)
        var y = 0
        while (y < bitmap.height)
        {
            var x = 0
            while (x < bitmap.width)
            {
                samples.add(bitmap.getPixel(x, y))
                x += stepX
            }
            y += stepY
        }
        return photoPaletteFromSamples(samples, fallback)
    }

    fun photoPaletteFromSamples(
        samples: Iterable<Int>,
        fallback: ThemePalette = curatedThemes.first(),
    ): ThemePalette
    {
        val colors = samples.toList()
        if (colors.isEmpty())
        {
            return fallback
        }

        var red = 0L
        var green = 0L
        var blue = 0L
        var vibrant = colors.first()
        var saturation = toHsl(vibrant)[1]
        for (color in colors)
        {
            red += color ushr 16 and 0xff
            green += color ushr 8 and 0xff
            blue += color and 0xff
            val candidateSaturation = toHsl(color)[1]
            if (candidateSaturation > saturation)
            {
                saturation = candidateSaturation
                vibrant = color
            }
        }

        val average = argb(
            (red / colors.size).toInt(),
            (green / colors.size).toInt(),
            (blue / colors.size).toInt(),
        )
        val hsl = toHsl(vibrant)
        return ThemePalette(
            id = "gallery_photo",
            name = "Gallery Photo",
            isDark = true,
            background = blend(0xff090a10.toInt(), average, 0.12f),
            surface = blend(0xff171821.toInt(), average, 0.22f),
            text = 0xffffffff.toInt(),
            mutedText = 0xffd7d5df.toInt(),
            accent = fromHsl(hsl[0], hsl[1].coerceIn(0.62f, 1f), 0.68f),
            secondaryAccent = fromHsl((hsl[0] + 48f) % 360f, 0.72f, 0.72f),
            tertiaryAccent = fromHsl((hsl[0] + 158f) % 360f, 0.68f, 0.72f),
        )
    }

    private fun toHsl(color: Int): FloatArray
    {
        val red = (color ushr 16 and 0xff) / 255f
        val green = (color ushr 8 and 0xff) / 255f
        val blue = (color and 0xff) / 255f
        val max = maxOf(red, green, blue)
        val min = minOf(red, green, blue)
        val delta = max - min
        val lightness = (max + min) / 2f
        val saturation = if (delta == 0f)
        {
            0f
        }
        else
        {
            delta / (1f - kotlin.math.abs(2f * lightness - 1f))
        }
        val hue = when
        {
            delta == 0f -> 0f
            max == red -> 60f * (((green - blue) / delta) % 6f)
            max == green -> 60f * ((blue - red) / delta + 2f)
            else -> 60f * ((red - green) / delta + 4f)
        }
        return floatArrayOf(if (hue < 0f) hue + 360f else hue, saturation, lightness)
    }

    private fun fromHsl(hue: Float, saturation: Float, lightness: Float): Int
    {
        val chroma = (1f - kotlin.math.abs(2f * lightness - 1f)) * saturation
        val sector = hue / 60f
        val secondary = chroma * (1f - kotlin.math.abs(sector % 2f - 1f))
        val (red, green, blue) = when
        {
            sector < 1f -> Triple(chroma, secondary, 0f)
            sector < 2f -> Triple(secondary, chroma, 0f)
            sector < 3f -> Triple(0f, chroma, secondary)
            sector < 4f -> Triple(0f, secondary, chroma)
            sector < 5f -> Triple(secondary, 0f, chroma)
            else -> Triple(chroma, 0f, secondary)
        }
        val offset = lightness - chroma / 2f
        return argb(
            ((red + offset) * 255f).roundColor(),
            ((green + offset) * 255f).roundColor(),
            ((blue + offset) * 255f).roundColor(),
        )
    }

    private fun blend(first: Int, second: Int, ratio: Float): Int
    {
        val amount = ratio.coerceIn(0f, 1f)
        return argb(
            (channel(first, 16) * (1f - amount) + channel(second, 16) * amount).roundColor(),
            (channel(first, 8) * (1f - amount) + channel(second, 8) * amount).roundColor(),
            (channel(first, 0) * (1f - amount) + channel(second, 0) * amount).roundColor(),
        )
    }

    private fun channel(color: Int, shift: Int): Int
    {
        return color ushr shift and 0xff
    }

    private fun argb(red: Int, green: Int, blue: Int): Int
    {
        return 0xff000000.toInt() or
            (red.coerceIn(0, 255) shl 16) or
            (green.coerceIn(0, 255) shl 8) or
            blue.coerceIn(0, 255)
    }

    private fun Float.roundColor(): Int
    {
        return roundToInt().coerceIn(0, 255)
    }
}
