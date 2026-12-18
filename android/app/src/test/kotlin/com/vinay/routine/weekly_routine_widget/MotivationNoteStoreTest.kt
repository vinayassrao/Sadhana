package com.vinay.routine.weekly_routine_widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class MotivationNoteStoreTest
{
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
        val headers = (0 until 198).map(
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
        val headers = (0 until 198).map(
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
        val notes = MotivationNoteStore(store)
        val now = LocalDateTime.of(2026, 12, 18, 9, 0)

        assertTrue(notes.currentSlide(now) != null)
        notes.save(false, "One note", "One header")
        assertEquals(null, notes.currentSlide(now))
    }

    @Test
    fun defaultsAreEnabledAndPersistSettingsThroughHomeWidgetPreferences()
    {
        val store = InMemoryKeyValueStore()
        val notes = MotivationNoteStore(store)
        val defaults = notes.readSettings()
        notes.save(false, "One note", "One header")
        val saved = notes.readSettings()

        assertTrue(defaults.enabled)
        assertEquals(1, MotivationNoteStore.parseNotes(defaults.notesRaw).size)
        assertEquals(198, MotivationNoteStore.parseHeaders(defaults.headersRaw).size)
        assertEquals(false, saved.enabled)
        assertEquals("One note", saved.notesRaw)
        assertEquals("One header", saved.headersRaw)
    }
}
