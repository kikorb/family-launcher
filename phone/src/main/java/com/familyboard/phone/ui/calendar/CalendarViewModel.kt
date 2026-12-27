package com.familyboard.phone.ui.calendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.familyboard.phone.FamilyBoardApp
import com.familyboard.tv.data.CalendarEvent
import com.familyboard.tv.data.FamilyTask
import com.familyboard.tv.data.NotionOptions
import com.familyboard.tv.data.normalizeEventTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import java.time.YearMonth

class CalendarViewModel @JvmOverloads constructor(
    application: Application,
    scope: CoroutineScope? = null
) : AndroidViewModel(application) {

    private val effectiveScope: CoroutineScope = scope ?: viewModelScope

    private val app = application as FamilyBoardApp

    val options: StateFlow<NotionOptions> = app.sync.options

    val events: StateFlow<List<CalendarEvent>> = app.repository.events()
        .stateIn(effectiveScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val tasks: StateFlow<List<FamilyTask>> = app.repository.tasks()
        .stateIn(effectiveScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _month = MutableStateFlow(YearMonth.now())
    val month: StateFlow<YearMonth> = _month.asStateFlow()

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    fun selectDay(date: LocalDate) {
        _selectedDate.value = date
    }

    fun previousMonth() {
        _month.value = _month.value.minusMonths(1)
    }

    fun nextMonth() {
        _month.value = _month.value.plusMonths(1)
    }

    fun goToday() {
        _month.value = YearMonth.now()
        _selectedDate.value = LocalDate.now()
    }

    fun add(title: String, date: LocalDate, time: String?, type: String, repeatsYearly: Boolean) = mutate {
        app.repository.addEvent(title.trim(), date.toString(), normalizeEventTime(time), type.trim(), repeatsYearly)
    }

    fun update(id: String, title: String, time: String?, type: String, repeatsYearly: Boolean) = mutate {
        app.repository.updateEvent(id, title.trim(), normalizeEventTime(time), type.trim(), repeatsYearly)
    }

    fun delete(id: String) = mutate { app.repository.deleteEvent(id) }

    private fun mutate(block: suspend () -> Unit) {
        effectiveScope.launch { runCatching { block() } }
    }
}