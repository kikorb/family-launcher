package com.familyboard.phone

import android.content.Context
import com.familyboard.tv.data.FamilyData
import com.familyboard.tv.data.NotionOptions
import com.familyboard.tv.data.local.FamilyRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed class SyncStatus {
    data object Idle : SyncStatus()
    data object Syncing : SyncStatus()
    data object Synced : SyncStatus()
    data class Error(val message: String) : SyncStatus()
}

sealed interface SyncOutcome {
    data class Success(val data: FamilyData) : SyncOutcome
    data class Failure(val message: String) : SyncOutcome
}

class SyncController(
    private val context: Context,
    private val repository: FamilyRepository,
    private val tokenProvider: () -> String,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) {
    private val prefs = context.getSharedPreferences(FamilyBoardApp.PREFS_NAME, Context.MODE_PRIVATE)

    private val _status = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val status: StateFlow<SyncStatus> = _status

    private val _options = MutableStateFlow(loadOptions())
    val options: StateFlow<NotionOptions> = _options

    private var job: Job? = null

    fun syncNow() {
        if (tokenProvider().isBlank()) return
        if (job?.isActive == true) return
        _status.value = SyncStatus.Syncing
        job = scope.launch { trySync() }
    }

    suspend fun trySync(): SyncOutcome {
        if (tokenProvider().isBlank()) return failure()
        _status.value = SyncStatus.Syncing
        return runCatching { repository.sync() }
            .fold(
                onSuccess = { data ->
                    data.options?.let { options ->
                        saveOptions(options)
                        _options.value = options
                    }
                    val fetched = data.todos != null && data.groceries != null && data.events != null &&
                        data.options != null && data.movies != null && data.shows != null
                    if (fetched) {
                        _status.value = SyncStatus.Synced
                        SyncOutcome.Success(data)
                    } else {
                        failure()
                    }
                },
                onFailure = { failure() }
            )
    }

    private fun failure(): SyncOutcome.Failure {
        val message = context.getString(R.string.sync_error)
        _status.value = SyncStatus.Error(message)
        return SyncOutcome.Failure(message)
    }

    private fun loadOptions(): NotionOptions = NotionOptions(
        who = loadOptionList("opt_who"),
        groceryTypes = loadOptionList("opt_grocery_types"),
        eventTypes = loadOptionList("opt_event_types"),
        watchWho = loadOptionList("opt_watch_who")
    )

    private fun loadOptionList(key: String): List<String> =
        prefs.getString(key, "")?.split("\n")?.filter { it.isNotBlank() } ?: emptyList()

    private fun saveOptions(options: NotionOptions) {
        prefs.edit()
            .putString("opt_who", options.who.joinToString("\n"))
            .putString("opt_grocery_types", options.groceryTypes.joinToString("\n"))
            .putString("opt_event_types", options.eventTypes.joinToString("\n"))
            .putString("opt_watch_who", options.watchWho.joinToString("\n"))
            .apply()
    }
}