package edu.ap.savebite.ui.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import edu.ap.savebite.R
import edu.ap.savebite.data.model.AppLanguage
import edu.ap.savebite.data.model.ThemeMode
import edu.ap.savebite.ui.components.ChoiceChip
import edu.ap.savebite.ui.components.ErrorMessage
import edu.ap.savebite.ui.components.SaveBiteButton
import edu.ap.savebite.ui.components.StatusBadge
import edu.ap.savebite.ui.components.hardShadow
import edu.ap.savebite.ui.theme.Mustard

/** Profiel: who is logged in, the language and theme of the app, and logging out. */
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.refreshLanguage() }

    Column(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedIconButton(
                onClick = onBack,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.size(44.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            Text(stringResource(R.string.screen_profile), style = MaterialTheme.typography.headlineSmall)
        }

        UserCard(uiState)
        uiState.errorMessage?.let { ErrorMessage(stringResource(it)) }

        Setting(R.string.settings_language) {
            AppLanguage.entries.forEach { language ->
                ChoiceChip(
                    text = stringResource(language.label),
                    selected = language == uiState.language,
                    onClick = { viewModel.onLanguageChange(language) }
                )
            }
        }
        Setting(R.string.settings_theme) {
            ThemeMode.entries.forEach { mode ->
                ChoiceChip(
                    text = stringResource(mode.label),
                    selected = mode == uiState.themeMode,
                    onClick = { viewModel.onThemeChange(mode) }
                )
            }
        }

        SaveBiteButton(
            text = stringResource(R.string.logout),
            onClick = {
                viewModel.logout()
                onLoggedOut()
            },
            // Room for the hard shadow below the button
            modifier = Modifier.padding(top = 6.dp, bottom = 6.dp)
        )
    }
}

@Composable
private fun UserCard(uiState: ProfileUiState) {
    val shape = MaterialTheme.shapes.large
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .hardShadow(cornerRadius = 16.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest, shape)
            .border(2.dp, MaterialTheme.colorScheme.outline, shape)
            .padding(14.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (uiState.name.isNotBlank()) Text(uiState.name, style = MaterialTheme.typography.titleLarge)
            Text(
                uiState.email,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (uiState.isLoading) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2.dp,
                modifier = Modifier.size(22.dp)
            )
        }
        uiState.role?.let { StatusBadge(stringResource(it), background = Mustard) }
    }
}

/** A title with the options below it; they continue on the next line when they do not fit. */
@Composable
private fun Setting(@StringRes title: Int, options: @Composable () -> Unit) {
    Column {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { options() }
    }
}
