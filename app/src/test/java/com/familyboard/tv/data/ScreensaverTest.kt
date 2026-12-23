package com.familyboard.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreensaverTest {

    private fun event(id: String, title: String, date: String, time: String? = null) =
        CalendarEvent(id, title, date, date.substringAfterLast('-').toInt(), "Familia", false, time)

    @Test
    fun idleBelowThresholdDoesNotActivate() {
        assertFalse(ScreensaverIdle.shouldActivate(idleMs = ScreensaverIdle.IDLE_THRESHOLD_MS - 1, blocked = false))
    }

    @Test
    fun idleAtThresholdActivates() {
        assertTrue(ScreensaverIdle.shouldActivate(idleMs = ScreensaverIdle.IDLE_THRESHOLD_MS, blocked = false))
    }

    @Test
    fun blockedOverlayPreventsActivation() {
        assertFalse(ScreensaverIdle.shouldActivate(idleMs = ScreensaverIdle.IDLE_THRESHOLD_MS * 4, blocked = true))
    }

    @Test
    fun rotationCyclesThroughWallpapers() {
        assertEquals(1, WallpaperRotation.nextIndex(3, 0))
        assertEquals(2, WallpaperRotation.nextIndex(3, 1))
        assertEquals(0, WallpaperRotation.nextIndex(3, 2))
    }

    @Test
    fun rotationWithFewerThanTwoWallpapersStays() {
        assertEquals(0, WallpaperRotation.nextIndex(1, 0))
        assertEquals(0, WallpaperRotation.nextIndex(0, 0))
    }

    @Test
    fun startIndexPrefersCurrentWallpaper() {
        assertEquals(2, WallpaperRotation.startIndexFor(3, 2))
        assertEquals(0, WallpaperRotation.startIndexFor(3, -1))
        assertEquals(0, WallpaperRotation.startIndexFor(3, 5))
        assertEquals(0, WallpaperRotation.startIndexFor(0, 1))
    }

    @Test
    fun upcomingEventsReturnsUpToLimitInOrder() {
        val events = listOf(
            event("a", "Dentista", "2026-12-23", "09:00"),
            event("b", "Fútbol", "2026-12-23", "18:00"),
            event("c", "Comida de Ana", "2026-12-24", "10:00")
        )
        val upcoming = events.upcomingEvents("2026-12-23", "12:00", limit = 2)
        assertEquals(listOf("Fútbol", "Comida de Ana"), upcoming.map { it.event.title })
        assertEquals(listOf("2026-12-23", "2026-12-24"), upcoming.map { it.dateStr })
    }

    @Test
    fun upcomingEventsStopsWhenNothingLeft() {
        val events = listOf(event("a", "Dentista", "2026-12-23", "18:00"))
        val upcoming = events.upcomingEvents("2026-12-23", "12:00", limit = 3)
        assertEquals(listOf("Dentista"), upcoming.map { it.event.title })
    }

    @Test
    fun upcomingEventsWithNoEventsIsEmpty() {
        assertTrue(emptyList<CalendarEvent>().upcomingEvents("2026-12-23", "12:00").isEmpty())
    }
}