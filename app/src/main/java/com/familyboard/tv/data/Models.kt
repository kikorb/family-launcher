package com.familyboard.tv.data

import android.graphics.Bitmap
import androidx.annotation.StringRes
import com.familyboard.tv.R
import java.time.LocalDate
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
    val completedAt: Long? = null
)

data class GroceryItem(
    val id: String,
    val text: String,
    val category: String,
    val completed: Boolean,
    val completedAt: Long? = null
)

data class InstalledApp(
    val id: String,
    val name: String,
    val packageName: String,
    val color: Long,
    val iconEmoji: String,
    val isFavorite: Boolean,
    val iconBitmap: Bitmap? = null
)

data class WeatherInfo(
    val tempC: Int,
    @StringRes val conditionRes: Int,
    val iconEmoji: String,
    val hourly: List<HourForecast> = emptyList()
)

data class HourForecast(
    val label: String,
    val tempC: Int,
    val rainPct: Int,
    val iconEmoji: String
)

data class WeatherCity(
    val name: String,
    val latitude: Double,
    val longitude: Double
)

object WeatherCities {
    val all = listOf(
        WeatherCity("Granada", 37.1773, -3.5986),
        WeatherCity("Madrid", 40.4168, -3.7038),
        WeatherCity("Barcelona", 41.3874, 2.1686),
        WeatherCity("Valencia", 39.4699, -0.3763),
        WeatherCity("Sevilla", 37.3891, -5.9845),
        WeatherCity("Málaga", 36.7196, -4.4200),
        WeatherCity("Bilbao", 43.2630, -2.9350),
        WeatherCity("Zaragoza", 41.6488, -0.8891),
        WeatherCity("Murcia", 37.9922, -1.1307),
        WeatherCity("Alicante", 38.3452, -0.4810),
        WeatherCity("Córdoba", 37.8882, -4.7796),
        WeatherCity("Vigo", 42.2406, -8.7208)
    )

    val default = all.first()

    fun resolve(name: String?): WeatherCity {
        val normalized = normalizeCityName(name)
        return all.firstOrNull { normalizeCityName(it.name) == normalized } ?: default
    }

    private fun normalizeCityName(name: String?): String {
        val stripped = java.text.Normalizer.normalize(name?.trim() ?: "", java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
        return stripped.lowercase(Locale.ROOT)
    }
}

enum class ActiveSection {
    CENTER,
    MONTH,
    LISTS,
    APPS,
    WATCH,
    SETTINGS
}

enum class CenterFocusArea {
    DOCK,
    ARROW_UP,
    ARROW_DOWN,
    ARROW_LEFT,
    ARROW_RIGHT
}

data class WallpaperItem(
    val id: String,
    val name: String,
    val assetPath: String,
    @StringRes val subtitleRes: Int = 0
)

private const val SEVEN_DAYS_MS = 7L * 24L * 60L * 60L * 1000L

fun List<FamilyTask>.visibleTasks(now: Long = System.currentTimeMillis()): List<FamilyTask> =
    filter { !it.completed || it.completedAt == null || now - it.completedAt < SEVEN_DAYS_MS }

fun List<GroceryItem>.visibleGroceries(now: Long = System.currentTimeMillis()): List<GroceryItem> =
    filter { !it.completed || it.completedAt == null || now - it.completedAt < SEVEN_DAYS_MS }

val BUILT_IN_WALLPAPERS = listOf(
    WallpaperItem("fedora37", "Fedora 37", "file:///android_asset/wallpaper_fedora37.jpg", R.string.wallpaper_included),
    WallpaperItem("fedora42", "Fedora 42", "file:///android_asset/wallpaper_fedora42.jpg", R.string.wallpaper_included),
    WallpaperItem("fedora43", "Fedora 43", "file:///android_asset/wallpaper_fedora43.jpg", R.string.wallpaper_included)
)

data class NotionOptions(
    val who: List<String> = emptyList(),
    val groceryTypes: List<String> = emptyList(),
    val eventTypes: List<String> = emptyList(),
    val watchWho: List<String> = emptyList()
)

enum class EntryKind { TASK, GROCERY, EVENT, MOVIE, SHOW, WALLPAPER }

data class EntryForm(
    val kind: EntryKind,
    val editId: String? = null,
    val initialText: String = "",
    val initialOption: String = "",
    val dateStr: String? = null,
    val initialRepeat: Boolean = false,
    val initialTime: String? = null
)

object WallpaperCatalog {
    var builtIns: List<WallpaperItem> = BUILT_IN_WALLPAPERS
        private set

    fun load(bundledAssets: Set<String>) {
        builtIns = BUILT_IN_WALLPAPERS.filter { it.assetPath.substringAfterLast('/') in bundledAssets }
            .ifEmpty { BUILT_IN_WALLPAPERS.take(1) }
    }
}

data class WallpaperResult(
    val id: String,
    val source: String,
    val thumbUrl: String,
    val fullUrl: String,
    val label: String
)

data class WallpaperSearchUi(
    val query: String,
    val results: List<WallpaperResult>?,
    val hasPrev: Boolean = false,
    val hasMore: Boolean = false,
    val busy: String? = null,
    val message: String? = null,
    val failed: Boolean = false
)

fun WallpaperItem.isCustom(): Boolean = !assetPath.startsWith("file:///android_asset/")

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

fun eventMinutes(time: String?): Int? {
    val normalized = normalizeEventTime(time) ?: return null
    return normalized.substringBefore(":").toInt() * 60 + normalized.substringAfter(":").toInt()
}

private val spokenTimePattern = Regex("""(?i)(?:^|\s)a\s+las\s+(\d{1,2})[:h.]\s?(\d{2})""")

fun splitSpokenEventTime(text: String): Pair<String, String?> {
    val match = spokenTimePattern.find(text) ?: return text.trim() to null
    val time = normalizeEventTime("${match.groupValues[1]}:${match.groupValues[2]}")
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
