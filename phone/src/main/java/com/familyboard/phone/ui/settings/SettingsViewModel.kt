package com.familyboard.phone.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.familyboard.phone.FamilyBoardApp
import com.familyboard.phone.R
import com.familyboard.phone.SyncOutcome
import com.familyboard.phone.ui.theme.ThemeMode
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
    val discovering: Boolean = false,
    val discoverError: Boolean = false
)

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
            _state.update { it.copy(databases = emptyList(), discoverError = false) }
            return
        }
        effectiveScope.launch {
            _state.update { it.copy(discovering = true, discoverError = false) }
            runCatching { app.notion.searchDatabases(token) }
                .onSuccess { databases ->
                    _state.update { it.copy(discovering = false, databases = databases) }
                }
                .onFailure {
                    _state.update { it.copy(discovering = false, discoverError = true) }
                }
        }
    }

    fun saveToken() {
        app.prefs.edit()
            .putString(FamilyBoardApp.KEY_NOTION_TOKEN, _state.value.token.trim())
            .apply()
        app.refreshConfigured()
        app.sync.syncNow()
    }

    fun saveDbIds() {
        val dbIds = _state.value.dbIds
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