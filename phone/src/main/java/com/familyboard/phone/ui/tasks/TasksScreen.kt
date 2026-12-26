package com.familyboard.phone.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.familyboard.phone.R
import com.familyboard.phone.SyncStatus
import com.familyboard.phone.SyncViewModel
import com.familyboard.phone.ui.common.EmptyState
import com.familyboard.phone.ui.common.FormSheet
import com.familyboard.phone.ui.common.LoadingState
import com.familyboard.phone.ui.common.OptionChips
import com.familyboard.phone.ui.common.SectionTopBar
import com.familyboard.tv.data.FamilyTask
import com.familyboard.tv.data.formatDueDate
import com.familyboard.tv.data.isOverdue
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(sync: SyncViewModel, onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel: TasksViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val options by viewModel.options.collectAsStateWithLifecycle()
    val syncStatus by sync.status.collectAsStateWithLifecycle()

    var draft by remember { mutableStateOf<TaskDraft?>(null) }
    val today = remember { LocalDate.now().toString() }

    Scaffold(
        modifier = modifier,
        topBar = { SectionTopBar(stringResource(R.string.nav_tasks), sync, onOpenSettings) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { draft = TaskDraft(null, "", "", null) },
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
            when {
                state.loading -> LoadingState()
                state.tasks.isEmpty() -> EmptyState(
                    modifier = Modifier.fillMaxSize(),
                    icon = Icons.Rounded.Checklist,
                    title = stringResource(R.string.tasks_empty_title),
                    hint = stringResource(R.string.tasks_empty_hint)
                ) {
                    Button(onClick = { draft = TaskDraft(null, "", "", null) }) {
                        Text(stringResource(R.string.action_add))
                    }
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.tasks, key = { it.id }) { task ->
                        TaskCard(
                            task = task,
                            today = today,
                            onToggle = { completed -> viewModel.setCompleted(task.id, completed) },
                            onClick = { draft = TaskDraft(task.id, task.text, task.assignee, task.dueDate) }
                        )
                    }
                }
            }
        }
        draft?.let { current ->
            TaskFormSheet(
                draft = current,
                whoOptions = options.who,
                onDismiss = { draft = null },
                onSave = { text, assignee, dueDate ->
                    if (current.id == null) viewModel.add(text, assignee, dueDate)
                    else viewModel.update(current.id, text, assignee, dueDate)
                    draft = null
                }
            )
        }
    }
}

private data class TaskDraft(val id: String?, val text: String, val assignee: String, val dueDate: String?)

@Composable
private fun TaskCard(task: FamilyTask, today: String, onToggle: (Boolean) -> Unit, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = task.completed, onCheckedChange = onToggle)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp, end = 8.dp)
            ) {
                Text(
                    text = task.text,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (task.completed) FontWeight.Normal else FontWeight.Medium,
                    color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (task.assignee.isNotBlank()) {
                    Text(
                        text = task.assignee,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                task.dueDate?.let { dueDate ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val color = if (task.isOverdue(today)) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Icon(
                            Icons.Rounded.Event,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = color
                        )
                        Text(
                            text = formatDueDate(dueDate),
                            style = MaterialTheme.typography.labelSmall,
                            color = color
                        )
                    }
                }
            }
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskFormSheet(
    draft: TaskDraft,
    whoOptions: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, String, String?) -> Unit
) {
    var text by remember(draft) { mutableStateOf(draft.text) }
    var assignee by remember(draft) { mutableStateOf(draft.assignee) }
    var dueDate by remember(draft) { mutableStateOf(draft.dueDate) }
    var showDatePicker by remember { mutableStateOf(false) }
    FormSheet(
        title = stringResource(if (draft.id == null) R.string.task_new_title else R.string.task_edit_title),
        onDismiss = onDismiss,
        confirmEnabled = text.isNotBlank(),
        onConfirm = { onSave(text.trim(), assignee.trim(), dueDate) }
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(stringResource(R.string.task_field_text)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.task_field_due),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(dueDate ?: stringResource(R.string.task_due_none), maxLines = 1)
            }
        }
        if (dueDate != null) {
            TextButton(onClick = { dueDate = null }) {
                Text(stringResource(R.string.task_due_clear))
            }
        }
        Spacer(Modifier.height(12.dp))
        OptionChips(whoOptions, stringResource(R.string.task_field_assignee), assignee) { assignee = it }
    }

    if (showDatePicker) {
        val initial = dueDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now()
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initial.toEpochDay() * 86_400_000L
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        dueDate = LocalDate.ofEpochDay(it / 86_400_000L).toString()
                    }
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
}