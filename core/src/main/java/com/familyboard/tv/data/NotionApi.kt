package com.familyboard.tv.data

import com.familyboard.tv.data.local.WatchEntity

interface NotionApi {
    suspend fun searchDatabases(token: String): List<NotionDatabase>
    suspend fun searchPages(token: String): List<NotionDatabase>
    suspend fun createDatabase(parentPageId: String, name: String, kind: DatabaseKind?, token: String): String
    suspend fun fetchAllFamilyData(token: String): FamilyData
    suspend fun createTask(text: String, who: String?, dueDate: String?, token: String): String?
    suspend fun updateTask(pageId: String, text: String, who: String?, dueDate: String?, token: String): Boolean
    suspend fun updateTaskStatus(pageId: String, isDone: Boolean, token: String): Boolean
    suspend fun createGrocery(text: String, type: String?, token: String): String?
    suspend fun updateGrocery(pageId: String, text: String, type: String?, token: String): Boolean
    suspend fun updateGroceryStatus(pageId: String, isPurchased: Boolean, token: String): Boolean
    suspend fun createCalendarEvent(text: String, date: String, time: String?, type: String?, repeatsYearly: Boolean, token: String): String?
    suspend fun updateCalendarEvent(pageId: String, text: String, time: String?, type: String?, repeatsYearly: Boolean, token: String): Boolean
    suspend fun createWatch(isShow: Boolean, row: WatchEntity, who: String?, token: String): String?
    suspend fun updateWatch(pageId: String, row: WatchEntity, who: String?, token: String): Boolean
    suspend fun updateWatched(pageId: String, watched: Boolean, token: String): Boolean
    suspend fun archivePage(pageId: String, token: String): Boolean
    fun watchDbId(isShow: Boolean): String
}