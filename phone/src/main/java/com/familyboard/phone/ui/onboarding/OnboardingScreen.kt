package com.familyboard.phone.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.familyboard.tv.data.DatabaseKind

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(modifier: Modifier = Modifier) {
    val viewModel: OnboardingViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = stringResource(R.string.onboarding_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            when (state.step) {
                OnboardingStep.TOKEN -> TokenStep(state, viewModel)
                OnboardingStep.MAPPING -> MappingStep(state, viewModel)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TokenStep(state: OnboardingUiState, viewModel: OnboardingViewModel) {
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
    if (state.failed) {
        Text(
            text = stringResource(R.string.onboarding_error),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error
        )
    }
    Button(
        onClick = viewModel::connect,
        enabled = !state.discovering && state.token.isNotBlank(),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (state.discovering) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            Text(stringResource(R.string.onboarding_connect))
        }
    }
}

@Composable
private fun MappingStep(state: OnboardingUiState, viewModel: OnboardingViewModel) {
    if (state.hasSavedToken) {
        Text(
            text = stringResource(R.string.onboarding_saved_token_note),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
    Text(
        text = stringResource(R.string.onboarding_mapping_help),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    when {
        state.discovering -> Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.settings_searching_databases))
        }
        state.failed -> Column {
            Text(
                text = stringResource(R.string.onboarding_error),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(4.dp))
            Button(onClick = viewModel::retry) {
                Text(stringResource(R.string.sync_retry))
            }
        }
        else -> {
            DatabaseDropdown(
                label = stringResource(R.string.settings_db_calendar),
                selectedId = state.selections.calendar,
                databases = state.databases,
                placeholder = stringResource(R.string.db_unassigned),
                onSelect = { viewModel.select(DatabaseKind.CALENDAR, it) },
                modifier = Modifier.fillMaxWidth()
            )
            DatabaseDropdown(
                label = stringResource(R.string.settings_db_todos),
                selectedId = state.selections.todos,
                databases = state.databases,
                placeholder = stringResource(R.string.db_unassigned),
                onSelect = { viewModel.select(DatabaseKind.TODOS, it) },
                modifier = Modifier.fillMaxWidth()
            )
            DatabaseDropdown(
                label = stringResource(R.string.settings_db_shopping),
                selectedId = state.selections.shopping,
                databases = state.databases,
                placeholder = stringResource(R.string.db_unassigned),
                onSelect = { viewModel.select(DatabaseKind.SHOPPING, it) },
                modifier = Modifier.fillMaxWidth()
            )
            DatabaseDropdown(
                label = stringResource(R.string.settings_db_movies),
                selectedId = state.selections.movies,
                databases = state.databases,
                placeholder = stringResource(R.string.db_unassigned),
                onSelect = { viewModel.select(DatabaseKind.MOVIES, it) },
                modifier = Modifier.fillMaxWidth()
            )
            DatabaseDropdown(
                label = stringResource(R.string.settings_db_shows),
                selectedId = state.selections.shows,
                databases = state.databases,
                placeholder = stringResource(R.string.db_unassigned),
                onSelect = { viewModel.select(DatabaseKind.SHOWS, it) },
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
            Button(
                onClick = viewModel::finish,
                enabled = !state.creating,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.creating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(stringResource(R.string.onboarding_continue))
                }
            }
        }
    }
}