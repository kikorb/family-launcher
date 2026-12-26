package com.familyboard.phone.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.familyboard.phone.FamilyBoardApp
import com.familyboard.phone.R
import com.familyboard.phone.SyncOutcome
import com.familyboard.phone.ui.common.createDatabasesUnder
import com.familyboard.phone.ui.common.idIn
import com.familyboard.phone.ui.common.labelRes
import com.familyboard.phone.ui.common.withId
import com.familyboard.phone.ui.theme.ThemeMode
import com.familyboard.tv.data.DatabaseKind
import com.familyboard.tv.data.NotionClient
import com.familyboard.tv.data.NotionDatabase
import com.familyboard.tv.data.NotionDbIds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface TestOutcome {
    val message: String

    data class Success(override val message: String) : TestOutcome
    data class Error(override val message: String) : TestOutcome
}

data class SettingsUiState(
    val token: String = "",
    val dbIds: NotionDbIds = NotionDbIds.EMPTY,
    val testing: Boolean = false,
    val testOutcome: TestOutcome? = null,
    val databases: List<NotionDatabase> = emptyList(),
    val pages: List<NotionDatabase> = emptyList(),
    val pageId: String = "",
    val discovering: Boolean = false,
    val discoverError: Boolean = false,
    val creating: Boolean = false,
    val createFailed: Boolean = false
) {
    val unmappedKinds: List<DatabaseKind>
        get() = DatabaseKind.entries.filter { it.idIn(dbIds).isBlank() }
}

class SettingsViewModel @JvmOverloads constructor(
    application: Application,
    scope: CoroutineScope? = null
) : AndroidViewModel(application) {

    private val app = application as FamilyBoardApp
    private val effectiveScope: CoroutineScope = scope ?: viewModelScope

    private val _state = MutableStateFlow(
        SettingsUiState(
            token = app.notionToken(),
            dbIds = NotionDbIds.fromPrefs(app.prefs, fallback = null)
        )
    )
    val state: StateFlow<SettingsUiState> = _state

    val themeMode: StateFlow<ThemeMode> = app.themeMode

    init {
        if (_state.value.token.isNotBlank()) refreshDatabases()
    }

    fun setThemeMode(mode: ThemeMode) = app.setThemeMode(mode)

    fun setToken(token: String) = _state.update { it.copy(token = token) }

    fun updateDbIds(update: (NotionDbIds) -> NotionDbIds) =
        _state.update { it.copy(dbIds = update(it.dbIds)) }

    fun refreshDatabases() {
        val token = _state.value.token.trim()
        if (token.isEmpty()) {
            _state.update { it.copy(databases = emptyList(), pages = emptyList(), discoverError = false) }
            return
        }
        effectiveScope.launch {
            _state.update { it.copy(discovering = true, discoverError = false) }
            runCatching {
                app.notion.searchDatabases(token) to app.notion.searchPages(token)
            }
                .onSuccess { (databases, pages) ->
                    _state.update { it.copy(discovering = false, databases = databases, pages = pages) }
                }
                .onFailure {
                    _state.update { it.copy(discovering = false, discoverError = true) }
                }
        }
    }

    fun selectPage(pageId: String) = _state.update { it.copy(pageId = pageId, createFailed = false) }

    fun saveToken() {
        app.prefs.edit()
            .putString(FamilyBoardApp.KEY_NOTION_TOKEN, _state.value.token.trim())
            .apply()
        app.refreshConfigured()
        app.sync.syncNow()
    }

    fun saveDbIds() {
        val state = _state.value
        val unmapped = state.unmappedKinds
        val pageId = state.pageId
        if (unmapped.isEmpty() || pageId.isBlank()) {
            saveDbIds(state.dbIds)
            return
        }
        _state.update { it.copy(creating = true, createFailed = false) }
        val token = state.token.trim()
        effectiveScope.launch {
            runCatching {
                val names = unmapped.associateWith { getApplication<FamilyBoardApp>().getString(it.labelRes()) }
                val created = createDatabasesUnder(app.notion, pageId, names, token)
                val dbIds = created.entries.fold(state.dbIds) { acc, entry ->
                    entry.key.withId(acc, entry.value)
                }
                _state.update { current ->
                    current.copy(
                        creating = false,
                        dbIds = dbIds,
                        databases = current.databases + created.map { (kind, id) ->
                            NotionDatabase(id, names.getValue(kind))
                        }
                    )
                }
                saveDbIds(dbIds)
            }.onFailure {
                _state.update { it.copy(creating = false, createFailed = true) }
            }
        }
    }

    private fun saveDbIds(dbIds: NotionDbIds) {
        dbIds.saveTo(app.prefs)
        (app.notion as? NotionClient)?.dbIds = dbIds
        app.refreshConfigured()
        app.sync.syncNow()
    }

    fun testConnection() {
        effectiveScope.launch {
            _state.update { it.copy(testing = true, testOutcome = null) }
            val outcome = app.sync.trySync()
            val result = when (outcome) {
                is SyncOutcome.Success -> {
                    val counts = outcome.data
                    TestOutcome.Success(
                        getApplication<FamilyBoardApp>().getString(
                            R.string.settings_connected_summary,
                            counts.todos?.size ?: 0,
                            counts.groceries?.size ?: 0,
                            counts.events?.size ?: 0,
                            counts.movies?.size ?: 0,
                            counts.shows?.size ?: 0
                        )
                    )
                }
                is SyncOutcome.Failure -> TestOutcome.Error(outcome.message)
            }
            _state.update { it.copy(testing = false, testOutcome = result) }
        }
    }
}