package com.familyboard.phone.ui.watch

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.familyboard.phone.R
import com.familyboard.phone.SyncStatus
import com.familyboard.phone.SyncViewModel
import com.familyboard.phone.ui.common.EmptyState
import com.familyboard.phone.ui.common.FormSheet
import com.familyboard.phone.ui.common.LoadingState
import com.familyboard.phone.ui.common.OptionChips
import com.familyboard.phone.ui.common.SectionTopBar
import com.familyboard.tv.data.TmdbResult
import com.familyboard.tv.data.WatchItem
import java.util.Locale

private const val MAX_SEARCH_RESULTS = 6

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchScreen(sync: SyncViewModel, onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel: WatchViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val options by viewModel.options.collectAsStateWithLifecycle()
    val syncStatus by sync.status.collectAsStateWithLifecycle()

    var draft by remember { mutableStateOf<WatchDraft?>(null) }
    var sheetNonce by remember { mutableStateOf(0) }
    fun openDraft(next: WatchDraft) {
        draft = next
        sheetNonce++
    }

    Scaffold(
        modifier = modifier,
        topBar = { SectionTopBar(stringResource(R.string.nav_watch), sync, onOpenSettings) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { openDraft(WatchDraft()) },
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
                        Button(onClick = { openDraft(WatchDraft()) }) {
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
                                onClick = {
                                    openDraft(
                                        WatchDraft(
                                            id = item.id,
                                            title = item.title,
                                            who = item.who,
                                            year = item.year,
                                            posterUrl = item.posterUrl,
                                            rating = item.rating,
                                            overview = item.overview,
                                            tmdbId = item.tmdbId
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
        draft?.let { current ->
            WatchFormSheet(
                viewModel = viewModel,
                draft = current,
                sheetNonce = sheetNonce,
                whoOptions = options.watchWho,
                onDismiss = { draft = null },
                onSave = { title, year, who, selected ->
                    if (current.id == null) viewModel.add(title, year, who, state.isShow, selected)
                    else viewModel.update(current.id, title, year, who, state.isShow, selected, current.toWatchItem())
                    draft = null
                }
            )
        }
    }
}

private data class WatchDraft(
    val id: String? = null,
    val title: String = "",
    val who: String = "",
    val year: Int? = null,
    val posterUrl: String = "",
    val rating: Double? = null,
    val overview: String = "",
    val tmdbId: Long? = null
)

private fun WatchDraft.toWatchItem(): WatchItem = WatchItem(
    id = id.orEmpty(),
    title = title,
    year = year,
    posterUrl = posterUrl,
    rating = rating,
    overview = overview,
    who = who,
    watched = false,
    tmdbId = tmdbId
)

@Composable
private fun WatchCard(item: WatchItem, onToggle: (Boolean) -> Unit, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = item.watched, onCheckedChange = onToggle)
            Spacer(Modifier.width(4.dp))
            WatchPoster(item)
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (item.watched) FontWeight.Normal else FontWeight.Medium,
                    color = if (item.watched) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = item.pg,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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

@Composable
private fun WatchPoster(item: WatchItem) {
    Box(
        modifier = Modifier
            .size(width = 54.dp, height = 81.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (item.posterUrl.isNotEmpty()) {
            AsyncImage(
                model = item.posterUrl,
                contentDescription = stringResource(R.string.watch_poster_cd, item.title),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                Icons.Rounded.Movie,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.outline
            )
        }
    }
}

@Composable
private fun WatchFormSheet(
    viewModel: WatchViewModel,
    draft: WatchDraft,
    sheetNonce: Int,
    whoOptions: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, Int?, String, TmdbResult?) -> Unit
) {
    var title by remember(draft) { mutableStateOf(draft.title) }
    var who by remember(draft) { mutableStateOf(draft.who) }
    var yearText by remember(draft) { mutableStateOf(draft.year?.toString() ?: "") }
    val searchUi by viewModel.searchUi.collectAsStateWithLifecycle()
    val selected by viewModel.selected.collectAsStateWithLifecycle()

    LaunchedEffect(draft, sheetNonce) { viewModel.search(draft.title) }

    FormSheet(
        title = stringResource(if (draft.id == null) R.string.watch_new_title else R.string.watch_edit_title),
        onDismiss = onDismiss,
        confirmEnabled = title.isNotBlank(),
        onConfirm = { onSave(title.trim(), yearText.toIntOrNull(), who.trim(), selected) }
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = {
                title = it
                viewModel.search(it)
            },
            label = { Text(stringResource(R.string.watch_field_title)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (title.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            TmdbResults(
                searchUi = searchUi,
                title = title,
                selectedId = selected?.id,
                selectedContentDescription = stringResource(R.string.watch_selected),
                onSelect = { result ->
                    title = result.title
                    yearText = result.year?.toString().orEmpty()
                    viewModel.search(result.title)
                    viewModel.select(result)
                }
            )
        }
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

@Composable
private fun TmdbResults(
    searchUi: TmdbSearchUi,
    title: String,
    selectedId: Long?,
    selectedContentDescription: String,
    onSelect: (TmdbResult) -> Unit
) {
    val pending = searchUi.loading || searchUi.query != title.trim()
    Column(Modifier.fillMaxWidth()) {
        when {
            pending -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Text(
                    text = stringResource(R.string.watch_search_loading),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            searchUi.failed -> Text(
                text = stringResource(R.string.watch_search_failed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            searchUi.results.isEmpty() -> Text(
                text = stringResource(R.string.watch_search_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            else -> searchUi.results.take(MAX_SEARCH_RESULTS).forEach { result ->
                Spacer(Modifier.height(4.dp))
                TmdbResultRow(
                    result = result,
                    selected = result.id == selectedId,
                    selectedContentDescription = selectedContentDescription,
                    onSelect = { onSelect(result) }
                )
            }
        }
    }
}

@Composable
private fun TmdbResultRow(
    result: TmdbResult,
    selected: Boolean,
    selectedContentDescription: String,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
            )
            .clickable(onClick = onSelect)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 32.dp, height = 48.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (result.posterUrl.isNotEmpty()) {
                AsyncImage(
                    model = result.posterUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    Icons.Rounded.Movie,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = result.title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (result.year != null) {
                Text(
                    text = result.year.toString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = selectedContentDescription,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}