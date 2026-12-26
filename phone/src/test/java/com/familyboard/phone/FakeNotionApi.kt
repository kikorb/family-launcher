package com.familyboard.phone

import com.familyboard.tv.data.CalendarEvent
import com.familyboard.tv.data.DatabaseKind
import com.familyboard.tv.data.FamilyData
import com.familyboard.tv.data.FamilyTask
import com.familyboard.tv.data.GroceryItem
import com.familyboard.tv.data.NotionApi
import com.familyboard.tv.data.NotionDatabase
import com.familyboard.tv.data.NotionOptions
import com.familyboard.tv.data.WatchItem
import com.familyboard.tv.data.getPgRating
import com.familyboard.tv.data.local.WatchEntity

class FakeNotionApi : NotionApi {
    var online = true
    var databases: List<NotionDatabase> = emptyList()
    var pages: List<NotionDatabase> = emptyList()
    val createdDatabases = mutableListOf<Triple<String, String, DatabaseKind?>>()
    var options = NotionOptions()
    val tasks = mutableMapOf<String, FamilyTask>()
    val groceries = mutableMapOf<String, GroceryItem>()
    val events = mutableMapOf<String, CalendarEvent>()
    val watches = mutableMapOf<String, WatchEntity>()
    private var counter = 0

    override fun watchDbId(isShow: Boolean): String = if (isShow) "db-shows" else "db-movies"

    override suspend fun searchDatabases(token: String): List<NotionDatabase> {
        if (!online) throw IllegalStateException("offline")
        return databases
    }

    override suspend fun searchPages(token: String): List<NotionDatabase> {
        if (!online) throw IllegalStateException("offline")
        return pages
    }

    override suspend fun createDatabase(parentPageId: String, name: String, kind: DatabaseKind?, token: String): String {
        if (!online) throw IllegalStateException("offline")
        val id = "new-db-${counter++}"
        createdDatabases.add(Triple(parentPageId, name, kind))
        return id
    }

    override suspend fun fetchAllFamilyData(token: String): FamilyData {
        if (!online) return FamilyData(null, null, null, null, null, null)
        return FamilyData(
            events = events.values.toList(),
            todos = tasks.values.toList(),
            groceries = groceries.values.toList(),
            options = options,
            movies = watches.values.filter { !it.isShow }.map { it.toModel() },
            shows = watches.values.filter { it.isShow }.map { it.toModel() }
        )
    }

    override suspend fun createTask(text: String, who: String?, dueDate: String?, token: String): String? {
        if (!online) return null
        val id = "n${counter++}"
        tasks[id] = FamilyTask(id, text, who.orEmpty(), completed = false, completedAt = null, dueDate = dueDate)
        return id
    }

    override suspend fun updateTask(pageId: String, text: String, who: String?, dueDate: String?, token: String): Boolean {
        if (!online) return false
        tasks[pageId]?.let { tasks[pageId] = it.copy(text = text, assignee = who.orEmpty(), dueDate = dueDate) }
        return online
    }

    override suspend fun updateTaskStatus(pageId: String, isDone: Boolean, token: String): Boolean {
        if (!online) return false
        tasks[pageId]?.let {
            tasks[pageId] = it.copy(
                completed = isDone,
                completedAt = if (isDone) System.currentTimeMillis() else null
            )
        }
        return online
    }

    override suspend fun createGrocery(text: String, type: String?, token: String): String? {
        if (!online) return null
        val id = "n${counter++}"
        groceries[id] = GroceryItem(id, text, type.orEmpty(), completed = false, completedAt = null)
        return id
    }

    override suspend fun updateGrocery(pageId: String, text: String, type: String?, token: String): Boolean {
        if (!online) return false
        groceries[pageId]?.let { groceries[pageId] = it.copy(text = text, category = type.orEmpty()) }
        return online
    }

    override suspend fun updateGroceryStatus(pageId: String, isPurchased: Boolean, token: String): Boolean {
        if (!online) return false
        groceries[pageId]?.let {
            groceries[pageId] = it.copy(
                completed = isPurchased,
                completedAt = if (isPurchased) System.currentTimeMillis() else null
            )
        }
        return online
    }

    override suspend fun createCalendarEvent(text: String, date: String, time: String?, type: String?, repeatsYearly: Boolean, token: String): String? {
        if (!online) return null
        val id = "n${counter++}"
        val day = date.split("-").getOrNull(2)?.toIntOrNull() ?: 1
        events[id] = CalendarEvent(id, text, date, day, type.orEmpty(), repeatsYearly, time)
        return id
    }

    override suspend fun updateCalendarEvent(pageId: String, text: String, time: String?, type: String?, repeatsYearly: Boolean, token: String): Boolean {
        if (!online) return false
        events[pageId]?.let { events[pageId] = it.copy(title = text, time = time, type = type.orEmpty(), repeatsYearly = repeatsYearly) }
        return online
    }

    override suspend fun createWatch(isShow: Boolean, row: WatchEntity, who: String?, token: String): String? {
        if (!online) return null
        val id = "n${counter++}"
        watches[id] = row.copy(id = id, isShow = isShow, who = who.orEmpty(), dirty = false)
        return id
    }

    override suspend fun updateWatch(pageId: String, row: WatchEntity, who: String?, token: String): Boolean {
        if (!online) return false
        watches[pageId]?.let { watches[pageId] = it.copy(title = row.title, who = who.orEmpty(), dirty = false) }
        return online
    }

    override suspend fun updateWatched(pageId: String, watched: Boolean, token: String): Boolean {
        if (!online) return false
        watches[pageId]?.let {
            watches[pageId] = it.copy(
                watched = watched,
                watchedAt = if (watched) System.currentTimeMillis() else null,
                dirty = false
            )
        }
        return online
    }

    override suspend fun archivePage(pageId: String, token: String): Boolean {
        if (!online) return false
        tasks.remove(pageId)
        groceries.remove(pageId)
        events.remove(pageId)
        watches.remove(pageId)
        return online
    }

    private fun WatchEntity.toModel(): WatchItem = WatchItem(
        id = id,
        title = title,
        year = year,
        posterUrl = posterUrl,
        rating = rating,
        overview = overview,
        who = who,
        watched = watched,
        watchedAt = watchedAt,
        tmdbId = tmdbId,
        createdAt = createdAt,
        pg = getPgRating(title, tmdbId, isShow)
    )
}