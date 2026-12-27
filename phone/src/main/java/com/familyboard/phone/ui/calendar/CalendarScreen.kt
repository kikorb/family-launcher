package com.familyboard.phone.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.familyboard.phone.R
import com.familyboard.phone.SyncStatus
import com.familyboard.phone.SyncViewModel
import com.familyboard.phone.ui.common.EmptyState
import com.familyboard.phone.ui.common.FormSheet
import com.familyboard.phone.ui.common.OptionChips
import com.familyboard.phone.ui.common.SectionTopBar
import com.familyboard.tv.data.CalendarEvent
import com.familyboard.tv.data.FamilyTask
import com.familyboard.tv.data.dayHasAnything
import com.familyboard.tv.data.dueOn
import com.familyboard.tv.data.localizedDateFormat
import com.familyboard.tv.data.orderedForDay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(sync: SyncViewModel, onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel: CalendarViewModel = viewModel()
    val events by viewModel.events.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val month by viewModel.month.collectAsStateWithLifecycle()
    val selected by viewModel.selectedDate.collectAsStateWithLifecycle()
    val options by viewModel.options.collectAsStateWithLifecycle()
    val syncStatus by sync.status.collectAsStateWithLifecycle()

    var draft by remember { mutableStateOf<EventDraft?>(null) }
    val today = remember { LocalDate.now() }

    Scaffold(
        modifier = modifier,
        topBar = { SectionTopBar(stringResource(R.string.nav_calendar), sync, onOpenSettings) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { draft = EventDraft(null, selected, null, "", "", false) },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.action_add)) }
            )
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = syncStatus == SyncStatus.Syncing,
            onRefresh = sync::refresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            state = rememberPullToRefreshState()
        ) {
            val dayEvents = events.orderedForDay(selected.toString())
            val dayTasks = tasks.dueOn(selected.toString())
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 96.dp)
            ) {
                item(key = "month-grid") {
                    MonthSection(
                        month = month,
                        today = today,
                        selected = selected,
                        events = events,
                        tasks = tasks,
                        onSelectDay = viewModel::selectDay,
                        onPreviousMonth = viewModel::previousMonth,
                        onNextMonth = viewModel::nextMonth,
                        onToday = viewModel::goToday
                    )
                }
                item(key = "day-header") {
                    DayHeader(selected)
                }
                if (dayEvents.isEmpty() && dayTasks.isEmpty()) {
                    item(key = "empty") {
                        EmptyState(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 280.dp),
                            icon = Icons.Rounded.CalendarMonth,
                            title = stringResource(R.string.calendar_empty_title),
                            hint = stringResource(R.string.calendar_empty_hint)
                        ) {
                            Button(onClick = { draft = EventDraft(null, selected, null, "", "", false) }) {
                                Text(stringResource(R.string.action_add))
                            }
                        }
                    }
                } else {
                    items(dayEvents, key = { it.id }) { event ->
                        EventCard(
                            event = event,
                            onEdit = {
                                draft = EventDraft(
                                    id = event.id,
                                    date = runCatching { LocalDate.parse(event.date) }.getOrNull() ?: selected,
                                    time = event.time,
                                    title = event.title,
                                    type = event.type,
                                    repeatsYearly = event.repeatsYearly
                                )
                            },
                            onDelete = { viewModel.delete(event.id) }
                        )
                    }
                    items(dayTasks, key = { it.id }) { task ->
                        TaskDayCard(task)
                    }
                }
            }
        }
        draft?.let { current ->
            EventFormSheet(
                draft = current,
                eventTypes = options.eventTypes,
                onDismiss = { draft = null },
                onSave = { title, date, time, type, repeats ->
                    if (current.id == null) viewModel.add(title, date, time, type, repeats)
                    else viewModel.update(current.id, title, time, type, repeats)
                    draft = null
                }
            )
        }
    }
}

private data class EventDraft(
    val id: String?,
    val date: LocalDate,
    val time: String?,
    val title: String,
    val type: String,
    val repeatsYearly: Boolean
)

@Composable
private fun DayHeader(date: LocalDate) {
    val locale = Locale.getDefault()
    val text = remember(date, locale) {
        date.format(DateTimeFormatter.ofPattern(localizedDateFormat("EEEE d 'de' MMMM"), locale))
            .replaceFirstChar { it.uppercase(locale) }
    }
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun MonthSection(
    month: YearMonth,
    today: LocalDate,
    selected: LocalDate,
    events: List<CalendarEvent>,
    tasks: List<FamilyTask>,
    onSelectDay: (LocalDate) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToday: () -> Unit
) {
    val locale = Locale.getDefault()
    val monthTitle = remember(month, locale) {
        month.atDay(1)
            .format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
            .replaceFirstChar { it.uppercase(locale) }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onPreviousMonth) {
                Icon(Icons.Rounded.ChevronLeft, stringResource(R.string.cd_previous_month))
            }
            Text(
                text = monthTitle,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium
            )
            IconButton(onNextMonth) {
                Icon(Icons.Rounded.ChevronRight, stringResource(R.string.cd_next_month))
            }
            TextButton(onToday) {
                Text(stringResource(R.string.calendar_today))
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp)
        ) {
            DayOfWeek.values().forEach { dayOfWeek ->
                Text(
                    text = dayOfWeek.getDisplayName(TextStyle.SHORT, locale).uppercase(),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        monthCells(month).chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    DayCell(
                        modifier = Modifier.weight(1f),
                        date = date,
                        isToday = date == today,
                        isSelected = date == selected,
                        hasEvents = date != null && dayHasAnything(events, tasks, date.toString()),
                        onClick = { date?.let(onSelectDay) }
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

private fun monthCells(month: YearMonth): List<LocalDate?> {
    val leading = month.atDay(1).dayOfWeek.value - 1
    return List(leading) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
}

@Composable
private fun DayCell(
    modifier: Modifier = Modifier,
    date: LocalDate?,
    isToday: Boolean,
    isSelected: Boolean,
    hasEvents: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .clickable(enabled = date != null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (date == null) return@Box
        val scheme = MaterialTheme.colorScheme
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isToday -> scheme.primary
                            isSelected -> scheme.secondaryContainer
                            else -> Color.Transparent
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        isToday -> scheme.onPrimary
                        isSelected -> scheme.onSecondaryContainer
                        else -> scheme.onSurface
                    }
                )
            }
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(
                        if (hasEvents) {
                            if (isToday) scheme.onPrimary else scheme.primary
                        } else {
                            Color.Transparent
                        }
                    )
            )
        }
    }
}

@Composable
private fun EventCard(event: CalendarEvent, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onEdit),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = event.time ?: stringResource(R.string.event_all_day),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (event.type.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = event.type,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    if (event.repeatsYearly) {
                        Icon(
                            Icons.Rounded.EventRepeat,
                            contentDescription = stringResource(R.string.event_repeats_badge),
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            IconButton(onDelete) {
                Icon(Icons.Rounded.Delete, stringResource(R.string.cd_delete_event))
            }
        }
    }
}

@Composable
private fun TaskDayCard(task: FamilyTask) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = task.text,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (task.completed) FontWeight.Normal else FontWeight.Medium,
                    color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else null
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.task_kind_chip),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventFormSheet(
    draft: EventDraft,
    eventTypes: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, LocalDate, String?, String, Boolean) -> Unit
) {
    var title by remember(draft) { mutableStateOf(draft.title) }
    var date by remember(draft) { mutableStateOf(draft.date) }
    var time by remember(draft) { mutableStateOf(draft.time) }
    var type by remember(draft) { mutableStateOf(draft.type) }
    var repeats by remember(draft) { mutableStateOf(draft.repeatsYearly) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    FormSheet(
        title = stringResource(if (draft.id == null) R.string.event_new_title else R.string.event_edit_title),
        onDismiss = onDismiss,
        confirmEnabled = title.isNotBlank(),
        onConfirm = { onSave(title.trim(), date, time, type.trim(), repeats) }
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(R.string.event_field_title)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(date.toString(), maxLines = 1)
            }
            OutlinedButton(
                onClick = { showTimePicker = true },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(time ?: stringResource(R.string.event_time_none), maxLines = 1)
            }
        }
        if (time != null) {
            TextButton(onClick = { time = null }) {
                Text(stringResource(R.string.event_time_clear))
            }
        }
        Spacer(Modifier.height(12.dp))
        OptionChips(eventTypes, stringResource(R.string.event_field_type), type) { type = it }
        Spacer(Modifier.height(8.dp))
        SwitchRow(stringResource(R.string.event_repeat_yearly), repeats) { repeats = it }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.toEpochDay() * 86_400_000L
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { date = LocalDate.ofEpochDay(it / 86_400_000L) }
                    showDatePicker = false
                }) { Text(stringResource(R.string.common_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(datePickerState)
        }
    }

    if (showTimePicker) {
        TimePickerDialog(
            initialHour = time?.substringBefore(":")?.toIntOrNull() ?: 9,
            initialMinute = time?.substringAfter(":")?.toIntOrNull() ?: 0,
            onConfirm = { hour, minute ->
                time = "%02d:%02d".format(hour, minute)
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true
    )
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TimePicker(state)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    TextButton(onClick = { onConfirm(state.hour, state.minute) }) {
                        Text(stringResource(R.string.common_ok))
                    }
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}