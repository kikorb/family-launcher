package com.familyboard.tv.data

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class WeatherTest {

    @Test
    fun `resolve matches exact city names`() {
        assertEquals("Madrid", WeatherCities.resolve("Madrid").name)
    }

    @Test
    fun `resolve is case insensitive`() {
        assertEquals("Granada", WeatherCities.resolve("GRANADA").name)
        assertEquals("Barcelona", WeatherCities.resolve("barcelona").name)
    }

    @Test
    fun `resolve ignores accents and spaces`() {
        assertEquals("Málaga", WeatherCities.resolve("malaga").name)
        assertEquals("Murcia", WeatherCities.resolve("  múrcia ").name)
    }

    @Test
    fun `resolve falls back to Granada for unknown or missing city`() {
        assertEquals("Granada", WeatherCities.resolve("Tokio").name)
        assertEquals("Granada", WeatherCities.resolve(null).name)
        assertEquals("Granada", WeatherCities.resolve("").name)
    }

    @Test
    fun `resolve keeps known city coordinates`() {
        val granada = WeatherCities.resolve("Granada")
        assertEquals(37.1773, granada.latitude, 0.0001)
        assertEquals(-3.5986, granada.longitude, 0.0001)
    }

    @Test
    fun `parseHourly starts at the current hour and respects the limit`() {
        val hourly = hourlyJson(
            times = listOf("2026-12-23T12:00", "2026-12-23T13:00", "2026-12-23T14:00", "2026-12-23T15:00"),
            temps = listOf(10.4, 12.6, 14.0, 15.0),
            codes = listOf(0, 3, 61, 95),
            probs = listOf(0, 10, 70, 90)
        )
        val result = WeatherClient.parseHourly(hourly, LocalDateTime.of(2026, 12, 23, 13, 10))
        assertEquals(listOf("13h", "14h", "15h"), result.map { it.label })
        assertEquals(listOf(13, 14, 15), result.map { it.tempC })
        assertEquals(listOf(10, 70, 90), result.map { it.rainPct })
        assertEquals("⛅", result[0].iconEmoji)
        assertEquals("🌦️", result[1].iconEmoji)
        assertEquals("⛈️", result[2].iconEmoji)
    }

    @Test
    fun `parseHourly caps at the limit`() {
        val hourly = hourlyJson(
            times = (0..5).map { "2026-12-23T%02d:00".format(10 + it) },
            temps = List(6) { 12.0 + it },
            codes = List(6) { 0 },
            probs = List(6) { 0 }
        )
        val result = WeatherClient.parseHourly(hourly, LocalDateTime.of(2026, 12, 23, 10, 0), limit = 3)
        assertEquals(3, result.size)
    }

    @Test
    fun `parseHourly tolerates missing hourly data and missing rain probability`() {
        assertTrue(WeatherClient.parseHourly(null, LocalDateTime.now()).isEmpty())
        val hourly = hourlyJson(
            times = listOf("2026-12-23T13:00"),
            temps = listOf(12.0),
            codes = listOf(0),
            probs = null
        )
        val result = WeatherClient.parseHourly(hourly, LocalDateTime.of(2026, 12, 23, 13, 0))
        assertEquals(1, result.size)
        assertEquals(0, result[0].rainPct)
    }

    private fun hourlyJson(
        times: List<String>,
        temps: List<Double>,
        codes: List<Int>,
        probs: List<Int>?
    ): JSONObject {
        val obj = JSONObject()
        obj.put("time", JSONArray(times))
        obj.put("temperature_2m", JSONArray(temps))
        obj.put("weathercode", JSONArray(codes))
        if (probs != null) obj.put("precipitation_probability", JSONArray(probs))
        return obj
    }
}