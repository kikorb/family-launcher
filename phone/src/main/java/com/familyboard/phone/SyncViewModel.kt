package com.familyboard.phone

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.familyboard.tv.data.NotionOptions
import kotlinx.coroutines.flow.StateFlow

class SyncViewModel(application: Application) : AndroidViewModel(application) {

    private val sync = (application as FamilyBoardApp).sync

    val status: StateFlow<SyncStatus> = sync.status
    val options: StateFlow<NotionOptions> = sync.options

    fun refresh() = sync.syncNow()
}