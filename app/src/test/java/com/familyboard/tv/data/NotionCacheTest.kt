package com.familyboard.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NotionCacheTest {

    private val sample = FamilyDataCache(
        events = listOf(
            CalendarEvent("ev-1", "Cumpleaños de Lucía", "2026-03-14", 14, "Familia", true),
            CalendarEvent("ev-2", "Revisión médica", "2026-01-05", 5, "Trabajo", false, "09:30")
        ),
        todos = listOf(
            FamilyTask("td-1", "Pasar el coche", "Kiko", false),
            FamilyTask("td-2", "Pagar el recibo", "María", true, 1735689600000L)
        ),
        groceries = listOf(
            GroceryItem("gr-1", "Leche sin lactosa", "Lácteos", false),
            GroceryItem("gr-2", "Pan de masa madre", "", true, 1735689600000L)
        ),
        movies = listOf(
            WatchItem(
                id = "mv-1",
                title = "Intensa\t\"aventura\" \\ con salto\nde línea",
                year = 2025,
                posterUrl = "https://example.com/poster.jpg",
                rating = 7.8,
                overview = "Sinopsis con acentos:cción, ñ, ¿?",
                who = "Familia",
                watched = false,
                tmdbId = 550L,
                createdAt = 1735689600000L
            ),
            WatchItem(
                id = "mv-2",
                title = "Película vieja",
                year = null,
                posterUrl = "",
                rating = null,
                overview = "",
                who = "",
                watched = true,
                watchedAt = 1735689600000L,
                tmdbId = null,
                createdAt = 0L
            )
        ),
        shows = emptyList()
    )

    @Test
    fun `round trips a cache with nulls accents and special characters`() {
        val decoded = NotionCache.decode(NotionCache.encode(sample))
        assertEquals(sample, decoded)
    }

    @Test
    fun `decode returns null on broken json`() {
        assertNull(NotionCache.decode("{not json"))
    }
}