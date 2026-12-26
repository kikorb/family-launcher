package com.familyboard.phone.ui.watch

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.familyboard.phone.FamilyBoardApp
import com.familyboard.tv.data.NotionOptions
import com.familyboard.tv.data.TmdbResult
import com.familyboard.tv.data.WatchItem
import com.familyboard.tv.data.visibleWatch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope

data class WatchUiState(
    val loading: Boolean = true,
    val isShow: Boolean = false,
    val items: List<WatchItem> = emptyList()
)

class WatchViewModel @JvmOverloads constructor(
    application: Application,
    scope: CoroutineScope? = null
) : AndroidViewModel(application) {

    private val effectiveScope: CoroutineScope = scope ?: viewModelScope

    private val app = application as FamilyBoardApp

    val options: StateFlow<NotionOptions> = app.sync.options

    private val _isShow = MutableStateFlow(false)
    val isShow: StateFlow<Boolean> = _isShow.asStateFlow()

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

    fun add(title: String, year: Int?, who: String, show: Boolean) = mutate {
        app.repository.addWatch(manualResult(title, year, show), show, who.trim())
    }

    fun update(id: String, title: String, year: Int?, who: String, show: Boolean) = mutate {
        app.repository.updateWatch(id, manualResult(title, year, show), who.trim())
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
}