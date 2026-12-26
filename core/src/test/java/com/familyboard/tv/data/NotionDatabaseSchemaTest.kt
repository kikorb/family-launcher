package com.familyboard.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.json.JSONObject
import org.junit.Test

class NotionDatabaseSchemaTest {

    private fun JSONObject.typeOf(name: String): String {
        val keys = getJSONObject(name).keys()
        return if (keys.hasNext()) keys.next() else ""
    }

    @Test
    fun `the todos schema mirrors the writers`() {
        val schema = databaseSchema(DatabaseKind.TODOS)
        assertEquals(setOf("Qué", "Status", "Quién", "Fecha límite"), schema.keys().asSequence().toSet())
        assertEquals("title", schema.typeOf("Qué"))
        assertEquals("status", schema.typeOf("Status"))
        assertEquals("select", schema.typeOf("Quién"))
        assertEquals("date", schema.typeOf("Fecha límite"))
    }

    @Test
    fun `the shopping schema mirrors the writers`() {
        val schema = databaseSchema(DatabaseKind.SHOPPING)
        assertEquals(setOf("Name", "Purchased", "Type"), schema.keys().asSequence().toSet())
        assertEquals("title", schema.typeOf("Name"))
        assertEquals("checkbox", schema.typeOf("Purchased"))
        assertEquals("select", schema.typeOf("Type"))
    }

    @Test
    fun `the calendar schema mirrors the writers`() {
        val schema = databaseSchema(DatabaseKind.CALENDAR)
        assertEquals(
            setOf("Name", "Date", "Hora", "Repetir cada año", "Type"),
            schema.keys().asSequence().toSet()
        )
        assertEquals("title", schema.typeOf("Name"))
        assertEquals("date", schema.typeOf("Date"))
        assertEquals("rich_text", schema.typeOf("Hora"))
        assertEquals("checkbox", schema.typeOf("Repetir cada año"))
        assertEquals("select", schema.typeOf("Type"))
    }

    @Test
    fun `the watch schemas mirror the writers and match each other`() {
        val movies = databaseSchema(DatabaseKind.MOVIES)
        val shows = databaseSchema(DatabaseKind.SHOWS)
        assertEquals(shows.toString(), movies.toString())
        assertEquals(
            setOf("Name", "Quién", "TMDB ID", "Año", "Nota", "Póster", "Enlace", "Sinopsis", "Visto"),
            movies.keys().asSequence().toSet()
        )
        assertEquals("title", movies.typeOf("Name"))
        assertEquals("select", movies.typeOf("Quién"))
        assertEquals("number", movies.typeOf("TMDB ID"))
        assertEquals("number", movies.typeOf("Año"))
        assertEquals("number", movies.typeOf("Nota"))
        assertEquals("url", movies.typeOf("Póster"))
        assertEquals("url", movies.typeOf("Enlace"))
        assertEquals("rich_text", movies.typeOf("Sinopsis"))
        assertEquals("checkbox", movies.typeOf("Visto"))
    }

    @Test
    fun `every schema declares exactly one title property`() {
        DatabaseKind.entries.forEach { kind ->
            val titles = databaseSchema(kind).keys().asSequence().count { databaseSchema(kind).typeOf(it) == "title" }
            assertEquals("title property count for $kind", 1, titles)
        }
    }

    @Test
    fun `page titles come from the title-typed property`() {
        val properties = JSONObject()
            .put("Name", JSONObject().put("title", emptyArray<Any>()))
            .put("Notes", JSONObject().put("rich_text", emptyArray<Any>()))
        val title = org.json.JSONArray()
            .put(JSONObject().put("plain_text", "Mi "))
            .put(JSONObject().put("plain_text", "página"))
        properties.getJSONObject("Name").put("title", title)
        assertEquals("Mi página", pageTitleFromProperties(properties))
    }

    @Test
    fun `pages without a title property yield an empty title`() {
        val properties = JSONObject().put("Notes", JSONObject().put("rich_text", emptyArray<Any>()))
        assertEquals("", pageTitleFromProperties(properties))
        assertEquals("", pageTitleFromProperties(null))
    }

    @Test
    fun `the created labels match every kind in both locales`() {
        for (names in listOf(
            listOf("Calendario", "TODO", "Compra", "Películas", "Series"),
            listOf("Calendar", "TODO", "Shopping", "Movies", "Shows")
        )) {
            val ids = defaultIdsFor(
                listOf(
                    NotionDatabase("cal", names[0]),
                    NotionDatabase("todo", names[1]),
                    NotionDatabase("shop", names[2]),
                    NotionDatabase("movies", names[3]),
                    NotionDatabase("shows", names[4])
                )
            )
            assertTrue(names.all { it.isNotBlank() })
            assertEquals(NotionDbIds("cal", "todo", "shop", "movies", "shows"), ids)
        }
    }
}