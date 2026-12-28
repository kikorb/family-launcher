package com.familyboard.tv.ui.onboarding

import android.content.SharedPreferences
import com.familyboard.tv.data.DatabaseKind
import com.familyboard.tv.data.NotionApi
import com.familyboard.tv.data.NotionDatabase
import com.familyboard.tv.data.NotionDbIds
import com.familyboard.tv.data.createDatabasesUnder
import com.familyboard.tv.data.defaultIdsFor
import com.familyboard.tv.data.idIn
import com.familyboard.tv.data.withId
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

class NotionOnboardingController(
    private val api: NotionApi,
    private val prefs: SharedPreferences,
    private val scope: CoroutineScope,
    private val kindNames: Map<DatabaseKind, String>,
    private val onCompleted: (NotionDbIds) -> Unit
) {

    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<OnboardingUiState> = _state

    init {
        val saved = _state.value
        if (saved.hasSavedToken) discover(saved.token)
    }

    val isConfigured: Boolean
        get() {
            if (tokenFromPrefs().isEmpty()) return false
            if (prefs.getBoolean(KEY_ONBOARDED, false)) return true
            val ids = NotionDbIds.fromPrefs(prefs, fallback = null)
            return DatabaseKind.entries.any { it.idIn(ids).isNotBlank() }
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
        state.copy(selections = kind.withId(state.selections, id))
    }

    fun selectPage(pageId: String) = _state.update { it.copy(pageId = pageId, createFailed = false) }

    fun finish() {
        val state = _state.value
        if (state.creating) return
        val token = state.token.trim()
        prefs.edit().putString(KEY_TOKEN, token).apply()
        val unmapped = state.unmappedKinds
        val pageId = state.pageId
        if (unmapped.isEmpty() || pageId.isBlank()) {
            complete(state.selections)
            return
        }
        _state.update { it.copy(creating = true, createFailed = false) }
        scope.launch {
            runCatching {
                val names = unmapped.associateWith { kindNames.getValue(it) }
                val created = createDatabasesUnder(api, pageId, names, token)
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
        selections.saveTo(prefs)
        prefs.edit().putBoolean(KEY_ONBOARDED, true).apply()
        onCompleted(selections)
    }

    private fun discover(token: String) {
        scope.launch {
            _state.update { it.copy(discovering = true, failed = false) }
            runCatching {
                api.searchDatabases(token) to api.searchPages(token)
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

    private fun tokenFromPrefs(): String =
        prefs.getString(KEY_TOKEN, null)?.trim().orEmpty()

    private fun initialState(): OnboardingUiState {
        val saved = tokenFromPrefs()
        return if (saved.isEmpty()) {
            OnboardingUiState(step = OnboardingStep.TOKEN)
        } else {
            OnboardingUiState(step = OnboardingStep.MAPPING, token = saved, hasSavedToken = true)
        }
    }

    companion object {
        const val KEY_TOKEN = "notion_token"
        const val KEY_ONBOARDED = "notion_onboarded"
    }
}