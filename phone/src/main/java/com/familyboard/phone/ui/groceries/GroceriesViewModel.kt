package com.familyboard.phone.ui.groceries

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.familyboard.phone.FamilyBoardApp
import com.familyboard.tv.data.GroceryItem
import com.familyboard.tv.data.NotionOptions
import com.familyboard.tv.data.visibleGroceries
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope

data class GroceriesUiState(
    val loading: Boolean = true,
    val groceries: List<GroceryItem> = emptyList()
)

class GroceriesViewModel @JvmOverloads constructor(
    application: Application,
    scope: CoroutineScope? = null
) : AndroidViewModel(application) {

    private val effectiveScope: CoroutineScope = scope ?: viewModelScope

    private val app = application as FamilyBoardApp

    val options: StateFlow<NotionOptions> = app.sync.options

    val state: StateFlow<GroceriesUiState> = app.repository.groceries()
        .map { rows -> GroceriesUiState(loading = false, groceries = rows.visibleGroceries()) }
        .stateIn(effectiveScope, SharingStarted.WhileSubscribed(5_000), GroceriesUiState())

    fun add(text: String, category: String) = mutate {
        app.repository.addGrocery(text.trim(), category.trim())
    }

    fun update(id: String, text: String, category: String) = mutate {
        app.repository.updateGrocery(id, text.trim(), category.trim())
    }

    fun setCompleted(id: String, completed: Boolean) = mutate {
        app.repository.setGroceryCompleted(id, completed)
    }

    fun delete(id: String) = mutate { app.repository.deleteGrocery(id) }

    private fun mutate(block: suspend () -> Unit) {
        effectiveScope.launch { runCatching { block() } }
    }
}