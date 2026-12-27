package com.familyboard.phone.ui.tasks

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.familyboard.phone.FamilyBoardApp
import com.familyboard.tv.data.FamilyTask
import com.familyboard.tv.data.NotionOptions
import com.familyboard.tv.data.visibleTasks
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope

data class TasksUiState(
    val loading: Boolean = true,
    val tasks: List<FamilyTask> = emptyList()
)

class TasksViewModel @JvmOverloads constructor(
    application: Application,
    scope: CoroutineScope? = null
) : AndroidViewModel(application) {

    private val effectiveScope: CoroutineScope = scope ?: viewModelScope

    private val app = application as FamilyBoardApp

    val options: StateFlow<NotionOptions> = app.sync.options

    val state: StateFlow<TasksUiState> = app.repository.tasks()
        .map { rows -> TasksUiState(loading = false, tasks = rows.visibleTasks()) }
        .stateIn(effectiveScope, SharingStarted.WhileSubscribed(5_000), TasksUiState())

    fun add(text: String, assignee: String, dueDate: String? = null) = mutate {
        app.repository.addTask(text.trim(), assignee.trim(), dueDate?.trim()?.takeIf { it.isNotEmpty() })
    }

    fun update(id: String, text: String, assignee: String, dueDate: String? = null) = mutate {
        app.repository.updateTask(id, text.trim(), assignee.trim(), dueDate?.trim()?.takeIf { it.isNotEmpty() })
    }

    fun setCompleted(id: String, completed: Boolean) = mutate {
        app.repository.setTaskCompleted(id, completed)
    }

    fun delete(id: String) = mutate { app.repository.deleteTask(id) }

    private fun mutate(block: suspend () -> Unit) {
        effectiveScope.launch { runCatching { block() } }
    }
}