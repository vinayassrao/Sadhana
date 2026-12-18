package com.vinay.routine.weekly_routine_widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.LocalDate
import java.time.LocalDateTime

class MotivationNoteStoreTest
{
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun preservesQuotedMultilineKannadaPoemAndInternalCommas()
    {
        val poem = "ಸದಾ ಮೌನಿ, ವಿನಯಶೀಲ — ಶಾಂತಚಿತ್ತ ನೀನು,\n" +
            "ನಗೆಯ ನೆವದಿ ನಿನ್ನ ನಸು ಕೆಣಕಲು ನಾನು,\n" +
            "ತತ್ವದಲೂ ಒಲವ ಹೆಣೆವ ಕವಿಯಾಗುವೆ —\n" +
            "ಕಂಗಳ ನೋಡಲಾರದೆ ನಾಚಿ ಮೌನಿಯಾಗುವೆ......"

        assertEquals(
            listOf(poem, "A second note"),
            MotivationNoteStore.parseNotes("\"$poem\"\nA second note"),
        )
    }

    @Test
    fun splitsLineByLineAndCommaSeparatedNotes()
    {
        assertEquals(
            listOf("First", "Second", "Third", "Fourth"),
            MotivationNoteStore.parseNotes("First\nSecond, Third\n, Fourth"),
        )
    }

    @Test
    fun ignoresInstructionLinesStartingWithHash()
    {
        assertEquals(
            listOf("First note", "Second note"),
            MotivationNoteStore.parseNotes(
                "  # Instructions are not notes\nFirst note\n# Another instruction\nSecond note",
            ),
        )
    }

    @Test
    fun parsesCommaAndNewlineSeparatedHeaders()
    {
        assertEquals(
            listOf("Pachu's wonderment", "Kshitija's wonderment", "A quiet header"),
            MotivationNoteStore.parseHeaders(
                "Pachu's wonderment, Kshitija's wonderment\nA quiet header,",
            ),
        )
    }

    @Test
    fun formatsSingleLineAndMultilineSlides()
    {
        assertEquals(
            "Pachu's hush — \"A quiet note\"",
            MotivationNoteStore.formatSlide("Pachu's hush", "A quiet note"),
        )
        assertEquals(
            "Kshitija's wonderment\n— \"First line,\nsecond line\"",
            MotivationNoteStore.formatSlide(
                "Kshitija's wonderment",
                "First line,\nsecond line",
            ),
        )
        assertEquals(
            "A bare note",
            MotivationNoteStore.formatSlide(null, "A bare note"),
        )
    }

    @Test
    fun keepsDailyHeaderFixedWhileQuotesRotateEachHour()
    {
        val date = LocalDate.of(2026, 12, 18)
        val headers = (0 until 200).map(
            {
                index -> "Header $index"
            },
        )
        val notes = (0 until 24).map(
            {
                hour -> "Quote $hour"
            },
        )
        val morning = checkNotNull(
            MotivationNoteStore.createCurrentSlide(
                notes,
                headers,
                date.atTime(9, 0),
            ),
        )
        val nextHour = checkNotNull(
            MotivationNoteStore.createCurrentSlide(
                notes,
                headers,
                date.atTime(10, 0),
            ),
        )

        assertEquals(morning.header, nextHour.header)
        assertNotEquals(morning.quote, nextHour.quote)
        assertEquals(
            notes[Math.floorMod(date.toEpochDay() * 24L + 9L, notes.size.toLong()).toInt()],
            morning.quote,
        )
        assertEquals(
            notes[Math.floorMod(date.toEpochDay() * 24L + 10L, notes.size.toLong()).toInt()],
            nextHour.quote,
        )
    }

    @Test
    fun selectsDailyHeadersDeterministicallyAndVariesAcrossDays()
    {
        val headers = (0 until 200).map(
            {
                index -> "Header $index"
            },
        )
        val notes = listOf("One note")
        val start = LocalDate.of(2026, 12, 18)
        val firstSelection = checkNotNull(
            MotivationNoteStore.createCurrentSlide(
                notes,
                headers,
                start.atTime(8, 0),
            ),
        )
        val sameDaySelection = checkNotNull(
            MotivationNoteStore.createCurrentSlide(
                notes,
                headers,
                start.atTime(22, 0),
            ),
        )
        val selections = (0..30).mapNotNull(
            {
                dayOffset ->
                MotivationNoteStore.createCurrentSlide(
                    notes,
                    headers,
                    start.plusDays(dayOffset.toLong()).atStartOfDay(),
                )?.header
            },
        )

        assertEquals(firstSelection.header, sameDaySelection.header)
        assertTrue(selections.distinct().size > 1)
        assertEquals(
            firstSelection.header,
            MotivationNoteStore.createCurrentSlide(
                notes,
                headers,
                LocalDateTime.of(2026, 12, 18, 8, 0),
            )?.header,
        )
    }

    @Test
    fun handlesEmptyNotesAndMissingHeaders()
    {
        val now = LocalDateTime.of(2026, 12, 18, 9, 0)
        assertEquals(null, MotivationNoteStore.createCurrentSlide(emptyList(), emptyList(), now))
        assertEquals(
            "One note",
            MotivationNoteStore.createCurrentSlide(listOf("One note"), emptyList(), now)?.formattedText,
        )
    }

    @Test
    fun currentSlideUsesStoredEnabledSetting()
    {
        val store = InMemoryKeyValueStore()
        val notes = noteStore(store)
        val now = LocalDateTime.of(2026, 12, 18, 9, 0)

        assertTrue(notes.currentSlide(now) != null)
        notes.save(false, "One note", "One header")
        assertEquals(null, notes.currentSlide(now))
    }

    @Test
    fun invalidatesParsedNotesAndHeadersAfterSave()
    {
        val notes = noteStore()
        val now = LocalDateTime.of(2026, 12, 18, 9, 0)
        notes.save(true, "First note", "First header")

        assertEquals("First note", notes.currentSlide(now)?.quote)
        assertEquals("First header", notes.currentSlide(now)?.header)

        notes.save(true, "Other note", "Other header")

        assertEquals("Other note", notes.currentSlide(now)?.quote)
        assertEquals("Other header", notes.currentSlide(now)?.header)
    }

    @Test
    fun defaultsAreEnabledAndPersistSettingsThroughHomeWidgetPreferences()
    {
        val store = InMemoryKeyValueStore()
        val notes = noteStore(store)
        val defaults = notes.readSettings()
        notes.save(false, "One note", "One header")
        val saved = notes.readSettings()

        assertTrue(defaults.enabled)
        assertEquals(1, MotivationNoteStore.parseNotes(defaults.notesRaw).size)
        assertEquals(200, MotivationNoteStore.parseHeaders(defaults.headersRaw).size)
        assertTrue(defaults.notesRaw.startsWith("# Lines starting with # are ignored."))
        assertEquals(false, saved.enabled)
        assertEquals("One note", saved.notesRaw)
        assertEquals("One header", saved.headersRaw)
    }

    @Test
    fun defaultHeadersContainTwoHundredUniqueKannadaValues()
    {
        val settings = noteStore().readSettings()
        val headers = MotivationNoteStore.parseHeaders(settings.headersRaw)

        assertEquals(200, headers.size)
        assertEquals(200, headers.toSet().size)
        assertTrue(
            headers.any(
                {
                    header -> header.startsWith("ಪಚ್ಚುವಿನ ")
                },
            ),
        )
        assertTrue(
            headers.any(
                {
                    header -> header.startsWith("ಕ್ಷಿತಿಜಳ ")
                },
            ),
        )
        assertFalse(
            headers.any(
                {
                    header -> header.contains("ಕ್ಷಿತಿಜಾಳ")
                },
            ),
        )
    }

    @Test
    fun migratesLegacyEnglishAndMisspelledKannadaHeaders()
    {
        val prefs = InMemoryKeyValueStore()
        val notes = noteStore(prefs)
        prefs.writeString(
            "motivation_headers_raw",
            "Pachu's wonderment, Kshitija's wonderment",
        )
        val migratedEnglish = notes.readSettings().headersRaw

        assertEquals(200, MotivationNoteStore.parseHeaders(migratedEnglish).size)
        assertTrue(migratedEnglish.contains("ಕ್ಷಿತಿಜಳ ಒಲವು"))
        assertFalse(migratedEnglish.contains("Kshitija"))

        prefs.writeString("motivation_headers_raw", "ಪಚ್ಚುವಿನ ಒಲವು, ಕ್ಷಿತಿಜಾಳ ಒಲವು")
        val migratedKannada = notes.readSettings().headersRaw

        assertEquals(200, MotivationNoteStore.parseHeaders(migratedKannada).size)
        assertTrue(migratedKannada.contains("ಕ್ಷಿತಿಜಳ ಒಲವು"))
        assertFalse(migratedKannada.contains("ಕ್ಷಿತಿಜಾಳ"))
    }

    @Test
    fun readsAndWritesMotivationNotesAsUtf8File()
    {
        val store = noteStore()
        val contents = "# Notes instructions\n\"ಮೊದಲ ಸಾಲು,\nಎರಡನೇ ಸಾಲು\""

        store.saveNotesFile(contents)

        assertEquals(contents, store.readSettings().notesRaw)
        assertEquals(
            listOf("ಮೊದಲ ಸಾಲು,\nಎರಡನೇ ಸಾಲು"),
            MotivationNoteStore.parseNotes(store.readSettings().notesRaw),
        )
    }

    @Test
    fun migratesExistingPreferenceNotesIntoTheSeededFile()
    {
        val prefs = InMemoryKeyValueStore()
        prefs.writeString("motivation_raw", "Existing note")
        val settings = noteStore(prefs).readSettings()

        assertTrue(settings.notesRaw.startsWith("# Lines starting with # are ignored."))
        assertEquals(
            listOf("Existing note"),
            MotivationNoteStore.parseNotes(settings.notesRaw),
        )
    }

    private fun noteStore(store: KeyValueStore = InMemoryKeyValueStore()): MotivationNoteStore
    {
        return MotivationNoteStore(store, temporaryFolder.root)
    }
}
