package com.familyboard.tv.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class TaskEntity(
    @PrimaryKey val id: String,
    val text: String,
    val assignee: String?,
    val completed: Boolean,
    val completedAt: Long?,
    val dueDate: String?,
    val dirty: Boolean,
    val deleted: Boolean
)

@Entity
data class GroceryEntity(
    @PrimaryKey val id: String,
    val text: String,
    val category: String?,
    val completed: Boolean,
    val completedAt: Long?,
    val dirty: Boolean,
    val deleted: Boolean
)

@Entity
data class EventEntity(
    @PrimaryKey val id: String,
    val title: String,
    val date: String,
    val dayOfMonth: Int,
    val type: String,
    val repeatsYearly: Boolean,
    val time: String?,
    val dirty: Boolean,
    val deleted: Boolean
)

@Entity
data class WatchEntity(
    @PrimaryKey val id: String,
    val isShow: Boolean,
    val title: String,
    val year: Int?,
    val posterUrl: String,
    val rating: Double?,
    val overview: String,
    val who: String,
    val watched: Boolean,
    val watchedAt: Long?,
    val tmdbId: Long?,
    val createdAt: Long,
    val dirty: Boolean,
    val deleted: Boolean
)