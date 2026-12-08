package edu.ap.savebite.ui.discover

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import edu.ap.savebite.R
import edu.ap.savebite.ui.components.ErrorMessage
import edu.ap.savebite.ui.components.StatusBadge
import edu.ap.savebite.ui.components.hardShadow
import edu.ap.savebite.ui.theme.Ink
import edu.ap.savebite.ui.theme.Mustard
import edu.ap.savebite.ui.theme.PhotoPeach
import edu.ap.savebite.ui.theme.Slate
import edu.ap.savebite.ui.theme.Tomato

/** Ontdekken (K2, K3): available bags near the customer, nearest first, realtime. */
@Composable
fun DiscoverScreen(
    onBagClick: (bagId: String) -> Unit,
    viewModel: DiscoverViewModel = viewModel(factory = DiscoverViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        // "Pakketten in de buurt van Antwerpen" (K2); without municipality just "in de buurt"
        Text(
            text = uiState.municipality?.let { stringResource(R.string.discover_nearby, it) }
                ?: stringResource(R.string.discover_nearby_unknown),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
        )

        val error = uiState.errorMessage
        when {
            // G3: a loading indicator until the first list arrived
            uiState.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Tomato)
            }
            // G1: no internet or loading failed
            error != null -> ErrorMessage(stringResource(error), Modifier.padding(18.dp))
            // G1: an empty list is not an error, but it gets a message
            uiState.bags.isEmpty() -> Text(
                stringResource(R.string.discover_no_bags),
                style = MaterialTheme.typography.bodyLarge,
                color = Slate,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(32.dp)
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 18.dp, end = 22.dp, top = 10.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // key: the list changes realtime (K5), so Compose must know which card is which
                items(uiState.bags, key = { it.id }) { bag -> DiscoverCard(bag, onClick = { onBagClick(bag.id) }) }
            }
        }
    }
}

/** One bag as a card (K3), in the style of BagRow in Mijn pakketten. */
@Composable
private fun DiscoverCard(bag: DiscoverItem, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.large
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .hardShadow(cornerRadius = 16.dp)
            .clip(shape)
            .background(Color.White)
            .clickable(onClick = onClick)
            .border(2.dp, Ink, shape)
            .padding(10.dp)
    ) {
        BagPhoto(bag)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                Text(
                    bag.storeName,
                    style = MaterialTheme.typography.labelMedium,
                    color = Slate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                StatusBadge(stringResource(R.string.discover_distance, bag.distance), background = Mustard)
            }
            Text(
                bag.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                Text(bag.price, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                // The original value, struck through
                Text(
                    bag.originalValue,
                    style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.LineThrough),
                    color = Slate
                )
            }
            Text(stringResource(R.string.pickup_window, bag.pickupWindow), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(R.string.discover_left, bag.quantityLeft),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun BagPhoto(bag: DiscoverItem) {
    val shape = MaterialTheme.shapes.small
    val modifier = Modifier.size(72.dp).clip(shape).border(2.dp, Ink, shape)
    if (bag.photo != null) {
        Image(
            bitmap = bag.photo.asImageBitmap(),
            contentDescription = stringResource(R.string.bag_photo),
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(modifier.background(PhotoPeach))
    }
}
