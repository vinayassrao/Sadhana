package com.vinay.routine.weekly_routine_widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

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
    fun repeatsOneNoteAcrossFourHeadersRotatingByDayOfYear()
    {
        val date = LocalDate.of(2026, 12, 18)
        val headers = listOf("First", "Second", "Third", "Fourth", "Fifth")
        val slides = MotivationNoteStore.createSlides(
            listOf("One note"),
            headers,
            date,
        )
        val start = date.dayOfYear % headers.size

        assertEquals(4, slides.size)
        assertEquals(
            (0 until 4).map(
                {
                    index -> headers[(start + index) % headers.size]
                },
            ),
            slides.map(
                {
                    slide -> slide.header
                },
            ),
        )
        assertTrue(
            slides.all(
                {
                    slide -> slide.quote == "One note"
                },
            ),
        )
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
