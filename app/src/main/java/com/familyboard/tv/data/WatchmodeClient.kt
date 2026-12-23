package com.familyboard.tv.data

import android.util.Log
import com.familyboard.tv.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object WatchmodeClient {
    private const val TAG = "FamilyBoardWatchmode"
    private const val REGION = "ES"
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    val enabled: Boolean get() = BuildConfig.WATCHMODE_API_KEY.isNotBlank()

    suspend fun sources(tmdbId: Long, isShow: Boolean): List<WatchmodeSource>? = withContext(Dispatchers.IO) {
        if (!enabled || tmdbId <= 0L) return@withContext null
        try {
            val ref = "${if (isShow) "tv" else "movie"}-$tmdbId"
            val url = "https://api.watchmode.com/v1/title/$ref/sources/".toHttpUrl().newBuilder()
                .addQueryParameter("regions", REGION)
                .build()
            val request = Request.Builder()
                .url(url)
                .header("X-API-Key", BuildConfig.WATCHMODE_API_KEY)
                .build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val arr = org.json.JSONArray(resp.body?.string() ?: "[]")
                val sources = (0 until arr.length()).mapNotNull { i ->
                    val s = arr.getJSONObject(i)
                    val name = s.optString("name", "").trim()
                    if (name.isBlank()) return@mapNotNull null
                    val webUrl = s.optString("web_url", "").takeIf { it.isNotBlank() } ?: ""
                    WatchmodeSource(
                        id = s.optLong("source_id"),
                        name = name,
                        type = s.optString("type", ""),
                        webUrl = webUrl,
                        deepLink = bestLink(s),
                        price = if (s.isNull("price")) null else s.optDouble("price"),
                        format = s.optString("format", "").takeIf { it.isNotBlank() }
                    )
                }
                dedupeByService(sources)
            }
        } catch (e: Exception) {
            Log.w(TAG, "sources failed", e)
            null
        }
    }

    internal fun dedupeByService(sources: List<WatchmodeSource>): List<WatchmodeSource> {
        val byName = LinkedHashMap<String, WatchmodeSource>()
        for (s in sources) {
            val key = s.name.lowercase()
            val existing = byName[key]
            if (existing == null || typeRank(s.type) < typeRank(existing.type)) byName[key] = s
        }
        return byName.values.toList()
    }

    internal fun typeRank(type: String): Int = when (type) {
        "sub", "flatrate" -> 0
        "free" -> 1
        "rent" -> 2
        "buy" -> 3
        else -> 4
    }

    private fun bestLink(s: JSONObject): String {
        val tv = s.optString("android_tv_url", "")
        if (tv.contains("://")) return tv
        val android = s.optString("android_url", "")
        if (android.contains("://")) return android
        return s.optString("web_url", "").takeIf { it.contains("://") } ?: ""
    }
}