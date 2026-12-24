package com.familyboard.tv.data

import android.util.Log
import androidx.annotation.StringRes
import com.familyboard.tv.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

object WeatherClient {
    private val client = OkHttpClient()
    private const val HOURLY_LIMIT = 6
    private val hourFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")

    fun weatherEmoji(code: Int): String = when (code) {
        0 -> "☀️"
        1, 2, 3 -> "⛅"
        45, 48 -> "🌫️"
        51, 53, 55, 61, 63, 65 -> "🌦️"
        80, 81, 82 -> "🌧️"
        95, 96, 99 -> "⛈️"
        else -> "☁️"
    }

    suspend fun fetchWeather(city: WeatherCity): WeatherInfo = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${city.latitude}&longitude=${city.longitude}" +
                "&current_weather=true" +
                "&hourly=temperature_2m,precipitation_probability,weathercode" +
                "&forecast_days=1&timezone=auto"
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext fallback()
                val body = resp.body?.string() ?: return@withContext fallback()
                val json = JSONObject(body)
                val cur = json.getJSONObject("current_weather")
                val temp = cur.getDouble("temperature").toInt()
                val code = cur.getInt("weathercode")
                val hourly = parseHourly(
                    json.optJSONObject("hourly"),
                    LocalDateTime.now().truncatedTo(ChronoUnit.HOURS),
                    HOURLY_LIMIT
                )
                WeatherInfo(temp, weatherCondition(code), weatherEmoji(code), hourly)
            }
        } catch (e: Exception) {
            Log.w("FamilyBoardWeather", "weather fetch failed", e)
            fallback()
        }
    }

    fun parseHourly(
        hourly: JSONObject?,
        now: LocalDateTime,
        limit: Int = HOURLY_LIMIT
    ): List<HourForecast> {
        if (hourly == null) return emptyList()
        val times = hourly.optJSONArray("time") ?: return emptyList()
        val temps = hourly.optJSONArray("temperature_2m")
        val codes = hourly.optJSONArray("weathercode")
        val probs = hourly.optJSONArray("precipitation_probability")
        val nowStr = now.truncatedTo(ChronoUnit.HOURS).format(hourFormatter)
        val start = (0 until times.length()).firstOrNull { times.getString(it) >= nowStr } ?: return emptyList()
        return (start until minOf(start + limit, times.length())).mapNotNull { i ->
            val time = times.getString(i)
            val hour = time.substring(11, 13).toIntOrNull() ?: return@mapNotNull null
            val tempRaw = temps?.optDouble(i, Double.NaN) ?: Double.NaN
            if (tempRaw.isNaN()) return@mapNotNull null
            HourForecast(
                label = "%02dh".format(hour),
                tempC = tempRaw.roundToInt(),
                rainPct = probs?.optInt(i, 0) ?: 0,
                iconEmoji = weatherEmoji(codes?.optInt(i, 0) ?: 0)
            )
        }
    }

    @StringRes
    private fun weatherCondition(code: Int): Int = when (code) {
        0 -> R.string.weather_clear
        1, 2, 3 -> R.string.weather_partly_cloudy
        45, 48 -> R.string.weather_fog
        51, 53, 55, 61, 63, 65 -> R.string.weather_rain
        80, 81, 82 -> R.string.weather_showers
        95, 96, 99 -> R.string.weather_storm
        else -> R.string.weather_cloudy
    }

    private fun fallback() = WeatherInfo(15, R.string.weather_partly_cloudy, "⛅")
}