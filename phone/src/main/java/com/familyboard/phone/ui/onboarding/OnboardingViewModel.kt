package com.familyboard.phone.ui.onboarding

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.familyboard.phone.FamilyBoardApp
import com.familyboard.phone.ui.common.createDatabasesUnder
import com.familyboard.phone.ui.common.idIn
import com.familyboard.phone.ui.common.labelRes
import com.familyboard.phone.ui.common.withId
import com.familyboard.tv.data.DatabaseKind
import com.familyboard.tv.data.NotionClient
import com.familyboard.tv.data.NotionDatabase
import com.familyboard.tv.data.NotionDbIds
import com.familyboard.tv.data.defaultIdsFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OnboardingStep { TOKEN, MAPPING }

data class OnboardingUiState(
    val step: OnboardingStep,
    val token: String = "",
    val hasSavedToken: Boolean = false,
    val discovering: Boolean = false,
    val failed: Boolean = false,
    val databases: List<NotionDatabase> = emptyList(),
    val pages: List<NotionDatabase> = emptyList(),
    val pageId: String = "",
    val creating: Boolean = false,
    val createFailed: Boolean = false,
    val selections: NotionDbIds = NotionDbIds.EMPTY
) {
    val unmappedKinds: List<DatabaseKind>
        get() = DatabaseKind.entries.filter { it.idIn(selections).isBlank() }
}

class OnboardingViewModel @JvmOverloads constructor(
    application: Application,
    scope: CoroutineScope? = null
) : AndroidViewModel(application) {

    private val app = application as FamilyBoardApp
    private val effectiveScope: CoroutineScope = scope ?: viewModelScope

    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<OnboardingUiState> = _state

    init {
        val saved = _state.value
        if (saved.hasSavedToken) discover(saved.token)
    }

    fun setToken(token: String) = _state.update { it.copy(token = token, failed = false) }

    fun connect() {
        val token = _state.value.token.trim()
        if (token.isEmpty() || _state.value.discovering) return
        discover(token)
    }

    fun retry() {
        val token = _state.value.token.trim()
        if (token.isEmpty()) return
        discover(token)
    }

    fun select(kind: DatabaseKind, id: String) = _state.update { state ->
        val selections = when (kind) {
            DatabaseKind.CALENDAR -> state.selections.copy(calendar = id)
            DatabaseKind.TODOS -> state.selections.copy(todos = id)
            DatabaseKind.SHOPPING -> state.selections.copy(shopping = id)
            DatabaseKind.MOVIES -> state.selections.copy(movies = id)
            DatabaseKind.SHOWS -> state.selections.copy(shows = id)
        }
        state.copy(selections = selections)
    }

    fun selectPage(pageId: String) = _state.update { it.copy(pageId = pageId, createFailed = false) }

    fun finish() {
        val state = _state.value
        if (state.creating) return
        val token = state.token.trim()
        app.prefs.edit()
            .putString(FamilyBoardApp.KEY_NOTION_TOKEN, token)
            .apply()
        val unmapped = state.unmappedKinds
        val pageId = state.pageId
        if (unmapped.isEmpty() || pageId.isBlank()) {
            complete(state.selections)
            return
        }
        _state.update { it.copy(creating = true, createFailed = false) }
        effectiveScope.launch {
            runCatching {
                val names = unmapped.associateWith { app.getString(it.labelRes()) }
                val created = createDatabasesUnder(app.notion, pageId, names, token)
                val selections = created.entries.fold(state.selections) { acc, entry ->
                    entry.key.withId(acc, entry.value)
                }
                _state.update { current ->
                    current.copy(
                        creating = false,
                        selections = selections,
                        databases = current.databases + created.map { (kind, id) ->
                            NotionDatabase(id, names.getValue(kind))
                        }
                    )
                }
                complete(selections)
            }.onFailure {
                _state.update { it.copy(creating = false, createFailed = true) }
            }
        }
    }

    private fun complete(selections: NotionDbIds) {
        selections.saveTo(app.prefs)
        (app.notion as? NotionClient)?.dbIds = selections
        app.markOnboarded()
        app.sync.syncNow()
    }

    private fun discover(token: String) {
        effectiveScope.launch {
            _state.update { it.copy(discovering = true, failed = false) }
            runCatching {
                app.notion.searchDatabases(token) to app.notion.searchPages(token)
            }
                .onSuccess { (databases, pages) ->
                    _state.update {
                        it.copy(
                            discovering = false,
                            token = token,
                            databases = databases,
                            pages = pages,
                            selections = defaultIdsFor(databases),
                            step = OnboardingStep.MAPPING
                        )
                    }
                }
                .onFailure {
                    _state.update { it.copy(discovering = false, failed = true) }
                }
        }
    }

    private fun initialState(): OnboardingUiState {
        val saved = app.notionToken()
        return if (saved.isBlank()) {
            OnboardingUiState(step = OnboardingStep.TOKEN)
        } else {
            OnboardingUiState(
                step = OnboardingStep.MAPPING,
                token = saved,
                hasSavedToken = true
            )
        }
    }
}