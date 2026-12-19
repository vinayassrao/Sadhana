package com.vinay.routine.weekly_routine_widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SymbolCatalogTest
{
    @Test
    fun catalogHas250UniqueSymbolsWithValidMonolinePaths()
    {
        assertEquals(250, SymbolCatalog.all.size)
        assertEquals(250, SymbolCatalog.all.map(RoutineSymbol::key).distinct().size)
        assertEquals(250, SymbolCatalog.all.map(RoutineSymbol::paths).distinct().size)
        assertEquals(10, SymbolCategory.values().size)
        for (category in SymbolCategory.values())
        {
            assertEquals(25, SymbolCatalog.byCategory(category).size)
        }
        for (symbol in SymbolCatalog.all)
        {
            assertTrue(symbol.paths.isNotEmpty())
            for (path in symbol.paths)
            {
                assertTrue(path.startsWith("M") || path.startsWith("m"))
                assertTrue(
                    path.matches(
                        Regex("[MLHVCSQTAZmlhvcsqtaz0-9.,+\\-\\sEe]+"),
                    ),
                )
                assertTrue(path.contains(Regex("[Mm]")))
            }
        }
    }

    @Test
    fun searchMatchesKeywordsAndRespectsCategory()
    {
        val lotus = SymbolCatalog.search("padma")

        assertTrue(
            lotus.any
            {
                symbol -> symbol.key == "lotus"
            },
        )
        assertTrue(
            SymbolCatalog.search("coding", SymbolCategory.TECH)
                .any
                {
                    symbol -> symbol.key == "terminal"
                },
        )
        assertFalse(
            SymbolCatalog.search("coding", SymbolCategory.FOOD)
                .any
                {
                    symbol -> symbol.key == "terminal"
                },
        )
    }
}
