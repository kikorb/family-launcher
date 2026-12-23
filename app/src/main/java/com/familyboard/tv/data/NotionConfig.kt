package com.familyboard.tv.data

import android.content.SharedPreferences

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

        fun fromPrefs(prefs: SharedPreferences): NotionDbIds = normalized(
            calendar = prefs.getString("db_calendar", null).orEmpty(),
            todos = prefs.getString("db_todos", null).orEmpty(),
            shopping = prefs.getString("db_shopping", null).orEmpty(),
            movies = prefs.getString("db_movies", null).orEmpty(),
            shows = prefs.getString("db_shows", null).orEmpty()
        )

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

data class NotionSettingsUi(
    val ids: NotionDbIds,
    val token: String
)