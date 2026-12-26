package com.familyboard.tv.data

import android.graphics.Bitmap
import androidx.annotation.StringRes
import com.familyboard.tv.R
import java.util.Locale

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

val BUILT_IN_WALLPAPERS = listOf(
    WallpaperItem("fedora37", "Fedora 37", "file:///android_asset/wallpaper_fedora37.jpg", R.string.wallpaper_included),
    WallpaperItem("fedora42", "Fedora 42", "file:///android_asset/wallpaper_fedora42.jpg", R.string.wallpaper_included),
    WallpaperItem("fedora43", "Fedora 43", "file:///android_asset/wallpaper_fedora43.jpg", R.string.wallpaper_included)
)

enum class EntryKind { TASK, GROCERY, EVENT, MOVIE, SHOW, WALLPAPER }

data class EntryForm(
    val kind: EntryKind,
    val editId: String? = null,
    val initialText: String = "",
    val initialOption: String = "",
    val dateStr: String? = null,
    val initialRepeat: Boolean = false,
    val initialTime: String? = null,
    val initialDueDate: String? = null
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

data class NotionSettingsUi(
    val ids: NotionDbIds,
    val token: String
)