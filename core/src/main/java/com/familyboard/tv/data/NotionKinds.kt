package com.familyboard.tv.data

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