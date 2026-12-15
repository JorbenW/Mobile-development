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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import edu.ap.savebite.R
import edu.ap.savebite.data.Role
import edu.ap.savebite.data.model.AppLanguage
import edu.ap.savebite.data.model.ThemeMode
import edu.ap.savebite.ui.components.ChoiceChip
import edu.ap.savebite.ui.components.ErrorMessage
import edu.ap.savebite.ui.components.InfoMessage
import edu.ap.savebite.ui.components.SaveBiteButton
import edu.ap.savebite.ui.components.SaveBiteSecondaryButton
import edu.ap.savebite.ui.components.SaveBiteTextField
import edu.ap.savebite.ui.components.StatusBadge
import edu.ap.savebite.ui.components.hardShadow
import edu.ap.savebite.ui.theme.Ink
import edu.ap.savebite.ui.theme.Mustard

/** Profiel: who is logged in, what they saved, the settings of the app, and logging out. */
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onLoggedOut: () -> Unit,
    onChangeLocation: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.refreshLanguage() }

    uiState.editedName?.let { name ->
        EditNameDialog(
            name = name,
            errorMessage = uiState.editedNameError?.let { stringResource(it) },
            isSaving = uiState.isSavingName,
            onNameChange = viewModel::onEditedNameChange,
            onSave = viewModel::saveName,
            onDismiss = viewModel::onEditNameDismiss
        )
    }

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

        UserCard(uiState, onEditName = viewModel::onEditName)
        uiState.nameMessage?.let { InfoMessage(stringResource(it)) }
        uiState.errorMessage?.let { ErrorMessage(stringResource(it)) }
        uiState.collectedBags?.let { ImpactCard(it, isCustomer = uiState.role == Role.CUSTOMER) }

        if (uiState.role == Role.CUSTOMER) {
            SearchLocation(uiState.hasSearchLocation, uiState.municipality, onChange = onChangeLocation)
        }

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
private fun UserCard(uiState: ProfileUiState, onEditName: () -> Unit) {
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
        uiState.role?.let { role ->
            StatusBadge(
                stringResource(if (role == Role.CUSTOMER) R.string.role_customer else R.string.role_merchant),
                background = Mustard
            )
            IconButton(onClick = onEditName, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.profile_edit_name))
            }
        }
    }
}

@Composable
private fun EditNameDialog(
    name: String,
    errorMessage: String?,
    isSaving: Boolean,
    onNameChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_edit_name)) },
        text = {
            SaveBiteTextField(
                label = stringResource(R.string.label_name),
                value = name,
                onValueChange = onNameChange,
                errorMessage = errorMessage,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                )
            )
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = !isSaving) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(stringResource(R.string.profile_save), color = MaterialTheme.colorScheme.onSurface)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurface)
            }
        }
    )
}

/** Jouw impact: how many bags did not go to waste thanks to this customer or store. */
@Composable
private fun ImpactCard(bags: Int, isCustomer: Boolean) {
    val shape = MaterialTheme.shapes.large
    // Mustard in both themes, so the text is always dark
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .hardShadow(cornerRadius = 16.dp)
            .background(Mustard, shape)
            .border(2.dp, MaterialTheme.colorScheme.outline, shape)
            .padding(14.dp)
    ) {
        Text(stringResource(R.string.impact_title), style = MaterialTheme.typography.titleMedium, color = Ink)
        if (bags > 0) {
            Text(
                bags.toString(),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Ink
            )
        }
        Text(
            when {
                bags == 0 -> stringResource(
                    if (isCustomer) R.string.impact_customer_none else R.string.impact_merchant_none
                )
                isCustomer -> pluralStringResource(R.plurals.impact_customer, bags)
                else -> pluralStringResource(R.plurals.impact_merchant, bags)
            },
            style = MaterialTheme.typography.bodyLarge,
            color = Ink
        )
    }
}

@Composable
private fun SearchLocation(isChosen: Boolean, municipality: String?, onChange: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.screen_search_location), style = MaterialTheme.typography.titleMedium)
        Text(
            when {
                !isChosen -> stringResource(R.string.search_location_default)
                municipality != null -> municipality
                else -> stringResource(R.string.search_location_chosen)
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SaveBiteSecondaryButton(text = stringResource(R.string.search_location_change), onClick = onChange)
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
