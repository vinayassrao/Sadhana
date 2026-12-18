package com.vinay.routine.weekly_routine_widget

import java.io.File
import java.io.IOException
import java.time.LocalDateTime
import kotlin.random.Random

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

class MotivationNoteStore(
    private val store: KeyValueStore,
    filesDir: File,
)
{
    private data class NotesFileCache(
        val path: String,
        val lastModified: Long,
        val length: Long,
        val raw: String,
        val parsed: List<String>,
    )

    private data class HeadersCache(
        val rawHash: Int,
        val raw: String,
        val parsed: List<String>,
    )

    private val notesFile = File(filesDir, NOTES_FILE_NAME)

    fun readSettings(): MotivationNoteSettings
    {
        val notes = readNotesFile()
        return MotivationNoteSettings(
            enabled = store.readString(KEY_ENABLED)?.toBoolean() ?: true,
            notesRaw = notes.raw,
            headersRaw = readHeadersRaw(),
        )
    }

    fun setEnabled(enabled: Boolean)
    {
        store.writeString(KEY_ENABLED, enabled.toString())
    }

    fun saveNotesFile(notesRaw: String)
    {
        ensureFilesDirectory()
        synchronized(CACHE_LOCK)
        {
            notesFileCache = null
            notesFile.writeText(notesRaw, Charsets.UTF_8)
        }
    }

    fun save(enabled: Boolean, notesRaw: String, headersRaw: String)
    {
        setEnabled(enabled)
        store.writeString(KEY_HEADERS, headersRaw)
        synchronized(CACHE_LOCK)
        {
            headersCache = null
        }
        saveNotesFile(notesRaw)
    }

    fun currentSlide(now: LocalDateTime = LocalDateTime.now()): MotivationSlide?
    {
        if (store.readString(KEY_ENABLED)?.toBoolean() == false)
        {
            return null
        }
        val notes = readNotesFile()
        return createCurrentSlide(
            notes.parsed,
            parsedHeaders(readHeadersRaw()),
            now,
        )
    }

    private fun readNotesFile(): NotesFileCache
    {
        synchronized(CACHE_LOCK)
        {
            if (!notesFile.exists())
            {
                ensureFilesDirectory()
                val legacyNotes = store.readString(KEY_NOTES)
                val initialContents = if (legacyNotes.isNullOrBlank())
                {
                    DEFAULT_NOTES_FILE
                }
                else
                {
                    "$NOTES_FILE_INSTRUCTIONS\n\n$legacyNotes"
                }
                notesFile.writeText(initialContents, Charsets.UTF_8)
                notesFileCache = null
            }

            val modified = notesFile.lastModified()
            val length = notesFile.length()
            val path = notesFile.absolutePath
            val cached = notesFileCache
            if (cached != null &&
                cached.path == path &&
                cached.lastModified == modified &&
                cached.length == length
            )
            {
                return cached
            }

            val raw = notesFile.readText(Charsets.UTF_8)
            val snapshot = NotesFileCache(
                path = path,
                lastModified = modified,
                length = length,
                raw = raw,
                parsed = parseNotes(raw),
            )
            notesFileCache = snapshot
            return snapshot
        }
    }

    private fun readHeadersRaw(): String
    {
        val storedHeaders = store.readString(KEY_HEADERS)
        if (storedHeaders == null ||
            storedHeaders.contains(LEGACY_ENGLISH_HEADER, ignoreCase = true) ||
            storedHeaders.contains(LEGACY_KANNADA_SPELLING)
        )
        {
            store.writeString(KEY_HEADERS, DEFAULT_HEADERS_RAW)
            return DEFAULT_HEADERS_RAW
        }
        return storedHeaders
    }

    private fun parsedHeaders(raw: String): List<String>
    {
        val rawHash = raw.hashCode()
        synchronized(CACHE_LOCK)
        {
            val cached = headersCache
            if (cached != null && cached.rawHash == rawHash && cached.raw == raw)
            {
                return cached.parsed
            }
            val parsed = parseHeaders(raw)
            headersCache = HeadersCache(rawHash, raw, parsed)
            return parsed
        }
    }

    private fun ensureFilesDirectory()
    {
        val directory = notesFile.parentFile
        if (directory != null && !directory.exists() && !directory.mkdirs())
        {
            throw IOException("Could not create notes directory")
        }
    }

    companion object
    {
        const val NOTES_FILE_NAME = "motivation_notes.txt"

        private const val KEY_ENABLED = "motivation_enabled"
        private const val KEY_NOTES = "motivation_raw"
        private const val KEY_HEADERS = "motivation_headers_raw"
        private const val LEGACY_ENGLISH_HEADER = "Pachu's wonderment"
        private const val LEGACY_KANNADA_SPELLING = "ಕ್ಷಿತಿಜಾಳ"
        private val CACHE_LOCK = Any()

        @Volatile
        private var notesFileCache: NotesFileCache? = null

        @Volatile
        private var headersCache: HeadersCache? = null

        private val NOTES_FILE_INSTRUCTIONS = """
# Lines starting with # are ignored.
# Write short quotes one per line or comma-separated.
# Wrap multi-line poems in "..." to preserve their line breaks.
# The header is random daily and the quote rotates hourly.
""".trimIndent().trim()

        private val DEFAULT_NOTES_FILE = """
$NOTES_FILE_INSTRUCTIONS
"ಸದಾ ಮೌನಿ, ವಿನಯಶೀಲ — ಶಾಂತಚಿತ್ತ ನೀನು,
ನಗೆಯ ನೆವದಿ ನಿನ್ನ ನಸು ಕೆಣಕಲು ನಾನು,
ತತ್ವದಲೂ ಒಲವ ಹೆಣೆವ ಕವಿಯಾಗುವೆ —
ಕಂಗಳ ನೋಡಲಾರದೆ ನಾಚಿ ಮೌನಿಯಾಗುವೆ......"
""".trim()

        private val DEFAULT_HEADER_SUFFIXES = listOf(
            "ಒಲವು",
            "ನಂಬಿಕೆ",
            "ಸ್ಫೂರ್ತಿ",
            "ಧೈರ್ಯ",
            "ಬೆಳಕು",
            "ಬೆಚ್ಚನೆ",
            "ಸಾಂತ್ವನ",
            "ನೆಮ್ಮದಿ",
            "ಶಕ್ತಿ",
            "ಆತ್ಮವಿಶ್ವಾಸ",
            "ಅಭಿಮಾನ",
            "ಹೆಮ್ಮೆ",
            "ಆಶೀರ್ವಾದ",
            "ಹಾರೈಕೆ",
            "ಆಶಯ",
            "ಕನಸು",
            "ಭರವಸೆ",
            "ಆಸರೆ",
            "ನೆಲೆ",
            "ಆಶ್ರಯ",
            "ಅಪ್ಪುಗೆ",
            "ಮೃದುತ್ವ",
            "ಕೋಮಲತೆ",
            "ಸೌಮ್ಯತೆ",
            "ಶಾಂತಿ",
            "ಪ್ರಶಾಂತತೆ",
            "ಹಿತ",
            "ಸಮಾಧಾನ",
            "ಕಾಳಜಿ",
            "ಮಮತೆ",
            "ಪ್ರೇಮ",
            "ಆರಾಧನೆ",
            "ಹೃದಯ",
            "ಮನಸು",
            "ನಗು",
            "ಸಂತಸ",
            "ಸಂಭ್ರಮ",
            "ಕವಿತೆ",
            "ಮಾತು",
            "ಪಿಸುಮಾತು",
            "ಹಾಡು",
            "ರಾಗ",
            "ಲಯ",
            "ಉದಯ",
            "ಮುಂಜಾವು",
            "ಬೆಳದಿಂಗಳು",
            "ಕಾಂತಿ",
            "ತೇಜಸ್ಸು",
            "ಹೊಳಪು",
            "ದೀಪ",
            "ತಂಗಾಳಿ",
            "ಇಬ್ಬನಿ",
            "ಹೂವು",
            "ಸುಗಂಧ",
            "ಸಿಹಿ",
            "ಜೇನು",
            "ಸೊಬಗು",
            "ಸಾಂಗತ್ಯ",
            "ಜೊತೆ",
            "ಎಂದೆಂದಿಗೂ",
            "ಪ್ರೋತ್ಸಾಹ",
            "ಬೆಂಬಲ",
            "ಸಲಹೆ",
            "ಮಾರ್ಗದರ್ಶನ",
            "ಉತ್ಸಾಹ",
            "ಚೈತನ್ಯ",
            "ಪ್ರೇರಣೆ",
            "ಹುಮ್ಮಸ್ಸು",
            "ಸಕಾರಾತ್ಮಕತೆ",
            "ಆನಂದ",
            "ಹರ್ಷ",
            "ಉಲ್ಲಾಸ",
            "ನೆನಪು",
            "ನಲ್ಮೆ",
            "ಸ್ನೇಹ",
            "ಆತ್ಮೀಯತೆ",
            "ಬಾಂಧವ್ಯ",
            "ಅನುಬಂಧ",
            "ಪ್ರೀತಿ",
            "ವಾತ್ಸಲ್ಯ",
            "ಮೆಚ್ಚುಗೆ",
            "ಗೌರವ",
            "ನಿಷ್ಠೆ",
            "ಸಮರ್ಪಣೆ",
            "ಹಂಬಲ",
            "ಆಸೆ",
            "ಕಿರಣ",
            "ಹೊಂಬೆಳಕು",
            "ಅರುಣೋದಯ",
            "ಸೂರ್ಯೋದಯ",
            "ಚಂದ್ರಿಕೆ",
            "ತಾರೆ",
            "ವಸಂತ",
            "ಹಸಿರು",
            "ನಂದನ",
            "ಕಮಲ",
            "ಮಲ್ಲಿಗೆ",
            "ಗಾನ",
            "ಶುಭಾಶಯ",
            "ಶಾಶ್ವತ",
        )

        private val DEFAULT_HEADERS_RAW = DEFAULT_HEADER_SUFFIXES.flatMap(
            {
                suffix ->
                listOf("ಪಚ್ಚುವಿನ $suffix", "ಕ್ಷಿತಿಜಳ $suffix")
            },
        ).joinToString(", ")

        fun parseNotes(raw: String): List<String>
        {
            val filteredLines = raw.lineSequence()
                .filterNot(
                    {
                        line -> line.trimStart().startsWith("#")
                    },
                )
                .joinToString("\n")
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

            for (character in filteredLines)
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

        fun createCurrentSlide(
            notes: List<String>,
            headers: List<String>,
            now: LocalDateTime,
        ): MotivationSlide?
        {
            if (notes.isEmpty())
            {
                return null
            }
            val date = now.toLocalDate()
            val hourIndex = Math.floorMod(
                date.toEpochDay() * 24L + now.hour,
                notes.size.toLong(),
            ).toInt()
            val header = if (headers.isEmpty())
            {
                null
            }
            else
            {
                val seed = date.toEpochDay() * 6364136223846793005L + 1442695040888963407L
                headers[Random(seed).nextInt(headers.size)]
            }
            val quote = notes[hourIndex]
            return MotivationSlide(header, quote, formatSlide(header, quote))
        }
    }
}
