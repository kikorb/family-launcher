package com.familyboard.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EventTimeTest {

    private fun event(id: String, title: String, date: String, time: String? = null, repeats: Boolean = false) =
        CalendarEvent(id, title, date, date.substringAfterLast('-').toInt(), "Familia", repeats, time)

    @Test
    fun normalizesVariousTimeFormats() {
        assertEquals("09:30", normalizeEventTime("9:30"))
        assertEquals("09:05", normalizeEventTime("9h05"))
        assertEquals("23:59", normalizeEventTime("23:59"))
        assertEquals("09:30", normalizeEventTime(" 09:30 "))
        assertNull(normalizeEventTime("24:00"))
        assertNull(normalizeEventTime("9:75"))
        assertNull(normalizeEventTime(""))
        assertNull(normalizeEventTime(null))
    }

    @Test
    fun splitsSpokenTimeFromTitle() {
        val (title, time) = splitSpokenEventTime("Cumple de Lucía a las 16:30")
        assertEquals("Cumple de Lucía", title)
        assertEquals("16:30", time)
        val plain = splitSpokenEventTime("Revisión médica")
        assertEquals("Revisión médica", plain.first)
        assertNull(plain.second)
    }

    @Test
    fun splitsSpokenTimeInEnglish() {
        val (title, time) = splitSpokenEventTime("Dinner at 20:30")
        assertEquals("Dinner", title)
        assertEquals("20:30", time)
    }

    @Test
    fun splitsSpokenTimeWithMeridiem() {
        val (title, time) = splitSpokenEventTime("Dinner at 8:30 pm")
        assertEquals("Dinner", title)
        assertEquals("20:30", time)
        val (amTitle, amTime) = splitSpokenEventTime("Breakfast at 8:30 a.m.")
        assertEquals("Breakfast", amTitle)
        assertEquals("08:30", amTime)
    }

    @Test
    fun allDayEventsSortBeforeTimedOnes() {
        val events = listOf(
            event("a", "Reunión", "2026-03-14", "16:00"),
            event("b", "Todo el día", "2026-03-14"),
            event("c", "Mañana", "2026-03-14", "09:00")
        )
        assertEquals(listOf("b", "c", "a"), events.sortedForDisplay().map { it.id })
    }

    @Test
    fun nextUpcomingPrefersUpcomingToday() {
        val events = listOf(
            event("past", "Pasada", "2026-03-14", "08:00"),
            event("later", "Después", "2026-03-14", "17:00"),
            event("next", "Próxima", "2026-03-14", "15:00"),
            event("tomorrow", "Mañana", "2026-03-15", "09:00")
        )
        val next = events.nextUpcomingEvent("2026-03-14", "13:00")
        assertEquals("next", next?.event?.id)
        assertEquals("2026-03-14", next?.dateStr)
    }

    @Test
    fun nextUpcomingFallsBackToSoonestFuture() {
        val events = listOf(
            event("later", "Después", "2026-03-14", "17:00"),
            event("tomorrow", "Mañana", "2026-03-15", "09:00")
        )
        val next = events.nextUpcomingEvent("2026-03-14", "20:00")
        assertEquals("tomorrow", next?.event?.id)
        assertEquals("2026-03-15", next?.dateStr)
    }

    @Test
    fun nextUpcomingIncludesYearlyRepeatEvents() {
        val events = listOf(
            event("birthday", "Cumple de Lucía", "2026-03-14", "16:00", repeats = true),
            event("unrelated", "Otro", "2026-05-01", "10:00")
        )
        val next = events.nextUpcomingEvent("2027-03-14", "08:00")
        assertEquals("birthday", next?.event?.id)
        assertEquals("2027-03-14", next?.dateStr)
    }

    @Test
    fun nextUpcomingReturnsNullWhenEmpty() {
        assertNull(emptyList<CalendarEvent>().nextUpcomingEvent("2026-03-14", "08:00"))
    }
}