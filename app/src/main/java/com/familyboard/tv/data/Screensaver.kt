package com.familyboard.tv.data

object ScreensaverIdle {
    const val IDLE_THRESHOLD_MS = 5L * 60L * 1000L

    fun shouldActivate(idleMs: Long, blocked: Boolean): Boolean = !blocked && idleMs >= IDLE_THRESHOLD_MS
}

object WallpaperRotation {
    fun startIndexFor(size: Int, preferred: Int): Int = if (preferred in 0 until size) preferred else 0

    fun nextIndex(size: Int, current: Int): Int = if (size <= 1) 0 else (current + 1) % size
}