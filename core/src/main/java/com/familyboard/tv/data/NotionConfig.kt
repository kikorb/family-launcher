package com.familyboard.tv.data

import android.content.SharedPreferences
import java.text.Normalizer

data class NotionDatabase(val id: String, val name: String)

data class NotionDbIds(
    val calendar: String,
    val todos: String,
    val shopping: String,
    val movies: String,
    val shows: String
) {
    companion object {
        val DEFAULT = NotionDbIds(
            calendar = "4122de7c-053e-80f6-bff7-ce0192a61e40",
            todos = "4122de7c-053e-8034-8f3f-d309d27c582a",
            shopping = "4122de7c-053e-8068-95f6-cebbba0eb495",
            movies = "4142de7c-053e-8193-9678-c32f5eba8005",
            shows = "4142de7c-053e-81c5-8dd3-dc00f4769c5d"
        )

        val EMPTY = NotionDbIds("", "", "", "", "")

        fun fromPrefs(prefs: SharedPreferences, fallback: NotionDbIds? = DEFAULT): NotionDbIds {
            val ids = NotionDbIds(
                calendar = prefs.getString("db_calendar", null).orEmpty(),
                todos = prefs.getString("db_todos", null).orEmpty(),
                shopping = prefs.getString("db_shopping", null).orEmpty(),
                movies = prefs.getString("db_movies", null).orEmpty(),
                shows = prefs.getString("db_shows", null).orEmpty()
            )
            if (fallback == null) {
                return NotionDbIds(
                    calendar = ids.calendar.trim(),
                    todos = ids.todos.trim(),
                    shopping = ids.shopping.trim(),
                    movies = ids.movies.trim(),
                    shows = ids.shows.trim()
                )
            }
            return NotionDbIds(
                calendar = ids.calendar.orFallback(fallback.calendar),
                todos = ids.todos.orFallback(fallback.todos),
                shopping = ids.shopping.orFallback(fallback.shopping),
                movies = ids.movies.orFallback(fallback.movies),
                shows = ids.shows.orFallback(fallback.shows)
            )
        }

        fun normalized(calendar: String, todos: String, shopping: String, movies: String, shows: String): NotionDbIds =
            NotionDbIds(
                calendar = calendar.orFallback(DEFAULT.calendar),
                todos = todos.orFallback(DEFAULT.todos),
                shopping = shopping.orFallback(DEFAULT.shopping),
                movies = movies.orFallback(DEFAULT.movies),
                shows = shows.orFallback(DEFAULT.shows)
            )
    }

    fun saveTo(prefs: SharedPreferences) {
        prefs.edit()
            .putString("db_calendar", calendar)
            .putString("db_todos", todos)
            .putString("db_shopping", shopping)
            .putString("db_movies", movies)
            .putString("db_shows", shows)
            .apply()
    }
}

private fun String.orFallback(fallback: String): String = trim().takeIf { it.isNotEmpty() } ?: fallback

private val CALENDAR_SYNONYMS = listOf("calendario", "calendar", "agenda", "eventos", "events")
private val TODOS_SYNONYMS = listOf("todo", "todos", "tareas", "task", "tasks")
private val SHOPPING_SYNONYMS = listOf("compra", "compras", "shopping", "groceries", "mercado")
private val MOVIES_SYNONYMS = listOf("peliculas", "pelicula", "movies", "film", "films")
private val SHOWS_SYNONYMS = listOf("series", "serie", "shows", "show", "tv")

fun defaultIdsFor(discovered: List<NotionDatabase>): NotionDbIds = NotionDbIds(
    calendar = bestMatch(discovered, CALENDAR_SYNONYMS),
    todos = bestMatch(discovered, TODOS_SYNONYMS),
    shopping = bestMatch(discovered, SHOPPING_SYNONYMS),
    movies = bestMatch(discovered, MOVIES_SYNONYMS),
    shows = bestMatch(discovered, SHOWS_SYNONYMS)
)

private fun bestMatch(discovered: List<NotionDatabase>, synonyms: List<String>): String {
    var bestId = ""
    var bestScore = 0
    for (database in discovered) {
        val name = normalizeDatabaseName(database.name)
        for (synonym in synonyms) {
            val score = when {
                name == synonym -> 2
                name.contains(synonym) -> 1
                else -> 0
            }
            if (score > bestScore) {
                bestScore = score
                bestId = database.id
            }
        }
    }
    return bestId
}

fun normalizeDatabaseName(name: String): String =
    Normalizer.normalize(name, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}"), "")
        .trim()
        .lowercase()