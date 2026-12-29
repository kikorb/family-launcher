package com.familyboard.tv.data

import android.util.Log
import com.familyboard.tv.core.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

object TmdbClient {
    private const val TAG = "FamilyBoardTmdb"
    private const val IMAGE_BASE = "https://image.tmdb.org/t/p/w342"
    private val language: String get() = Locale.getDefault().toLanguageTag().ifBlank { "es-ES" }
    private val providerRegion: String get() = Locale.getDefault().country.ifBlank { "ES" }
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun search(query: String, isShow: Boolean): List<TmdbResult>? = withContext(Dispatchers.IO) {
        if (BuildConfig.TMDB_API_KEY.isEmpty() || query.isBlank()) return@withContext emptyList()
        try {
            val url = "https://api.themoviedb.org/3/search/${if (isShow) "tv" else "movie"}".toHttpUrl().newBuilder()
                .addQueryParameter("api_key", BuildConfig.TMDB_API_KEY)
                .addQueryParameter("language", language)
                .addQueryParameter("include_adult", "false")
                .addQueryParameter("query", query.trim())
                .build()
            client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val results = JSONObject(resp.body?.string() ?: "{}").optJSONArray("results") ?: return@withContext emptyList()
                (0 until minOf(results.length(), 8)).map { i ->
                    val r = results.getJSONObject(i)
                    val date = r.optString(if (isShow) "first_air_date" else "release_date", "")
                    val poster = r.optString("poster_path", "")
                    TmdbResult(
                        id = r.optLong("id"),
                        title = r.optString(if (isShow) "name" else "title", ""),
                        year = date.take(4).toIntOrNull(),
                        posterUrl = if (poster.isNotEmpty() && poster != "null") IMAGE_BASE + poster else "",
                        rating = r.optDouble("vote_average", 0.0).takeIf { it > 0.0 },
                        overview = r.optString("overview", ""),
                        isShow = isShow
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "search failed", e)
            null
        }
    }

    suspend fun watchProviders(tmdbId: Long, isShow: Boolean): List<TmdbProvider>? = withContext(Dispatchers.IO) {
        if (BuildConfig.TMDB_API_KEY.isEmpty() || tmdbId <= 0L) return@withContext null
        try {
            val url = "https://api.themoviedb.org/3/${if (isShow) "tv" else "movie"}/$tmdbId/watch/providers".toHttpUrl()
                .newBuilder()
                .addQueryParameter("api_key", BuildConfig.TMDB_API_KEY)
                .build()
            client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val root = JSONObject(resp.body?.string() ?: "{}")
                val results = root.optJSONObject("results") ?: return@withContext emptyList()
                val region = results.optJSONObject(providerRegion) ?: return@withContext emptyList()
                val flat = parseProviders(region.optJSONArray("flatrate"), "flatrate")
                val rent = parseProviders(region.optJSONArray("rent"), "rent")
                val buy = parseProviders(region.optJSONArray("buy"), "buy")
                (flat + rent + buy).distinctBy { it.id }
            }
        } catch (e: Exception) {
            Log.w(TAG, "watchProviders failed", e)
            null
        }
    }

    private fun parseProviders(arr: JSONArray?, kind: String): List<TmdbProvider> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val p = arr.getJSONObject(i)
            val name = p.optString("provider_name", "")
            if (name.isBlank()) return@mapNotNull null
            val logo = p.optString("logo_path", "")
            TmdbProvider(
                id = p.optLong("provider_id"),
                name = name,
                logoUrl = if (logo.isNotEmpty() && logo != "null") "https://image.tmdb.org/t/p/w92$logo" else "",
                kind = kind
            )
        }
    }
}
