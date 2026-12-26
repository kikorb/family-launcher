package com.familyboard.phone.ui.common

import com.familyboard.phone.R
import com.familyboard.tv.data.DatabaseKind
import com.familyboard.tv.data.NotionApi
import com.familyboard.tv.data.NotionDbIds

fun DatabaseKind.labelRes(): Int = when (this) {
    DatabaseKind.CALENDAR -> R.string.settings_db_calendar
    DatabaseKind.TODOS -> R.string.settings_db_todos
    DatabaseKind.SHOPPING -> R.string.settings_db_shopping
    DatabaseKind.MOVIES -> R.string.settings_db_movies
    DatabaseKind.SHOWS -> R.string.settings_db_shows
}

fun DatabaseKind.idIn(ids: NotionDbIds): String = when (this) {
    DatabaseKind.CALENDAR -> ids.calendar
    DatabaseKind.TODOS -> ids.todos
    DatabaseKind.SHOPPING -> ids.shopping
    DatabaseKind.MOVIES -> ids.movies
    DatabaseKind.SHOWS -> ids.shows
}

fun DatabaseKind.withId(ids: NotionDbIds, newId: String): NotionDbIds = when (this) {
    DatabaseKind.CALENDAR -> ids.copy(calendar = newId)
    DatabaseKind.TODOS -> ids.copy(todos = newId)
    DatabaseKind.SHOPPING -> ids.copy(shopping = newId)
    DatabaseKind.MOVIES -> ids.copy(movies = newId)
    DatabaseKind.SHOWS -> ids.copy(shows = newId)
}

suspend fun createDatabasesUnder(
    api: NotionApi,
    pageId: String,
    names: Map<DatabaseKind, String>,
    token: String
): Map<DatabaseKind, String> {
    val created = LinkedHashMap<DatabaseKind, String>()
    for ((kind, name) in names) {
        created[kind] = api.createDatabase(pageId, name, kind, token)
    }
    return created
}