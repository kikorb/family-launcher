package com.familyboard.tv.data

import org.json.JSONObject

enum class DatabaseKind { CALENDAR, TODOS, SHOPPING, MOVIES, SHOWS }

fun databaseSchema(kind: DatabaseKind): JSONObject = when (kind) {
    DatabaseKind.CALENDAR -> JSONObject()
        .put("Name", titleSchema())
        .put("Date", JSONObject().put("date", JSONObject()))
        .put("Hora", JSONObject().put("rich_text", JSONObject()))
        .put("Repetir cada año", JSONObject().put("checkbox", JSONObject()))
        .put("Type", JSONObject().put("select", JSONObject()))
    DatabaseKind.TODOS -> JSONObject()
        .put("Qué", titleSchema())
        .put("Status", JSONObject().put("status", JSONObject()))
        .put("Quién", JSONObject().put("select", JSONObject()))
        .put("Fecha límite", JSONObject().put("date", JSONObject()))
    DatabaseKind.SHOPPING -> JSONObject()
        .put("Name", titleSchema())
        .put("Purchased", JSONObject().put("checkbox", JSONObject()))
        .put("Type", JSONObject().put("select", JSONObject()))
    DatabaseKind.MOVIES, DatabaseKind.SHOWS -> JSONObject()
        .put("Name", titleSchema())
        .put("Quién", JSONObject().put("select", JSONObject()))
        .put("TMDB ID", JSONObject().put("number", JSONObject()))
        .put("Año", JSONObject().put("number", JSONObject()))
        .put("Nota", JSONObject().put("number", JSONObject()))
        .put("Póster", JSONObject().put("url", JSONObject()))
        .put("Enlace", JSONObject().put("url", JSONObject()))
        .put("Sinopsis", JSONObject().put("rich_text", JSONObject()))
        .put("Visto", JSONObject().put("checkbox", JSONObject()))
}

private fun titleSchema(): JSONObject = JSONObject().put("title", JSONObject())

fun pageTitleFromProperties(properties: JSONObject?): String {
    if (properties == null) return ""
    for (key in properties.keys()) {
        val arr = properties.optJSONObject(key)?.optJSONArray("title") ?: continue
        val sb = StringBuilder()
        for (i in 0 until arr.length()) sb.append(arr.getJSONObject(i).optString("plain_text", ""))
        return sb.toString()
    }
    return ""
}