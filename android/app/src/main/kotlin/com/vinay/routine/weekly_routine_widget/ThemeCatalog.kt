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
