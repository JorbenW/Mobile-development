package edu.ap.savebite.ui.location

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import edu.ap.savebite.R
import edu.ap.savebite.ui.components.InfoMessage
import edu.ap.savebite.ui.components.OsmMap
import edu.ap.savebite.ui.components.SaveBiteButton
import edu.ap.savebite.ui.components.SaveBiteSecondaryButton
import edu.ap.savebite.ui.components.SaveBiteTextField
import edu.ap.savebite.ui.components.UseMyLocationButton

/** Change where the customer searches (K1), from Profiel: with a pin, the current location or an address. */
@Composable
fun SearchLocationScreen(
    onBack: () -> Unit,
    viewModel: SearchLocationViewModel = viewModel(factory = SearchLocationViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Hide the keyboard before searching, so the map with the pin is visible (lab OSM)
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(uiState.isChosen) {
        if (uiState.isChosen) onBack()
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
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
            Text(stringResource(R.string.screen_search_location), style = MaterialTheme.typography.headlineSmall)
        }

        OsmMap(
            pinLat = uiState.lat,
            pinLon = uiState.lon,
            onPinMoved = viewModel::onPinMoved,
            zoom = 13.0,
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .clip(MaterialTheme.shapes.medium)
                .border(2.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
        )
        UseMyLocationButton(onLocationAllowed = viewModel::onUseMyLocation, enabled = !uiState.isLoading)

        if (uiState.isLoading) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    stringResource(R.string.address_loading),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Text(
                stringResource(R.string.search_location_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        uiState.message?.let { InfoMessage(stringResource(it)) }

        SaveBiteTextField(
            label = stringResource(R.string.label_store_address),
            value = uiState.address,
            onValueChange = viewModel::onAddressChange,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            )
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SaveBiteTextField(
                label = stringResource(R.string.label_store_postal_code),
                value = uiState.postalCode,
                onValueChange = viewModel::onPostalCodeChange,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                modifier = Modifier.weight(1f)
            )
            SaveBiteTextField(
                label = stringResource(R.string.label_store_city),
                value = uiState.city,
                onValueChange = viewModel::onCityChange,
                errorMessage = uiState.cityError?.let { stringResource(it) },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier.weight(1f)
            )
        }
        SaveBiteSecondaryButton(
            text = stringResource(R.string.search_address_on_map),
            onClick = {
                keyboard?.hide()
                viewModel.onSearchAddress()
            },
            enabled = !uiState.isLoading
        )
        SaveBiteButton(
            text = stringResource(R.string.search_location_confirm),
            onClick = {
                keyboard?.hide()
                viewModel.onConfirm()
            },
            isLoading = uiState.isLoading,
            modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
        )
    }
}
