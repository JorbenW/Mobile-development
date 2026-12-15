package edu.ap.savebite.ui.location

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import edu.ap.savebite.R
import edu.ap.savebite.ui.components.ErrorMessage
import edu.ap.savebite.ui.components.OsmMap
import edu.ap.savebite.ui.components.SaveBiteButton
import edu.ap.savebite.ui.components.UseMyLocationButton

/** Change where the customer searches (K1), from Profiel: a pin on the map or the current location. */
@Composable
fun SearchLocationScreen(
    onBack: () -> Unit,
    viewModel: LocationViewModel = viewModel(factory = LocationViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Only screen state until the customer confirms, like the pin in LocationContent
    var pinLat by rememberSaveable { mutableStateOf(viewModel.currentLocation?.latitude) }
    var pinLon by rememberSaveable { mutableStateOf(viewModel.currentLocation?.longitude) }

    LaunchedEffect(uiState.isChosen) {
        if (uiState.isChosen) onBack()
    }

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
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.size(44.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            Text(stringResource(R.string.screen_search_location), style = MaterialTheme.typography.headlineSmall)
        }

        Text(stringResource(R.string.location_pin_hint), style = MaterialTheme.typography.bodyLarge)
        OsmMap(
            pinLat = pinLat,
            pinLon = pinLon,
            onPinMoved = { lat, lon -> pinLat = lat; pinLon = lon },
            zoom = 12.0,
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(MaterialTheme.shapes.medium)
                .border(2.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
        )
        val lat = pinLat
        val lon = pinLon
        if (lat != null && lon != null) {
            SaveBiteButton(text = stringResource(R.string.location_use_pin), onClick = { viewModel.usePin(lat, lon) })
        }
        UseMyLocationButton(onLocationAllowed = viewModel::useDeviceLocation, enabled = !uiState.isLoading)
        if (uiState.isLoading) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(22.dp)
                )
                Text(stringResource(R.string.location_loading), style = MaterialTheme.typography.bodyMedium)
            }
        }
        uiState.errorMessage?.let { ErrorMessage(stringResource(it)) }
    }
}
