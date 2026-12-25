package com.familyboard.tv.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM TaskEntity WHERE deleted = 0 ORDER BY completed ASC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM TaskEntity")
    suspend fun all(): List<TaskEntity>

    @Query("SELECT * FROM TaskEntity WHERE id = :id")
    suspend fun byId(id: String): TaskEntity?

    @Query("SELECT * FROM TaskEntity WHERE dirty = 1")
    suspend fun dirty(): List<TaskEntity>

    @Upsert
    suspend fun upsert(entity: TaskEntity)

    @Upsert
    suspend fun upsertAll(entities: List<TaskEntity>)

    @Query("UPDATE TaskEntity SET id = :newId, dirty = 0 WHERE id = :oldId")
    suspend fun rename(oldId: String, newId: String)

    @Query("UPDATE TaskEntity SET dirty = 0 WHERE id = :id")
    suspend fun clearDirty(id: String)

    @Query("DELETE FROM TaskEntity WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM TaskEntity")
    suspend fun deleteAll()

    @Query("DELETE FROM TaskEntity WHERE id NOT IN (:ids)")
    suspend fun deleteAllExcept(ids: List<String>)
}

@Dao
interface GroceryDao {
    @Query("SELECT * FROM GroceryEntity WHERE deleted = 0 ORDER BY completed ASC")
    fun observeAll(): Flow<List<GroceryEntity>>

    @Query("SELECT * FROM GroceryEntity")
    suspend fun all(): List<GroceryEntity>

    @Query("SELECT * FROM GroceryEntity WHERE id = :id")
    suspend fun byId(id: String): GroceryEntity?

    @Query("SELECT * FROM GroceryEntity WHERE dirty = 1")
    suspend fun dirty(): List<GroceryEntity>

    @Upsert
    suspend fun upsert(entity: GroceryEntity)

    @Upsert
    suspend fun upsertAll(entities: List<GroceryEntity>)

    @Query("UPDATE GroceryEntity SET id = :newId, dirty = 0 WHERE id = :oldId")
    suspend fun rename(oldId: String, newId: String)

    @Query("UPDATE GroceryEntity SET dirty = 0 WHERE id = :id")
    suspend fun clearDirty(id: String)

    @Query("DELETE FROM GroceryEntity WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM GroceryEntity")
    suspend fun deleteAll()

    @Query("DELETE FROM GroceryEntity WHERE id NOT IN (:ids)")
    suspend fun deleteAllExcept(ids: List<String>)
}

@Dao
interface EventDao {
    @Query("SELECT * FROM EventEntity WHERE deleted = 0")
    fun observeAll(): Flow<List<EventEntity>>

    @Query("SELECT * FROM EventEntity")
    suspend fun all(): List<EventEntity>

    @Query("SELECT * FROM EventEntity WHERE id = :id")
    suspend fun byId(id: String): EventEntity?

    @Query("SELECT * FROM EventEntity WHERE dirty = 1")
    suspend fun dirty(): List<EventEntity>

    @Upsert
    suspend fun upsert(entity: EventEntity)

    @Upsert
    suspend fun upsertAll(entities: List<EventEntity>)

    @Query("UPDATE EventEntity SET id = :newId, dirty = 0 WHERE id = :oldId")
    suspend fun rename(oldId: String, newId: String)

    @Query("UPDATE EventEntity SET dirty = 0 WHERE id = :id")
    suspend fun clearDirty(id: String)

    @Query("DELETE FROM EventEntity WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM EventEntity")
    suspend fun deleteAll()

    @Query("DELETE FROM EventEntity WHERE id NOT IN (:ids)")
    suspend fun deleteAllExcept(ids: List<String>)
}

@Dao
interface WatchDao {
    @Query("SELECT * FROM WatchEntity WHERE deleted = 0 AND isShow = :isShow ORDER BY watched ASC, createdAt DESC")
    fun observeAll(isShow: Boolean): Flow<List<WatchEntity>>

    @Query("SELECT * FROM WatchEntity")
    suspend fun all(): List<WatchEntity>

    @Query("SELECT * FROM WatchEntity WHERE id = :id")
    suspend fun byId(id: String): WatchEntity?

    @Query("SELECT * FROM WatchEntity WHERE dirty = 1")
    suspend fun dirty(): List<WatchEntity>

    @Upsert
    suspend fun upsert(entity: WatchEntity)

    @Upsert
    suspend fun upsertAll(entities: List<WatchEntity>)

    @Query("UPDATE WatchEntity SET id = :newId, dirty = 0 WHERE id = :oldId")
    suspend fun rename(oldId: String, newId: String)

    @Query("UPDATE WatchEntity SET dirty = 0 WHERE id = :id")
    suspend fun clearDirty(id: String)

    @Query("DELETE FROM WatchEntity WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM WatchEntity")
    suspend fun deleteAll()

    @Query("DELETE FROM WatchEntity WHERE id NOT IN (:ids)")
    suspend fun deleteAllExcept(ids: List<String>)

    @Query("DELETE FROM WatchEntity WHERE isShow = :isShow")
    suspend fun deleteAllFor(isShow: Boolean)

    @Query("DELETE FROM WatchEntity WHERE isShow = :isShow AND id NOT IN (:ids)")
    suspend fun deleteAllExcept(isShow: Boolean, ids: List<String>)
}