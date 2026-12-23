package com.familyboard.tv.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class FamilyDataCache(
    val events: List<CalendarEvent>,
    val todos: List<FamilyTask>,
    val groceries: List<GroceryItem>,
    val movies: List<WatchItem>,
    val shows: List<WatchItem>
)

object NotionCache {
    private const val FILE_NAME = "notion_cache.json"

    private fun cacheFile(context: Context): File = File(context.filesDir, FILE_NAME)

    suspend fun save(context: Context, cache: FamilyDataCache) = withContext(Dispatchers.IO) {
        runCatching {
            cacheFile(context).writeText(encode(cache))
        }
    }

    suspend fun load(context: Context): FamilyDataCache? = withContext(Dispatchers.IO) {
        runCatching {
            val file = cacheFile(context)
            if (!file.exists()) return@runCatching null
            decode(file.readText())
        }.getOrNull()
    }

    internal fun encode(cache: FamilyDataCache): String {
        val root = JSONObject()
            .put("events", cache.events.toJsonArray(::eventToJson))
            .put("todos", cache.todos.toJsonArray(::taskToJson))
            .put("groceries", cache.groceries.toJsonArray(::groceryToJson))
            .put("movies", cache.movies.toJsonArray(::watchToJson))
            .put("shows", cache.shows.toJsonArray(::watchToJson))
        return root.toString()
    }

    internal fun decode(json: String): FamilyDataCache? = runCatching {
        val root = JSONObject(json)
        FamilyDataCache(
            events = root.getJSONArray("events").fromJson(::eventFromJson),
            todos = root.getJSONArray("todos").fromJson(::taskFromJson),
            groceries = root.getJSONArray("groceries").fromJson(::groceryFromJson),
            movies = root.getJSONArray("movies").fromJson(::watchFromJson),
            shows = root.getJSONArray("shows").fromJson(::watchFromJson)
        )
    }.getOrNull()

    private fun eventToJson(e: CalendarEvent): JSONObject = JSONObject()
        .put("id", e.id)
        .put("title", e.title)
        .put("date", e.date)
        .put("dayOfMonth", e.dayOfMonth)
        .put("type", e.type)
        .put("repeatsYearly", e.repeatsYearly)
        .put("time", e.time ?: JSONObject.NULL)

    private fun eventFromJson(o: JSONObject): CalendarEvent = CalendarEvent(
        id = o.getString("id"),
        title = o.getString("title"),
        date = o.getString("date"),
        dayOfMonth = o.getInt("dayOfMonth"),
        type = o.getString("type"),
        repeatsYearly = o.optBoolean("repeatsYearly", false),
        time = o.stringOrNull("time")
    )

    private fun taskToJson(t: FamilyTask): JSONObject = JSONObject()
        .put("id", t.id)
        .put("text", t.text)
        .put("assignee", t.assignee)
        .put("completed", t.completed)
        .put("completedAt", t.completedAt ?: JSONObject.NULL)

    private fun taskFromJson(o: JSONObject): FamilyTask = FamilyTask(
        id = o.getString("id"),
        text = o.getString("text"),
        assignee = o.getString("assignee"),
        completed = o.getBoolean("completed"),
        completedAt = o.longOrNull("completedAt")
    )

    private fun groceryToJson(g: GroceryItem): JSONObject = JSONObject()
        .put("id", g.id)
        .put("text", g.text)
        .put("category", g.category)
        .put("completed", g.completed)
        .put("completedAt", g.completedAt ?: JSONObject.NULL)

    private fun groceryFromJson(o: JSONObject): GroceryItem = GroceryItem(
        id = o.getString("id"),
        text = o.getString("text"),
        category = o.getString("category"),
        completed = o.getBoolean("completed"),
        completedAt = o.longOrNull("completedAt")
    )

    private fun watchToJson(w: WatchItem): JSONObject = JSONObject()
        .put("id", w.id)
        .put("title", w.title)
        .put("year", w.year ?: JSONObject.NULL)
        .put("posterUrl", w.posterUrl)
        .put("rating", w.rating ?: JSONObject.NULL)
        .put("overview", w.overview)
        .put("who", w.who)
        .put("watched", w.watched)
        .put("watchedAt", w.watchedAt ?: JSONObject.NULL)
        .put("tmdbId", w.tmdbId ?: JSONObject.NULL)
        .put("createdAt", w.createdAt)

    private fun watchFromJson(o: JSONObject): WatchItem = WatchItem(
        id = o.getString("id"),
        title = o.getString("title"),
        year = o.intOrNull("year"),
        posterUrl = o.optString("posterUrl", ""),
        rating = o.doubleOrNull("rating"),
        overview = o.optString("overview", ""),
        who = o.optString("who", ""),
        watched = o.getBoolean("watched"),
        watchedAt = o.longOrNull("watchedAt"),
        tmdbId = o.longOrNull("tmdbId"),
        createdAt = o.optLong("createdAt", 0L)
    )

    private fun <T> List<T>.toJsonArray(transform: (T) -> JSONObject): JSONArray {
        val arr = JSONArray()
        forEach { arr.put(transform(it)) }
        return arr
    }

    private fun <T> JSONArray.fromJson(parse: (JSONObject) -> T): List<T> =
        (0 until length()).map { parse(getJSONObject(it)) }

    private fun JSONObject.intOrNull(key: String): Int? =
        if (isNull(key)) null else optInt(key)

    private fun JSONObject.stringOrNull(key: String): String? =
        if (isNull(key)) null else optString(key)

    private fun JSONObject.longOrNull(key: String): Long? =
        if (isNull(key)) null else optLong(key)

    private fun JSONObject.doubleOrNull(key: String): Double? =
        if (isNull(key)) null else optDouble(key)
}