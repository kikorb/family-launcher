package com.familyboard.tv.data

import org.junit.Assert.assertEquals
import org.junit.Test

class NotionDatabaseMatchTest {

    @Test
    fun `empty discovery maps every kind to an empty id`() {
        assertEquals(NotionDbIds.EMPTY, defaultIdsFor(emptyList()))
    }

    @Test
    fun `the author's database names match every kind`() {
        val ids = defaultIdsFor(
            listOf(
                NotionDatabase("cal", "Calendario"),
                NotionDatabase("todo", "TODO"),
                NotionDatabase("shop", "Shopping list"),
                NotionDatabase("movies", "Películas"),
                NotionDatabase("shows", "Series")
            )
        )
        assertEquals(NotionDbIds("cal", "todo", "shop", "movies", "shows"), ids)
    }

    @Test
    fun `english names match every kind`() {
        val ids = defaultIdsFor(
            listOf(
                NotionDatabase("cal", "Calendar"),
                NotionDatabase("todo", "Tasks"),
                NotionDatabase("shop", "Shopping"),
                NotionDatabase("movies", "Movies"),
                NotionDatabase("shows", "Shows")
            )
        )
        assertEquals(NotionDbIds("cal", "todo", "shop", "movies", "shows"), ids)
    }

    @Test
    fun `matching ignores case and accents`() {
        val ids = defaultIdsFor(
            listOf(
                NotionDatabase("cal", "CALENDARIO"),
                NotionDatabase("todo", "Tareas"),
                NotionDatabase("shop", "MERCADO"),
                NotionDatabase("movies", "PELÍCULAS"),
                NotionDatabase("shows", "series de tv")
            )
        )
        assertEquals(NotionDbIds("cal", "todo", "shop", "movies", "shows"), ids)
    }

    @Test
    fun `unrelated names leave every kind unmapped`() {
        val ids = defaultIdsFor(listOf(NotionDatabase("r", "Recetas"), NotionDatabase("n", "Notas")))
        assertEquals(NotionDbIds.EMPTY, ids)
    }

    @Test
    fun `an exact name beats a partial one`() {
        val ids = defaultIdsFor(
            listOf(
                NotionDatabase("partial", "Mi calendario familiar"),
                NotionDatabase("exact", "Calendario")
            )
        )
        assertEquals("exact", ids.calendar)
    }

    @Test
    fun `the first match wins on ties`() {
        val ids = defaultIdsFor(
            listOf(NotionDatabase("first", "Series"), NotionDatabase("second", "Series"))
        )
        assertEquals("first", ids.shows)
    }
}