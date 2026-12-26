package com.familyboard.phone.ui.groceries

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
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
import com.familyboard.tv.data.GroceryItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroceriesScreen(sync: SyncViewModel, onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel: GroceriesViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val options by viewModel.options.collectAsStateWithLifecycle()
    val syncStatus by sync.status.collectAsStateWithLifecycle()

    var draft by remember { mutableStateOf<GroceryDraft?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = { SectionTopBar(stringResource(R.string.nav_groceries), sync, onOpenSettings) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { draft = GroceryDraft(null, "", "") },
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
                state.groceries.isEmpty() -> EmptyState(
                    modifier = Modifier.fillMaxSize(),
                    icon = Icons.Rounded.ShoppingCart,
                    title = stringResource(R.string.groceries_empty_title),
                    hint = stringResource(R.string.groceries_empty_hint)
                ) {
                    Button(onClick = { draft = GroceryDraft(null, "", "") }) {
                        Text(stringResource(R.string.action_add))
                    }
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.groceries, key = { it.id }) { grocery ->
                        GroceryCard(
                            grocery = grocery,
                            onToggle = { completed -> viewModel.setCompleted(grocery.id, completed) },
                            onClick = { draft = GroceryDraft(grocery.id, grocery.text, grocery.category) }
                        )
                    }
                }
            }
        }
        draft?.let { current ->
            GroceryFormSheet(
                draft = current,
                categoryOptions = options.groceryTypes,
                onDismiss = { draft = null },
                onSave = { text, category ->
                    if (current.id == null) viewModel.add(text, category)
                    else viewModel.update(current.id, text, category)
                    draft = null
                }
            )
        }
    }
}

private data class GroceryDraft(val id: String?, val text: String, val category: String)

@Composable
private fun GroceryCard(grocery: GroceryItem, onToggle: (Boolean) -> Unit, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = grocery.completed, onCheckedChange = onToggle)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp, end = 8.dp)
            ) {
                Text(
                    text = grocery.text,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (grocery.completed) FontWeight.Normal else FontWeight.Medium,
                    color = if (grocery.completed) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
                    textDecoration = if (grocery.completed) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (grocery.category.isNotBlank()) {
                    Text(
                        text = grocery.category,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
private fun GroceryFormSheet(
    draft: GroceryDraft,
    categoryOptions: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var text by remember(draft) { mutableStateOf(draft.text) }
    var category by remember(draft) { mutableStateOf(draft.category) }
    FormSheet(
        title = stringResource(if (draft.id == null) R.string.grocery_new_title else R.string.grocery_edit_title),
        onDismiss = onDismiss,
        confirmEnabled = text.isNotBlank(),
        onConfirm = { onSave(text.trim(), category.trim()) }
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(stringResource(R.string.grocery_field_text)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OptionChips(categoryOptions, stringResource(R.string.grocery_field_category), category) { category = it }
    }
}