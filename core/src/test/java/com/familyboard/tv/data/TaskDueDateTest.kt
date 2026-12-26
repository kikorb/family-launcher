package com.familyboard.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class TaskDueDateTest {

    private fun task(id: String, dueDate: String?, completed: Boolean = false) =
        FamilyTask(id, "tarea $id", "", completed, null, dueDate)

    @Test
    fun `dueOn returns only tasks due that day`() {
        val tasks = listOf(task("a", "2026-12-28"), task("b", "2026-12-30"), task("c", null))
        assertEquals(listOf("a"), tasks.dueOn("2026-12-28").map { it.id })
        assertTrue(tasks.dueOn("2026-12-29").isEmpty())
    }

    @Test
    fun `dayHasAnything counts events and due tasks`() {
        val events = listOf(CalendarEvent("e1", "Cumple", "2026-12-28", 28, "", repeatsYearly = false))
        val tasks = listOf(task("a", "2026-12-28"), task("b", null))
        assertTrue(dayHasAnything(events, tasks, "2026-12-28"))
        assertTrue(dayHasAnything(emptyList(), tasks, "2026-12-28"))
        assertFalse(dayHasAnything(events, tasks, "2026-12-29"))
        assertFalse(dayHasAnything(emptyList(), listOf(task("c", null)), "2026-12-29"))
    }

    @Test
    fun `isOverdue only for open tasks past their date`() {
        val today = "2026-12-28"
        assertTrue(task("a", "2026-12-27").isOverdue(today))
        assertFalse(task("b", "2026-12-27", completed = true).isOverdue(today))
        assertFalse(task("c", "2026-12-28").isOverdue(today))
        assertFalse(task("d", null).isOverdue(today))
    }

    @Test
    fun `normalizeDueDate accepts iso and d-m-yyyy`() {
        assertEquals("2026-12-28", normalizeDueDate("2026-12-28"))
        assertEquals("2026-12-28", normalizeDueDate("28/12/2026"))
        assertEquals("2026-12-28", normalizeDueDate(" 28/12/26 "))
        assertNull(normalizeDueDate(""))
        assertNull(normalizeDueDate(null))
        assertNull(normalizeDueDate("mañana"))
        assertNull(normalizeDueDate("32/13/2026"))
    }

    @Test
    fun `formatDueDate is locale aware`() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("es"))
            assertEquals("28 de diciembre", formatDueDate("2026-12-28"))
            Locale.setDefault(Locale.ENGLISH)
            assertEquals("28 December", formatDueDate("2026-12-28"))
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun `formatDueDate falls back to the raw string when unparseable`() {
        assertEquals("no-es-fecha", formatDueDate("no-es-fecha"))
    }
}