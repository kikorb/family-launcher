package com.familyboard.phone.ui.watch

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.familyboard.phone.FamilyBoardApp
import com.familyboard.tv.data.NotionOptions
import com.familyboard.tv.data.TmdbClient
import com.familyboard.tv.data.TmdbResult
import com.familyboard.tv.data.WatchItem
import com.familyboard.tv.data.visibleWatch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope

data class WatchUiState(
    val loading: Boolean = true,
    val isShow: Boolean = false,
    val items: List<WatchItem> = emptyList()
)

data class TmdbSearchUi(
    val query: String = "",
    val results: List<TmdbResult> = emptyList(),
    val loading: Boolean = false,
    val failed: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class WatchViewModel @JvmOverloads constructor(
    application: Application,
    scope: CoroutineScope? = null,
    private val searchFn: suspend (String, Boolean) -> List<TmdbResult>? = { query, isShow ->
        TmdbClient.search(query, isShow)
    }
) : AndroidViewModel(application) {

    private val effectiveScope: CoroutineScope = scope ?: viewModelScope

    private val app = application as FamilyBoardApp

    val options: StateFlow<NotionOptions> = app.sync.options

    private val _isShow = MutableStateFlow(false)
    val isShow: StateFlow<Boolean> = _isShow.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _selected = MutableStateFlow<TmdbResult?>(null)
    val selected: StateFlow<TmdbResult?> = _selected.asStateFlow()

    val searchUi: StateFlow<TmdbSearchUi> = combine(_query, _isShow) { q, show -> q.trim() to show }
        .flatMapLatest { (q, show) ->
            flow {
                if (q.isEmpty()) {
                    emit(TmdbSearchUi(query = q))
                } else {
                    emit(TmdbSearchUi(query = q, loading = true))
                    delay(SEARCH_DEBOUNCE_MS)
                    val results = searchFn(q, show)
                    emit(
                        if (results == null) TmdbSearchUi(query = q, failed = true)
                        else TmdbSearchUi(query = q, results = results)
                    )
                }
            }
        }
        .stateIn(effectiveScope, SharingStarted.WhileSubscribed(5_000), TmdbSearchUi())

    val state: StateFlow<WatchUiState> = _isShow
        .flatMapLatest { show ->
            app.repository.watch(show).map { rows ->
                WatchUiState(loading = false, isShow = show, items = rows.visibleWatch())
            }
        }
        .stateIn(effectiveScope, SharingStarted.WhileSubscribed(5_000), WatchUiState())

    fun setMode(show: Boolean) {
        _isShow.value = show
    }

    fun search(query: String) {
        _selected.value = null
        _query.value = query
    }

    fun select(result: TmdbResult?) {
        _selected.value = result
    }

    fun add(title: String, year: Int?, who: String, show: Boolean, selected: TmdbResult? = null) = mutate {
        val result = selected?.copy(title = title.trim(), year = year, isShow = show)
            ?: manualResult(title, year, show)
        app.repository.addWatch(result, show, who.trim())
    }

    fun update(
        id: String,
        title: String,
        year: Int?,
        who: String,
        show: Boolean,
        selected: TmdbResult? = null,
        existing: WatchItem? = null
    ) = mutate {
        val result = when {
            selected != null -> selected.copy(title = title.trim(), year = year, isShow = show)
            existing != null -> TmdbResult(
                id = existing.tmdbId ?: 0L,
                title = title.trim(),
                year = year,
                posterUrl = existing.posterUrl,
                rating = existing.rating,
                overview = existing.overview,
                isShow = show
            )
            else -> manualResult(title, year, show)
        }
        app.repository.updateWatch(id, result, who.trim())
    }

    fun setWatched(id: String, watched: Boolean) = mutate {
        app.repository.setWatchWatched(id, watched)
    }

    fun delete(id: String) = mutate { app.repository.deleteWatch(id) }

    private fun manualResult(title: String, year: Int?, show: Boolean) =
        TmdbResult(0L, title.trim(), year, "", null, "", show)

    private fun mutate(block: suspend () -> Unit) {
        effectiveScope.launch { runCatching { block() } }
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 450L
    }
}
