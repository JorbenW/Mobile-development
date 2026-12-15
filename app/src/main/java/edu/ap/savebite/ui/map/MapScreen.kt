package edu.ap.savebite.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import edu.ap.savebite.R
import edu.ap.savebite.ui.components.ErrorMessage
import edu.ap.savebite.ui.components.InfoMessage
import edu.ap.savebite.ui.components.SaveBiteSecondaryButton
import edu.ap.savebite.ui.components.StoresMap
import edu.ap.savebite.ui.components.hardShadow
import edu.ap.savebite.ui.location.LocationContent

/** Kaart (K4): the location screen first (K1), then the map with one marker per store. */
@Composable
fun MapScreen(
    onBagClick: (bagId: String) -> Unit,
    viewModel: MapViewModel = viewModel(factory = MapViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val location = uiState.location
    if (location == null) {
        LocationContent()
        return
    }
    // Only screen state, so it lives here
    var selectedStoreId by rememberSaveable { mutableStateOf<String?>(null) }

    Box(Modifier.fillMaxSize()) {
        StoresMap(
            myLocation = location,
            stores = uiState.stores,
            onStoreClick = { selectedStoreId = it },
            onMapClick = { selectedStoreId = null },
            modifier = Modifier.fillMaxSize()
        )

        val messageModifier = Modifier.align(Alignment.TopCenter).padding(12.dp)
        val error = uiState.errorMessage
        when {
            uiState.isLoading -> CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.Center))
            error != null -> ErrorMessage(stringResource(error), messageModifier)
            uiState.stores.isEmpty() -> InfoMessage(stringResource(R.string.map_no_bags), messageModifier)
        }

        // A store that sells out disappears from the list, so its card closes too (K5)
        uiState.stores.find { it.storeId == selectedStoreId }?.let { store ->
            StoreCard(store, onBagClick, Modifier.align(Alignment.BottomCenter).padding(12.dp))
        }
    }
}

/** The tapped store (K4). "Bekijk" opens its bag (K7), or first a choice when the store has more than one. */
@Composable
private fun StoreCard(store: StoreMarker, onBagClick: (bagId: String) -> Unit, modifier: Modifier = Modifier) {
    // Only screen state, so it lives here; another store starts closed again
    var showBags by rememberSaveable(store.storeId) { mutableStateOf(false) }
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .hardShadow()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest, MaterialTheme.shapes.medium)
            .border(2.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                store.storeName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            SaveBiteSecondaryButton(
                text = stringResource(R.string.map_view_store),
                onClick = { store.bags.singleOrNull()?.let { onBagClick(it.id) } ?: run { showBags = !showBags } },
                modifier = Modifier.width(110.dp)
            )
        }
        if (showBags) {
            // Scrolls, so a store with many bags does not cover the whole map
            Column(Modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState())) {
                store.bags.forEach { bag -> BagChoice(bag, onClick = { onBagClick(bag.id) }) }
            }
        }
    }
}

@Composable
private fun BagChoice(bag: StoreBag, onClick: () -> Unit) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 48.dp)
    ) {
        Text(
            bag.title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(bag.price, style = MaterialTheme.typography.titleMedium)
    }
}
