package edu.ap.savebite.ui.codecheck

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import edu.ap.savebite.R
import edu.ap.savebite.ui.components.ErrorMessage
import edu.ap.savebite.ui.components.InfoMessage
import edu.ap.savebite.ui.components.SaveBiteButton
import edu.ap.savebite.ui.components.SaveBiteSecondaryButton
import edu.ap.savebite.ui.components.SaveBiteTextField
import edu.ap.savebite.ui.components.hardShadow
import edu.ap.savebite.ui.theme.Ink

/** Code controleren (H6): type the pickup code, see the reservation, mark it as collected. */
@Composable
fun CodeCheckScreen(
    onBack: () -> Unit,
    viewModel: CodeCheckViewModel = viewModel(factory = CodeCheckViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedIconButton(
                onClick = onBack,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(2.dp, Ink),
                modifier = Modifier.size(44.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            Text(stringResource(R.string.screen_code_check), style = MaterialTheme.typography.headlineSmall)
        }

        SaveBiteTextField(
            label = stringResource(R.string.label_pickup_code),
            value = uiState.code,
            onValueChange = viewModel::onCodeChange,
            placeholder = stringResource(R.string.pickup_code_placeholder),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done
            )
        )
        SaveBiteSecondaryButton(
            text = stringResource(if (uiState.isSearching) R.string.code_searching else R.string.code_search),
            onClick = viewModel::search,
            enabled = !uiState.isSearching
        )

        uiState.errorMessage?.let { ErrorMessage(stringResource(it)) }
        uiState.successMessage?.let { InfoMessage(stringResource(it)) }

        uiState.found?.let { found ->
            val shape = MaterialTheme.shapes.large
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .hardShadow(cornerRadius = 16.dp)
                    .background(Color.White, shape)
                    .border(2.dp, Ink, shape)
                    .padding(12.dp)
            ) {
                Text(
                    stringResource(R.string.reserved_bags, found.quantity, found.bagTitle),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    stringResource(R.string.pickup_window, found.pickupWindow),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            SaveBiteButton(
                text = stringResource(R.string.code_mark_collected),
                onClick = viewModel::markCollected,
                isLoading = uiState.isCollecting,
                // Room for the hard shadow below the button
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
    }
}
