package com.familyboard.phone

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import com.familyboard.phone.ui.theme.ThemeMode
import com.familyboard.tv.data.NotionApi
import com.familyboard.tv.data.NotionClient
import com.familyboard.tv.data.NotionDbIds
import com.familyboard.tv.data.local.FamilyDatabase
import com.familyboard.tv.data.local.FamilyRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

open class FamilyBoardApp : Application() {

    lateinit var prefs: SharedPreferences
        private set

    lateinit var notion: NotionApi
        private set

    lateinit var repository: FamilyRepository
        private set

    lateinit var sync: SyncController
        private set

    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode

    override fun onCreate() {
        super.onCreate()
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _themeMode.value = ThemeMode.fromStored(prefs.getString(KEY_THEME_MODE, null))
        val client = createNotion()
        notion = client
        if (client is NotionClient) client.dbIds = NotionDbIds.fromPrefs(prefs)
        repository = FamilyRepository(createDatabase(this), notion, ::notionToken)
        sync = SyncController(this, repository, ::notionToken, syncScope())
        sync.syncNow()
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    open fun createNotion(): NotionApi = NotionClient()

    open fun createDatabase(context: Context): FamilyDatabase = FamilyDatabase.instance(context)

    open fun syncScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    open fun notionToken(): String =
        prefs.getString(KEY_NOTION_TOKEN, null)?.trim()?.takeIf { it.isNotEmpty() }
            ?: BuildConfig.PERSONAL_NOTION_TOKEN

    companion object {
        const val PREFS_NAME = "family_board"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_NOTION_TOKEN = "notion_token"
    }
}