package edu.ap.savebite.ui.discover

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import edu.ap.savebite.data.model.StoreCategory
import edu.ap.savebite.ui.components.ErrorMessage
import edu.ap.savebite.ui.components.SaveBiteSecondaryButton
import edu.ap.savebite.ui.components.StatusBadge
import edu.ap.savebite.ui.components.hardShadow
import edu.ap.savebite.ui.theme.Ink
import edu.ap.savebite.ui.theme.Mustard
import edu.ap.savebite.ui.theme.PhotoPeach

/** Ontdekken (K2, K3, K6): available bags near the customer, nearest first, realtime, with filters. */
@Composable
fun DiscoverScreen(
    onBagClick: (bagId: String) -> Unit,
    viewModel: DiscoverViewModel = viewModel(factory = DiscoverViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Title and filters scroll along, otherwise they leave no room for the bags in landscape
    LazyColumn(
        contentPadding = PaddingValues(start = 18.dp, end = 22.dp, top = 4.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            // "Pakketten in de buurt van Antwerpen" (K2); without municipality just "in de buurt"
            Text(
                text = uiState.municipality?.let { stringResource(R.string.discover_nearby, it) }
                    ?: stringResource(R.string.discover_nearby_unknown),
                style = MaterialTheme.typography.titleLarge
            )
            Filters(
                filters = uiState.filters,
                onMaxDistanceChange = viewModel::onMaxDistanceChange,
                onCategoryChange = viewModel::onCategoryChange
            )
        }

        val error = uiState.errorMessage
        when {
            // G3: a loading indicator until the first list arrived
            uiState.isLoading -> item {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            // G1: no internet or loading failed
            error != null -> item { ErrorMessage(stringResource(error)) }
            // G1: an empty list is not an error, but it gets a message
            uiState.bags.isEmpty() -> item {
                EmptyMessage(noMatch = uiState.noMatch, onClearFilters = viewModel::clearFilters)
            }
            // key: the list changes realtime (K5), so Compose must know which card is which
            else -> items(uiState.bags, key = { it.id }) { bag ->
                DiscoverCard(bag, onClick = { onBagClick(bag.id) })
            }
        }
    }
}

/** Filter on distance and on category (K6). Each row scrolls sideways when it does not fit. */
@Composable
private fun Filters(
    filters: DiscoverFilters,
    onMaxDistanceChange: (Int?) -> Unit,
    onCategoryChange: (StoreCategory?) -> Unit
) {
    Column(Modifier.padding(top = 4.dp)) {
        FilterRow {
            Choice(
                text = stringResource(R.string.filter_any_distance),
                selected = filters.maxDistanceKm == null,
                onClick = { onMaxDistanceChange(null) }
            )
            DiscoverViewModel.DISTANCES_KM.forEach { km ->
                Choice(
                    text = stringResource(R.string.filter_distance, km),
                    selected = filters.maxDistanceKm == km,
                    onClick = { onMaxDistanceChange(km) }
                )
            }
        }
        FilterRow {
            Choice(
                text = stringResource(R.string.filter_all_categories),
                selected = filters.category == null,
                onClick = { onCategoryChange(null) }
            )
            StoreCategory.entries.forEach { category ->
                Choice(
                    text = stringResource(category.label),
                    selected = filters.category == category,
                    onClick = { onCategoryChange(category) }
                )
            }
        }
    }
}

@Composable
private fun FilterRow(content: @Composable RowScope.() -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        content = content
    )
}

@Composable
private fun Choice(text: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text) },
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = Mustard,
            selectedLabelColor = Ink
        ),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
    )
}

/** No bags at all, or none that match the filters; then the customer can clear them. */
@Composable
private fun EmptyMessage(noMatch: Boolean, onClearFilters: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(14.dp)) {
        Text(
            stringResource(if (noMatch) R.string.discover_no_match else R.string.discover_no_bags),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        if (noMatch) SaveBiteSecondaryButton(text = stringResource(R.string.filter_clear), onClick = onClearFilters)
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
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .clickable(onClick = onClick)
            .border(2.dp, MaterialTheme.colorScheme.outline, shape)
            .padding(10.dp)
    ) {
        BagPhoto(bag)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                Text(
                    bag.storeName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
    val modifier = Modifier.size(72.dp).clip(shape).border(2.dp, MaterialTheme.colorScheme.outline, shape)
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
