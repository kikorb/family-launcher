package com.familyboard.phone

import android.content.Context
import androidx.room.Room
import com.familyboard.tv.data.local.FamilyDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class TestFamilyBoardApp : FamilyBoardApp() {

    lateinit var fake: FakeNotionApi

    override fun createNotion(): FakeNotionApi {
        fake = FakeNotionApi()
        return fake
    }

    override fun createDatabase(context: Context): FamilyDatabase =
        Room.inMemoryDatabaseBuilder(context, FamilyDatabase::class.java)
            .allowMainThreadQueries()
            .build()

    override fun syncScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    override fun notionToken(): String =
        prefs.getString("notion_token", null)?.trim()?.takeIf { it.isNotEmpty() } ?: "tok"
}