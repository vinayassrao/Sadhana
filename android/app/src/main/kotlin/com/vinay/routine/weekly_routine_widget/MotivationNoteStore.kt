package com.vinay.routine.weekly_routine_widget

import java.time.LocalDate

data class MotivationNoteSettings(
    val enabled: Boolean,
    val notesRaw: String,
    val headersRaw: String,
)

data class MotivationSlide(
    val header: String?,
    val quote: String,
    val formattedText: String,
)

class MotivationNoteStore(private val store: KeyValueStore)
{
    fun readSettings(): MotivationNoteSettings
    {
        return MotivationNoteSettings(
            enabled = store.readString(KEY_ENABLED)?.toBoolean() ?: true,
            notesRaw = store.readString(KEY_NOTES) ?: DEFAULT_NOTES_RAW,
            headersRaw = store.readString(KEY_HEADERS) ?: DEFAULT_HEADERS_RAW,
        )
    }

    fun save(enabled: Boolean, notesRaw: String, headersRaw: String)
    {
        store.writeString(KEY_ENABLED, enabled.toString())
        store.writeString(KEY_NOTES, notesRaw)
        store.writeString(KEY_HEADERS, headersRaw)
    }

    fun slides(date: LocalDate, maximum: Int = MAX_SLIDES): List<MotivationSlide>
    {
        val settings = readSettings()
        return createSlides(
            parseNotes(settings.notesRaw),
            parseHeaders(settings.headersRaw),
            date,
            maximum,
        )
    }

    companion object
    {
        private const val KEY_ENABLED = "motivation_enabled"
        private const val KEY_NOTES = "motivation_raw"
        private const val KEY_HEADERS = "motivation_headers_raw"
        const val MAX_SLIDES = 12

        private val DEFAULT_NOTES_RAW = """
"ಸದಾ ಮೌನಿ, ವಿನಯಶೀಲ — ಶಾಂತಚಿತ್ತ ನೀನು,
ನಗೆಯ ನೆವದಿ ನಿನ್ನ ನಸು ಕೆಣಕಲು ನಾನು,
ತತ್ವದಲೂ ಒಲವ ಹೆಣೆವ ಕವಿಯಾಗುವೆ —
ಕಂಗಳ ನೋಡಲಾರದೆ ನಾಚಿ ಮೌನಿಯಾಗುವೆ......"
""".trim()

        private val DEFAULT_HEADERS_RAW = """
Pachu's wonderment, Kshitija's wonderment, Pachu's adoration, Kshitija's adoration,
Pachu's solace, Kshitija's solace, Pachu's hush, Kshitija's hush,
Pachu's radiance, Kshitija's radiance, Pachu's tenderness, Kshitija's tenderness,
Pachu's serenity, Kshitija's serenity, Pachu's devotion, Kshitija's devotion,
Pachu's glow, Kshitija's glow, Pachu's sanctuary, Kshitija's sanctuary,
Pachu's embrace, Kshitija's embrace, Pachu's lullaby, Kshitija's lullaby,
Pachu's blossom, Kshitija's blossom, Pachu's shimmer, Kshitija's shimmer,
Pachu's fondness, Kshitija's fondness, Pachu's tranquility, Kshitija's tranquility,
Pachu's glimmer, Kshitija's glimmer, Pachu's murmur, Kshitija's murmur,
Pachu's haven, Kshitija's haven, Pachu's affection, Kshitija's affection,
Pachu's softness, Kshitija's softness, Pachu's sunrise, Kshitija's sunrise,
Pachu's twilight, Kshitija's twilight, Pachu's daydream, Kshitija's daydream,
Pachu's essence, Kshitija's essence, Pachu's harmony, Kshitija's harmony,
Pachu's reverie, Kshitija's reverie, Pachu's candle, Kshitija's candle,
Pachu's meadow, Kshitija's meadow, Pachu's breeze, Kshitija's breeze,
Pachu's starlight, Kshitija's starlight, Pachu's moonlight, Kshitija's moonlight,
Pachu's heartbeat, Kshitija's heartbeat, Pachu's promise, Kshitija's promise,
Pachu's stillness, Kshitija's stillness, Pachu's comfort, Kshitija's comfort,
Pachu's bloom, Kshitija's bloom, Pachu's aura, Kshitija's aura,
Pachu's dusk, Kshitija's dusk, Pachu's dawn, Kshitija's dawn,
Pachu's gentleness, Kshitija's gentleness, Pachu's poetry, Kshitija's poetry,
Pachu's lyric, Kshitija's lyric, Pachu's melody, Kshitija's melody,
Pachu's cadence, Kshitija's cadence, Pachu's rhythm, Kshitija's rhythm,
Pachu's warmth, Kshitija's warmth, Pachu's light, Kshitija's light,
Pachu's spark, Kshitija's spark, Pachu's ember, Kshitija's ember,
Pachu's hearth, Kshitija's hearth, Pachu's shelter, Kshitija's shelter,
Pachu's harbor, Kshitija's harbor, Pachu's pearl, Kshitija's pearl,
Pachu's petal, Kshitija's petal, Pachu's dewdrop, Kshitija's dewdrop,
Pachu's rain, Kshitija's rain, Pachu's mist, Kshitija's mist,
Pachu's cloud, Kshitija's cloud, Pachu's horizon, Kshitija's horizon,
Pachu's sky, Kshitija's sky, Pachu's ocean, Kshitija's ocean,
Pachu's tide, Kshitija's tide, Pachu's wave, Kshitija's wave,
Pachu's shore, Kshitija's shore, Pachu's garden, Kshitija's garden,
Pachu's orchard, Kshitija's orchard, Pachu's nectar, Kshitija's nectar,
Pachu's honey, Kshitija's honey, Pachu's sweetness, Kshitija's sweetness,
Pachu's charm, Kshitija's charm, Pachu's grace, Kshitija's grace,
Pachu's poise, Kshitija's poise, Pachu's calm, Kshitija's calm,
Pachu's peace, Kshitija's peace, Pachu's quiet, Kshitija's quiet,
Pachu's whisper, Kshitija's whisper, Pachu's sigh, Kshitija's sigh,
Pachu's breath, Kshitija's breath, Pachu's pulse, Kshitija's pulse,
Pachu's soul, Kshitija's soul, Pachu's spirit, Kshitija's spirit,
Pachu's heart, Kshitija's heart, Pachu's gaze, Kshitija's gaze,
Pachu's glance, Kshitija's glance, Pachu's smile, Kshitija's smile,
Pachu's blush, Kshitija's blush, Pachu's flutter, Kshitija's flutter,
Pachu's wish, Kshitija's wish, Pachu's hope, Kshitija's hope,
Pachu's dream, Kshitija's dream, Pachu's muse, Kshitija's muse,
Pachu's magic, Kshitija's magic, Pachu's serendipity, Kshitija's serendipity,
Pachu's destiny, Kshitija's destiny, Pachu's chapter, Kshitija's chapter,
Pachu's beginning, Kshitija's beginning, Pachu's always, Kshitija's always,
Pachu's forever, Kshitija's forever
""".trimIndent()

        fun parseNotes(raw: String): List<String>
        {
            val notes = ArrayList<String>()
            val token = StringBuilder()
            var inQuote = false

            fun addUnquoted()
            {
                val value = token.toString().trim()
                if (value.isNotEmpty())
                {
                    notes.add(value)
                }
                token.setLength(0)
            }

            for (character in raw)
            {
                if (character == '"')
                {
                    if (inQuote)
                    {
                        val value = token.toString()
                        if (value.isNotBlank())
                        {
                            notes.add(value)
                        }
                        token.setLength(0)
                        inQuote = false
                    }
                    else
                    {
                        addUnquoted()
                        inQuote = true
                    }
                }
                else if (!inQuote && (character == ',' || character == '\n' || character == '\r'))
                {
                    addUnquoted()
                }
                else
                {
                    token.append(character)
                }
            }

            if (inQuote)
            {
                val value = token.toString()
                if (value.isNotBlank())
                {
                    notes.add("\"$value")
                }
            }
            else
            {
                addUnquoted()
            }
            return notes
        }

        fun parseHeaders(raw: String): List<String>
        {
            return raw.split(',', '\n', '\r')
                .map(
                    {
                        header -> header.trim()
                    },
                )
                .filter(
                    {
                        header -> header.isNotEmpty()
                    },
                )
        }

        fun formatSlide(header: String?, quote: String): String
        {
            if (header.isNullOrBlank())
            {
                return quote
            }
            return if (quote.contains('\n'))
            {
                "$header\n— \"$quote\""
            }
            else
            {
                "$header — \"$quote\""
            }
        }

        fun createSlides(
            notes: List<String>,
            headers: List<String>,
            date: LocalDate,
            maximum: Int = MAX_SLIDES,
        ): List<MotivationSlide>
        {
            if (notes.isEmpty() || maximum <= 0)
            {
                return emptyList()
            }
            val slideCount = if (notes.size == 1 && headers.isNotEmpty())
            {
                minOf(4, maximum)
            }
            else
            {
                minOf(notes.size, maximum)
            }
            return (0 until slideCount).map(
                {
                    index ->
                    val note = notes[index % notes.size]
                    val header = if (headers.isEmpty())
                    {
                        null
                    }
                    else
                    {
                        headers[(date.dayOfYear + index) % headers.size]
                    }
                    MotivationSlide(header, note, formatSlide(header, note))
                },
            )
        }
    }
}
