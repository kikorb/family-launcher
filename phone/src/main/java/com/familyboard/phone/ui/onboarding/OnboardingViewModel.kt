package com.familyboard.phone.ui.onboarding

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.familyboard.phone.FamilyBoardApp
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

enum class DatabaseKind { CALENDAR, TODOS, SHOPPING, MOVIES, SHOWS }

data class OnboardingUiState(
    val step: OnboardingStep,
    val token: String = "",
    val hasSavedToken: Boolean = false,
    val discovering: Boolean = false,
    val failed: Boolean = false,
    val databases: List<NotionDatabase> = emptyList(),
    val selections: NotionDbIds = NotionDbIds.EMPTY
)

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

    fun finish() {
        val state = _state.value
        app.prefs.edit()
            .putString(FamilyBoardApp.KEY_NOTION_TOKEN, state.token.trim())
            .apply()
        state.selections.saveTo(app.prefs)
        (app.notion as? NotionClient)?.dbIds = state.selections
        app.markOnboarded()
        app.sync.syncNow()
    }

    private fun discover(token: String) {
        effectiveScope.launch {
            _state.update { it.copy(discovering = true, failed = false) }
            runCatching { app.notion.searchDatabases(token) }
                .onSuccess { databases ->
                    _state.update {
                        it.copy(
                            discovering = false,
                            token = token,
                            databases = databases,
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