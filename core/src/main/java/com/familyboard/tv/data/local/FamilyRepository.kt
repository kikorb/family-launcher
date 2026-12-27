package com.familyboard.tv.data.local

import com.familyboard.tv.data.CalendarEvent
import com.familyboard.tv.data.FamilyData
import com.familyboard.tv.data.FamilyTask
import com.familyboard.tv.data.GroceryItem
import com.familyboard.tv.data.NotionApi
import com.familyboard.tv.data.TmdbResult
import com.familyboard.tv.data.WatchItem
import com.familyboard.tv.data.getPgRating
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class FamilyRepository(
    private val db: FamilyDatabase,
    private val notion: NotionApi,
    private val tokenProvider: () -> String
) {
    private val pushMutex = Mutex()

    fun tasks(): Flow<List<FamilyTask>> =
        db.taskDao().observeAll().map { rows ->
            rows.map { FamilyTask(it.id, it.text, it.assignee.orEmpty(), it.completed, it.completedAt, it.dueDate) }
        }

    fun groceries(): Flow<List<GroceryItem>> =
        db.groceryDao().observeAll().map { rows ->
            rows.map { GroceryItem(it.id, it.text, it.category.orEmpty(), it.completed, it.completedAt) }
        }

    fun events(): Flow<List<CalendarEvent>> =
        db.eventDao().observeAll().map { rows ->
            rows.map { CalendarEvent(it.id, it.title, it.date, it.dayOfMonth, it.type, it.repeatsYearly, it.time) }
        }

    fun watch(isShow: Boolean): Flow<List<WatchItem>> =
        db.watchDao().observeAll(isShow).map { rows -> rows.map { it.toModel() } }

    suspend fun addTask(text: String, assignee: String, dueDate: String? = null) = mutate {
        db.taskDao().upsert(
            TaskEntity(
                newLocalId(), text, assignee, completed = false, completedAt = null,
                dueDate = dueDate?.trim()?.takeIf { it.isNotEmpty() },
                dirty = true, deleted = false
            )
        )
    }

    suspend fun updateTask(id: String, text: String, assignee: String, dueDate: String? = null) = mutate {
        val row = db.taskDao().byId(id) ?: return@mutate
        db.taskDao().upsert(
            row.copy(
                text = text,
                assignee = assignee,
                dueDate = dueDate?.trim()?.takeIf { it.isNotEmpty() },
                dirty = true
            )
        )
    }

    suspend fun setTaskCompleted(id: String, completed: Boolean) = mutate {
        val row = db.taskDao().byId(id) ?: return@mutate
        db.taskDao().upsert(
            row.copy(
                completed = completed,
                completedAt = if (completed) System.currentTimeMillis() else null,
                dirty = true
            )
        )
    }

    suspend fun deleteTask(id: String) = mutate {
        val row = db.taskDao().byId(id) ?: return@mutate
        db.taskDao().upsert(row.copy(dirty = true, deleted = true))
    }

    suspend fun addGrocery(text: String, category: String) = mutate {
        db.groceryDao().upsert(
            GroceryEntity(newLocalId(), text, category, completed = false, completedAt = null, dirty = true, deleted = false)
        )
    }

    suspend fun updateGrocery(id: String, text: String, category: String) = mutate {
        val row = db.groceryDao().byId(id) ?: return@mutate
        db.groceryDao().upsert(row.copy(text = text, category = category, dirty = true))
    }

    suspend fun setGroceryCompleted(id: String, completed: Boolean) = mutate {
        val row = db.groceryDao().byId(id) ?: return@mutate
        db.groceryDao().upsert(
            row.copy(
                completed = completed,
                completedAt = if (completed) System.currentTimeMillis() else null,
                dirty = true
            )
        )
    }

    suspend fun deleteGrocery(id: String) = mutate {
        val row = db.groceryDao().byId(id) ?: return@mutate
        db.groceryDao().upsert(row.copy(dirty = true, deleted = true))
    }

    suspend fun addEvent(title: String, date: String, time: String?, type: String, repeatsYearly: Boolean) = mutate {
        val day = date.split("-").getOrNull(2)?.toIntOrNull() ?: 1
        db.eventDao().upsert(
            EventEntity(newLocalId(), title, date, day, type, repeatsYearly, time, dirty = true, deleted = false)
        )
    }

    suspend fun updateEvent(id: String, title: String, time: String?, type: String, repeatsYearly: Boolean) = mutate {
        val row = db.eventDao().byId(id) ?: return@mutate
        db.eventDao().upsert(row.copy(title = title, time = time, type = type, repeatsYearly = repeatsYearly, dirty = true))
    }

    suspend fun deleteEvent(id: String) = mutate {
        val row = db.eventDao().byId(id) ?: return@mutate
        db.eventDao().upsert(row.copy(dirty = true, deleted = true))
    }

    suspend fun addWatch(result: TmdbResult, isShow: Boolean, who: String) = mutate {
        db.watchDao().upsert(
            WatchEntity(
                id = newLocalId(),
                isShow = isShow,
                title = result.title,
                year = result.year,
                posterUrl = result.posterUrl,
                rating = result.rating,
                overview = result.overview,
                who = who,
                watched = false,
                watchedAt = null,
                tmdbId = result.id.takeIf { it != 0L },
                createdAt = System.currentTimeMillis(),
                dirty = true,
                deleted = false
            )
        )
    }

    suspend fun updateWatch(id: String, result: TmdbResult, who: String) = mutate {
        val row = db.watchDao().byId(id) ?: return@mutate
        db.watchDao().upsert(
            row.copy(
                title = result.title,
                year = result.year,
                posterUrl = result.posterUrl,
                rating = result.rating,
                overview = result.overview,
                who = who,
                tmdbId = result.id.takeIf { it != 0L },
                dirty = true
            )
        )
    }

    suspend fun updateWatchWho(id: String, who: String) = mutate {
        val row = db.watchDao().byId(id) ?: return@mutate
        db.watchDao().upsert(row.copy(who = who, dirty = true))
    }

    suspend fun setWatchWatched(id: String, watched: Boolean) = mutate {
        val row = db.watchDao().byId(id) ?: return@mutate
        db.watchDao().upsert(
            row.copy(
                watched = watched,
                watchedAt = if (watched) System.currentTimeMillis() else null,
                dirty = true
            )
        )
    }

    suspend fun deleteWatch(id: String) = mutate {
        val row = db.watchDao().byId(id) ?: return@mutate
        db.watchDao().upsert(row.copy(dirty = true, deleted = true))
    }

    suspend fun sync(): FamilyData = pushMutex.withLock {
        pushDirty()
        val token = tokenProvider()
        if (token.isBlank()) return@withLock FamilyData(null, null, null, null, null, null)
        val fetched = notion.fetchAllFamilyData(token)
        mergeAll(fetched)
        fetched
    }

    private suspend fun mutate(block: suspend () -> Unit) {
        pushMutex.withLock {
            block()
            pushDirty()
        }
    }

    private suspend fun mergeAll(data: FamilyData) {
        data.todos?.let { remote ->
            val remoteEntities = remote.map {
                TaskEntity(it.id, it.text, it.assignee, it.completed, it.completedAt, it.dueDate, dirty = false, deleted = false)
            }
            val result = SyncMerge.merge(remoteEntities, db.taskDao().all(), { it.id }) { it.dirty }
            val ids = result.rows.map { it.id }
            if (ids.isEmpty()) db.taskDao().deleteAll() else db.taskDao().deleteAllExcept(ids)
            db.taskDao().upsertAll(result.rows.map { it.copy(dirty = it.id in result.dirtyIds) })
        }
        data.groceries?.let { remote ->
            val remoteEntities = remote.map {
                GroceryEntity(it.id, it.text, it.category, it.completed, it.completedAt, dirty = false, deleted = false)
            }
            val result = SyncMerge.merge(remoteEntities, db.groceryDao().all(), { it.id }) { it.dirty }
            val ids = result.rows.map { it.id }
            if (ids.isEmpty()) db.groceryDao().deleteAll() else db.groceryDao().deleteAllExcept(ids)
            db.groceryDao().upsertAll(result.rows.map { it.copy(dirty = it.id in result.dirtyIds) })
        }
        data.events?.let { remote ->
            val remoteEntities = remote.map {
                EventEntity(it.id, it.title, it.date, it.dayOfMonth, it.type, it.repeatsYearly, it.time, dirty = false, deleted = false)
            }
            val result = SyncMerge.merge(remoteEntities, db.eventDao().all(), { it.id }) { it.dirty }
            val ids = result.rows.map { it.id }
            if (ids.isEmpty()) db.eventDao().deleteAll() else db.eventDao().deleteAllExcept(ids)
            db.eventDao().upsertAll(result.rows.map { it.copy(dirty = it.id in result.dirtyIds) })
        }
        data.movies?.let { remote ->
            val remoteEntities = remote.map { it.toEntity(isShow = false) }
            val result = SyncMerge.merge(remoteEntities, db.watchDao().all().filter { !it.isShow }, { it.id }) { it.dirty }
            mergeWatch(result, isShow = false)
        }
        data.shows?.let { remote ->
            val remoteEntities = remote.map { it.toEntity(isShow = true) }
            val result = SyncMerge.merge(remoteEntities, db.watchDao().all().filter { it.isShow }, { it.id }) { it.dirty }
            mergeWatch(result, isShow = true)
        }
    }

    private suspend fun mergeWatch(result: MergeResult<WatchEntity>, isShow: Boolean) {
        val ids = result.rows.map { it.id }
        if (ids.isEmpty()) db.watchDao().deleteAllFor(isShow) else db.watchDao().deleteAllExcept(isShow, ids)
        db.watchDao().upsertAll(result.rows.map { it.copy(dirty = it.id in result.dirtyIds) })
    }

    private suspend fun pushDirty() {
        val token = tokenProvider()
        if (token.isBlank()) return
        pushTasks(token)
        pushGroceries(token)
        pushEvents(token)
        pushWatch(token)
    }

    private suspend fun pushTasks(token: String) {
        for (row in db.taskDao().dirty()) {
            when {
                row.deleted && row.id.startsWith("local_") -> db.taskDao().delete(row.id)
                row.deleted -> if (notion.archivePage(row.id, token)) db.taskDao().delete(row.id)
                row.id.startsWith("local_") -> {
                    val newId = notion.createTask(row.text, row.assignee, row.dueDate, token)
                    if (newId != null) db.taskDao().rename(row.id, newId)
                }
                else -> {
                    val ok = notion.updateTask(row.id, row.text, row.assignee, row.dueDate, token) &&
                        notion.updateTaskStatus(row.id, row.completed, token)
                    if (ok) db.taskDao().clearDirty(row.id)
                }
            }
        }
    }

    private suspend fun pushGroceries(token: String) {
        for (row in db.groceryDao().dirty()) {
            when {
                row.deleted && row.id.startsWith("local_") -> db.groceryDao().delete(row.id)
                row.deleted -> if (notion.archivePage(row.id, token)) db.groceryDao().delete(row.id)
                row.id.startsWith("local_") -> {
                    val newId = notion.createGrocery(row.text, row.category, token)
                    if (newId != null) db.groceryDao().rename(row.id, newId)
                }
                else -> {
                    val ok = notion.updateGrocery(row.id, row.text, row.category, token) &&
                        notion.updateGroceryStatus(row.id, row.completed, token)
                    if (ok) db.groceryDao().clearDirty(row.id)
                }
            }
        }
    }

    private suspend fun pushEvents(token: String) {
        for (row in db.eventDao().dirty()) {
            when {
                row.deleted && row.id.startsWith("local_") -> db.eventDao().delete(row.id)
                row.deleted -> if (notion.archivePage(row.id, token)) db.eventDao().delete(row.id)
                row.id.startsWith("local_") -> {
                    val newId = notion.createCalendarEvent(row.title, row.date, row.time, row.type, row.repeatsYearly, token)
                    if (newId != null) db.eventDao().rename(row.id, newId)
                }
                else -> {
                    val ok = notion.updateCalendarEvent(row.id, row.title, row.time, row.type, row.repeatsYearly, token)
                    if (ok) db.eventDao().clearDirty(row.id)
                }
            }
        }
    }

    private suspend fun pushWatch(token: String) {
        for (row in db.watchDao().dirty()) {
            when {
                row.deleted && row.id.startsWith("local_") -> db.watchDao().delete(row.id)
                row.deleted -> if (notion.archivePage(row.id, token)) db.watchDao().delete(row.id)
                row.id.startsWith("local_") -> {
                    val newId = notion.createWatch(row.isShow, row, row.who, token)
                    if (newId != null) db.watchDao().rename(row.id, newId)
                }
                else -> {
                    val ok = notion.updateWatch(row.id, row, row.who, token) &&
                        notion.updateWatched(row.id, row.watched, token)
                    if (ok) db.watchDao().clearDirty(row.id)
                }
            }
        }
    }

    private fun newLocalId(): String = "local_${System.nanoTime()}"

    suspend fun hasData(): Boolean =
        db.taskDao().all().isNotEmpty() || db.groceryDao().all().isNotEmpty() ||
            db.eventDao().all().isNotEmpty() || db.watchDao().all().isNotEmpty()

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

    private fun WatchItem.toEntity(isShow: Boolean): WatchEntity = WatchEntity(
        id = id,
        isShow = isShow,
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
        dirty = false,
        deleted = false
    )
}