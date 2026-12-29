package com.familyboard.tv.data

import android.graphics.Bitmap
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class CalendarEvent(
    val id: String,
    val title: String,
    val date: String,
    val dayOfMonth: Int,
    val type: String,
    val repeatsYearly: Boolean = false,
    val time: String? = null
)

data class FamilyTask(
    val id: String,
    val text: String,
    val assignee: String,
    val completed: Boolean,
    val completedAt: Long? = null,
    val dueDate: String? = null
)

data class GroceryItem(
    val id: String,
    val text: String,
    val category: String,
    val completed: Boolean,
    val completedAt: Long? = null
)

private const val SEVEN_DAYS_MS = 7L * 24L * 60L * 60L * 1000L

fun List<FamilyTask>.visibleTasks(now: Long = System.currentTimeMillis()): List<FamilyTask> =
    filter { !it.completed || it.completedAt == null || now - it.completedAt < SEVEN_DAYS_MS }

fun List<FamilyTask>.dueOn(dateStr: String): List<FamilyTask> = filter { it.dueDate == dateStr }

fun dayHasAnything(events: List<CalendarEvent>, tasks: List<FamilyTask>, dateStr: String): Boolean =
    events.any { it.occursOn(dateStr) } || tasks.any { it.dueDate == dateStr }

fun FamilyTask.isOverdue(today: String): Boolean =
    !completed && dueDate != null && dueDate < today

fun List<GroceryItem>.visibleGroceries(now: Long = System.currentTimeMillis()): List<GroceryItem> =
    filter { !it.completed || it.completedAt == null || now - it.completedAt < SEVEN_DAYS_MS }

data class NotionOptions(
    val who: List<String> = emptyList(),
    val groceryTypes: List<String> = emptyList(),
    val eventTypes: List<String> = emptyList(),
    val watchWho: List<String> = emptyList()
)

fun localizedDateFormat(pattern: String): String =
    if (Locale.getDefault().language == "es") pattern else pattern.replace("'de' ", "")

private fun isLeapYear(year: Int) = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)

fun CalendarEvent.occursOn(dateStr: String): Boolean {
    if (date == dateStr) return true
    if (!repeatsYearly || date.length < 10 || dateStr.length < 10) return false
    val firstYear = date.substring(0, 4).toIntOrNull() ?: return false
    val year = dateStr.substring(0, 4).toIntOrNull() ?: return false
    if (year < firstYear) return false
    val monthDay = date.substring(5, 10)
    val targetMonthDay = dateStr.substring(5, 10)
    return monthDay == targetMonthDay ||
        (monthDay == "02-29" && targetMonthDay == "02-28" && !isLeapYear(year))
}

fun normalizeEventTime(raw: String?): String? {
    val match = Regex("""^(\d{1,2})[:hH.](\d{1,2})$""").find(raw?.trim() ?: "") ?: return null
    val hour = match.groupValues[1].toInt()
    val minute = match.groupValues[2].toInt()
    if (hour > 23 || minute > 59) return null
    return "%02d:%02d".format(hour, minute)
}

private val dueDatePatterns = listOf(
    DateTimeFormatter.ofPattern("yyyy-MM-dd"),
    DateTimeFormatter.ofPattern("d/M/yyyy"),
    DateTimeFormatter.ofPattern("d/M/yy")
)

fun normalizeDueDate(raw: String?): String? {
    val trimmed = raw?.trim() ?: return null
    if (trimmed.isEmpty()) return null
    dueDatePatterns.forEach { pattern ->
        runCatching { return LocalDate.parse(trimmed, pattern).toString() }
    }
    return null
}

fun formatDueDate(dateStr: String, locale: Locale = Locale.getDefault()): String =
    runCatching {
        LocalDate.parse(dateStr)
            .format(DateTimeFormatter.ofPattern(localizedDateFormat("d 'de' MMMM"), locale))
            .replaceFirstChar { it.uppercase(locale) }
    }.getOrDefault(dateStr)

fun eventMinutes(time: String?): Int? {
    val normalized = normalizeEventTime(time) ?: return null
    return normalized.substringBefore(":").toInt() * 60 + normalized.substringAfter(":").toInt()
}

private val spokenTimePattern = Regex(
    """(?i)(?:^|\s)(?:a\s+las|at)\s+(\d{1,2})[:h.]\s?(\d{2})\s*([ap]\.?\s?m\.?)?"""
)

fun splitSpokenEventTime(text: String): Pair<String, String?> {
    val match = spokenTimePattern.find(text) ?: return text.trim() to null
    val hour0 = match.groupValues[1].toIntOrNull() ?: return text.trim() to null
    val minute = match.groupValues[2].toIntOrNull() ?: return text.trim() to null
    val meridiem = match.groupValues[3].lowercase().filter { it == 'a' || it == 'm' || it == 'p' }
    var hour = hour0
    if (meridiem == "pm" && hour in 1..11) hour += 12
    if (meridiem == "am" && hour == 12) hour = 0
    val time = normalizeEventTime("$hour:$minute")
    val title = text.substring(0, match.range.first).trim()
    return (title.ifEmpty { text.trim() }) to time
}

fun List<CalendarEvent>.sortedForDisplay(): List<CalendarEvent> = sortedWith(
    compareBy<CalendarEvent> { if (it.time.isNullOrBlank()) 0 else 1 }
        .thenBy { eventMinutes(it.time) ?: 0 }
)

fun List<CalendarEvent>.orderedForDay(dateStr: String): List<CalendarEvent> =
    filter { it.occursOn(dateStr) }.sortedForDisplay()

data class NextEvent(val event: CalendarEvent, val dateStr: String)

fun List<CalendarEvent>.nextUpcomingEvent(today: String, nowTime: String, horizonDays: Int = 400): NextEvent? {
    val nowMinutes = eventMinutes(nowTime) ?: 0
    val todays = filter { it.occursOn(today) }
    val soonestToday = todays
        .mapNotNull { ev -> eventMinutes(ev.time)?.let { minutes -> minutes to ev } }
        .filter { it.first >= nowMinutes }
        .minByOrNull { it.first }
    if (soonestToday != null) return NextEvent(soonestToday.second, today)
    todays.firstOrNull { it.time.isNullOrBlank() }?.let { return NextEvent(it, today) }
    var cursor = today
    repeat(horizonDays) {
        cursor = LocalDate.parse(cursor).plusDays(1).toString()
        val dayEvents = filter { it.occursOn(cursor) }
        if (dayEvents.isNotEmpty()) return NextEvent(dayEvents.sortedForDisplay().first(), cursor)
    }
    return null
}

fun List<CalendarEvent>.upcomingEvents(today: String, nowTime: String, limit: Int = 2): List<NextEvent> {
    val out = mutableListOf<NextEvent>()
    var remaining = this
    repeat(limit) {
        val next = remaining.nextUpcomingEvent(today, nowTime) ?: return out
        out.add(next)
        remaining = remaining.filter { it.id != next.event.id }
    }
    return out
}

fun getPgRating(title: String, tmdbId: Long? = null, isShow: Boolean = false): String {
    val clean = title.lowercase()
    return when {
        clean.contains("león") || clean.contains("lion") || clean.contains("bluey") || clean.contains("pocoyo") || clean.contains("peppa") -> "G"
        clean.contains("inside out") || clean.contains("revés") || clean.contains("moana") || clean.contains("vaiana") || clean.contains("percy") || clean.contains("spider") || clean.contains("shrek") || clean.contains("mario") -> "PG"
        clean.contains("stranger") || clean.contains("dragon ball") || clean.contains("avengers") || clean.contains("batman") -> "PG-13"
        clean.contains("animatrix") || clean.contains("matrix") || clean.contains("deadpool") || clean.contains("game of thrones") -> "R"
        else -> if (isShow) "TV-PG" else "PG"
    }
}

data class WatchItem(
    val id: String,
    val title: String,
    val year: Int?,
    val posterUrl: String,
    val rating: Double?,
    val overview: String,
    val who: String,
    val watched: Boolean,
    val watchedAt: Long? = null,
    val tmdbId: Long? = null,
    val createdAt: Long = 0L,
    val pg: String = getPgRating(title, tmdbId, false)
)

data class TmdbResult(
    val id: Long,
    val title: String,
    val year: Int?,
    val posterUrl: String,
    val rating: Double?,
    val overview: String,
    val isShow: Boolean
) {
    val link: String get() = "https://www.themoviedb.org/${if (isShow) "tv" else "movie"}/$id"
}

data class TmdbProvider(
    val id: Long,
    val name: String,
    val logoUrl: String,
    val kind: String,
    val deepLink: String = "",
    val iconBitmap: Bitmap? = null
)

data class WatchmodeSource(
    val id: Long,
    val name: String,
    val type: String,
    val webUrl: String,
    val deepLink: String,
    val price: Double?,
    val format: String?
)

fun List<WatchItem>.visibleWatch(now: Long = System.currentTimeMillis()): List<WatchItem> =
    filter { !it.watched || it.watchedAt == null || now - it.watchedAt < 7L * 24L * 60L * 60L * 1000L }