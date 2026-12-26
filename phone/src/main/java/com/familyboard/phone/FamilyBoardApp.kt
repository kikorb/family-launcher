package com.familyboard.phone

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import com.familyboard.tv.data.NotionApi
import com.familyboard.tv.data.NotionClient
import com.familyboard.tv.data.NotionDbIds
import com.familyboard.tv.data.local.FamilyDatabase
import com.familyboard.tv.data.local.FamilyRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

open class FamilyBoardApp : Application() {

    lateinit var prefs: SharedPreferences
        private set

    lateinit var repository: FamilyRepository
        private set

    lateinit var sync: SyncController
        private set

    override fun onCreate() {
        super.onCreate()
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val notion = createNotion()
        if (notion is NotionClient) notion.dbIds = NotionDbIds.fromPrefs(prefs)
        repository = FamilyRepository(createDatabase(this), notion, ::notionToken)
        sync = SyncController(this, repository, ::notionToken, syncScope())
        sync.syncNow()
    }

    open fun createNotion(): NotionApi = NotionClient()

    open fun createDatabase(context: Context): FamilyDatabase = FamilyDatabase.instance(context)

    open fun syncScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    open fun notionToken(): String =
        prefs.getString("notion_token", null)?.trim()?.takeIf { it.isNotEmpty() }
            ?: BuildConfig.PERSONAL_NOTION_TOKEN

    companion object {
        const val PREFS_NAME = "family_board"
    }
}