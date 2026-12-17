package com.vinay.routine.weekly_routine_widget

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetRowProjectorTest
{
    @Test
    fun allModeMovesCompletedBlocksAfterRemainingBlocks()
    {
        val completedBlock = block("done", true)
        val remainingBlock = block("remaining", false)

        val sorted = WidgetRowProjector.orderBlocks(
            listOf(completedBlock, remainingBlock),
            true,
        )

        assertEquals(
            listOf("remaining", "done"),
            sorted.map(
                {
                    block -> block.rows.first().id
                },
            ),
        )
    }

    @Test
    fun remainingModeKeepsOriginalBlockOrder()
    {
        val firstBlock = block("first", false)
        val secondBlock = block("second", true)

        val sorted = WidgetRowProjector.orderBlocks(
            listOf(firstBlock, secondBlock),
            false,
        )

        assertEquals(listOf(firstBlock, secondBlock), sorted)
    }

    private fun block(id: String, completed: Boolean): WidgetRowBlock
    {
        return WidgetRowBlock(
            completed = completed,
            rows = listOf(
                WidgetRow(
                    kind = WidgetRowProjector.ROW_SIMPLE,
                    id = id,
                    date = "2026-02-25",
                    title = id,
                    tag = "",
                    checked = completed,
                    completed = completed,
                    sacred = false,
                ),
            ),
        )
    }
}
