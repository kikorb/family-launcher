package com.familyboard.phone.ui.watch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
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
import com.familyboard.tv.data.WatchItem
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchScreen(sync: SyncViewModel, onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel: WatchViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val options by viewModel.options.collectAsStateWithLifecycle()
    val syncStatus by sync.status.collectAsStateWithLifecycle()

    var draft by remember { mutableStateOf<WatchDraft?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = { SectionTopBar(stringResource(R.string.nav_watch), sync, onOpenSettings) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { draft = WatchDraft(null, "", "", null) },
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
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    SingleChoiceSegmentedButtonRow {
                        SegmentedButton(
                            selected = !state.isShow,
                            onClick = { viewModel.setMode(false) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            label = { Text(stringResource(R.string.watch_movies)) }
                        )
                        SegmentedButton(
                            selected = state.isShow,
                            onClick = { viewModel.setMode(true) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            label = { Text(stringResource(R.string.watch_shows)) }
                        )
                    }
                }
                when {
                    state.loading -> LoadingState(Modifier.weight(1f))
                    state.items.isEmpty() -> EmptyState(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Movie,
                        title = stringResource(R.string.watch_empty_title),
                        hint = stringResource(R.string.watch_empty_hint)
                    ) {
                        Button(onClick = { draft = WatchDraft(null, "", "", null) }) {
                            Text(stringResource(R.string.action_add))
                        }
                    }
                    else -> LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.items, key = { it.id }) { item ->
                            WatchCard(
                                item = item,
                                onToggle = { watched -> viewModel.setWatched(item.id, watched) },
                                onClick = { draft = WatchDraft(item.id, item.title, item.who, item.year) }
                            )
                        }
                    }
                }
            }
        }
        draft?.let { current ->
            WatchFormSheet(
                draft = current,
                whoOptions = options.watchWho,
                onDismiss = { draft = null },
                onSave = { title, year, who ->
                    if (current.id == null) viewModel.add(title, year, who, state.isShow)
                    else viewModel.update(current.id, title, year, who, state.isShow)
                    draft = null
                }
            )
        }
    }
}

private data class WatchDraft(val id: String?, val title: String, val who: String, val year: Int?)

@Composable
private fun WatchCard(item: WatchItem, onToggle: (Boolean) -> Unit, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = item.watched, onCheckedChange = onToggle)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp, end = 8.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (item.watched) FontWeight.Normal else FontWeight.Medium,
                    color = if (item.watched) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (item.year != null) {
                        Text(
                            text = item.year.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (item.who.isNotBlank()) {
                        Text(
                            text = item.who,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (item.rating != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = String.format(Locale.getDefault(), "%.1f", item.rating),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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

@Composable
private fun WatchFormSheet(
    draft: WatchDraft,
    whoOptions: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, Int?, String) -> Unit
) {
    var title by remember(draft) { mutableStateOf(draft.title) }
    var who by remember(draft) { mutableStateOf(draft.who) }
    var yearText by remember(draft) { mutableStateOf(draft.year?.toString() ?: "") }
    FormSheet(
        title = stringResource(if (draft.id == null) R.string.watch_new_title else R.string.watch_edit_title),
        onDismiss = onDismiss,
        confirmEnabled = title.isNotBlank(),
        onConfirm = { onSave(title.trim(), yearText.toIntOrNull(), who.trim()) }
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(R.string.watch_field_title)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = yearText,
            onValueChange = { input -> yearText = input.filter { it.isDigit() }.take(4) },
            label = { Text(stringResource(R.string.watch_field_year)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OptionChips(whoOptions, stringResource(R.string.watch_field_who), who) { who = it }
    }
}