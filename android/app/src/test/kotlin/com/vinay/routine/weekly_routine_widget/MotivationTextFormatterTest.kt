package com.vinay.routine.weekly_routine_widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MotivationTextFormatterTest
{
    @Test
    fun composePartsFormatsHeaderAndQuoteWithSpacer()
    {
        val slide = MotivationSlide(
            header = "Morning",
            quote = "Stay steady.",
            formattedText = "Morning\n\nStay steady.",
        )

        val parts = MotivationTextFormatter.composeParts(slide)

        assertEquals("Morning", parts.header)
        assertEquals("Morning\n\nStay steady.", parts.text)
        assertEquals(7, parts.headerLength)
        assertEquals(9, parts.quoteStart)
    }

    @Test
    fun composePartsOmitsHeaderWhenNullOrBlank()
    {
        val nullHeader = MotivationTextFormatter.composeParts(
            MotivationSlide(
                header = null,
                quote = "One step at a time.",
                formattedText = "One step at a time.",
            ),
        )
        val blankHeader = MotivationTextFormatter.composeParts(
            MotivationSlide(
                header = "   ",
                quote = "Keep going.",
                formattedText = "Keep going.",
            ),
        )

        assertNull(nullHeader.header)
        assertEquals("One step at a time.", nullHeader.text)
        assertEquals(0, nullHeader.headerLength)
        assertEquals(0, nullHeader.quoteStart)

        assertNull(blankHeader.header)
        assertEquals("Keep going.", blankHeader.text)
        assertEquals(0, blankHeader.headerLength)
        assertEquals(0, blankHeader.quoteStart)
    }
}
