package com.familyboard.phone.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.familyboard.phone.R
import com.familyboard.phone.ui.common.DatabaseDropdown
import com.familyboard.phone.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel: SettingsViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.settings_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            ThemeSection(themeMode, viewModel::setThemeMode)
            TokenSection(state, viewModel)
            DatabasesSection(state, viewModel)
            ConnectionSection(state, viewModel::testConnection)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ThemeSection(themeMode: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    SettingsCard(title = stringResource(R.string.settings_theme)) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ThemeMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = themeMode == mode,
                    onClick = { onSelect(mode) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = ThemeMode.entries.size
                    ),
                    label = { Text(stringResource(mode.labelRes())) }
                )
            }
        }
    }
}

@Composable
private fun TokenSection(state: SettingsUiState, viewModel: SettingsViewModel) {
    SettingsCard(title = stringResource(R.string.settings_token)) {
        var revealed by remember { mutableStateOf(false) }
        OutlinedTextField(
            value = state.token,
            onValueChange = viewModel::setToken,
            label = { Text(stringResource(R.string.settings_token_field)) },
            supportingText = { Text(stringResource(R.string.settings_token_help)) },
            singleLine = true,
            visualTransformation = if (revealed) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            trailingIcon = {
                IconButton(onClick = { revealed = !revealed }) {
                    Icon(
                        if (revealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = stringResource(
                            if (revealed) R.string.settings_token_hide else R.string.settings_token_reveal
                        )
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Button(onClick = viewModel::saveToken) {
                Text(stringResource(R.string.action_save))
            }
        }
    }
}

@Composable
private fun DatabasesSection(state: SettingsUiState, viewModel: SettingsViewModel) {
    SettingsCard(title = stringResource(R.string.settings_databases)) {
        Text(
            text = stringResource(R.string.settings_databases_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        when {
            state.discovering -> Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.settings_searching_databases))
            }
            state.discoverError -> Text(
                text = stringResource(R.string.settings_discover_error),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
            else -> {
                DatabaseDropdown(
                    label = stringResource(R.string.settings_db_calendar),
                    selectedId = state.dbIds.calendar,
                    databases = state.databases,
                    placeholder = stringResource(R.string.db_unassigned),
                    onSelect = { id -> viewModel.updateDbIds { it.copy(calendar = id) } },
                    modifier = Modifier.fillMaxWidth()
                )
                DatabaseDropdown(
                    label = stringResource(R.string.settings_db_todos),
                    selectedId = state.dbIds.todos,
                    databases = state.databases,
                    placeholder = stringResource(R.string.db_unassigned),
                    onSelect = { id -> viewModel.updateDbIds { it.copy(todos = id) } },
                    modifier = Modifier.fillMaxWidth()
                )
                DatabaseDropdown(
                    label = stringResource(R.string.settings_db_shopping),
                    selectedId = state.dbIds.shopping,
                    databases = state.databases,
                    placeholder = stringResource(R.string.db_unassigned),
                    onSelect = { id -> viewModel.updateDbIds { it.copy(shopping = id) } },
                    modifier = Modifier.fillMaxWidth()
                )
                DatabaseDropdown(
                    label = stringResource(R.string.settings_db_movies),
                    selectedId = state.dbIds.movies,
                    databases = state.databases,
                    placeholder = stringResource(R.string.db_unassigned),
                    onSelect = { id -> viewModel.updateDbIds { it.copy(movies = id) } },
                    modifier = Modifier.fillMaxWidth()
                )
                DatabaseDropdown(
                    label = stringResource(R.string.settings_db_shows),
                    selectedId = state.dbIds.shows,
                    databases = state.databases,
                    placeholder = stringResource(R.string.db_unassigned),
                    onSelect = { id -> viewModel.updateDbIds { it.copy(shows = id) } },
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.unmappedKinds.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.db_create_missing),
                        style = MaterialTheme.typography.labelLarge
                    )
                    DatabaseDropdown(
                        label = stringResource(R.string.db_create_page_label),
                        selectedId = state.pageId,
                        databases = state.pages,
                        placeholder = stringResource(R.string.db_no_create),
                        onSelect = viewModel::selectPage,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = stringResource(R.string.db_create_help),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (state.createFailed) {
                    Text(
                        text = stringResource(R.string.db_create_error),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = viewModel::refreshDatabases,
                enabled = !state.discovering
            ) {
                Text(stringResource(R.string.settings_rediscover))
            }
            Spacer(Modifier.weight(1f))
            Button(onClick = viewModel::saveDbIds, enabled = !state.creating) {
                Text(stringResource(R.string.action_save))
            }
        }
    }
}

@Composable
private fun ConnectionSection(state: SettingsUiState, onTest: () -> Unit) {
    SettingsCard(title = stringResource(R.string.settings_connection)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = onTest, enabled = !state.testing) {
                Text(stringResource(R.string.settings_test_connection))
            }
            if (state.testing) {
                Spacer(Modifier.width(12.dp))
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            }
        }
        val outcome = state.testOutcome
        if (outcome != null) {
            val success = outcome is TestOutcome.Success
            val tint = if (success) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.error
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (success) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = tint
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = outcome.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tint
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.DARK -> R.string.settings_theme_dark
}