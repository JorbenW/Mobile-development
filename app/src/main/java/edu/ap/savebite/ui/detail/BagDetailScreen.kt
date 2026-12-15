package edu.ap.savebite.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import edu.ap.savebite.R
import edu.ap.savebite.ui.components.ErrorMessage
import edu.ap.savebite.ui.components.FavoriteButton
import edu.ap.savebite.ui.components.InfoMessage
import edu.ap.savebite.ui.components.OsmMap
import edu.ap.savebite.ui.components.SaveBiteButton
import edu.ap.savebite.ui.components.StatusBadge
import edu.ap.savebite.ui.theme.Mustard
import edu.ap.savebite.ui.theme.PhotoPeach

/**
 * Pakketdetail (K7): photo, store, address, description, price, pickup window, number left and a small map.
 * Below it the customer reserves (K8); after that the screen shows the pickup code (K9).
 */
@Composable
fun BagDetailScreen(
    onBack: () -> Unit,
    onOrders: () -> Unit,
    viewModel: BagDetailViewModel = viewModel(factory = BagDetailViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    uiState.confirmation?.let { confirmation ->
        ReservationConfirmation(confirmation, address = uiState.address, onDone = onBack, onOrders = onOrders)
        return
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
            Text(stringResource(R.string.screen_bag_detail), style = MaterialTheme.typography.headlineSmall)
        }

        if (uiState.isLoading) {
            Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        uiState.errorMessage?.let { ErrorMessage(stringResource(it)) }
        uiState.bag?.let { bag ->
            // The bag can sell out or go offline while the customer is looking (K5). Not while reserving:
            // taking the last bag yourself must not show "uitverkocht" just before the pickup code
            val unavailable = uiState.unavailableMessage.takeUnless { uiState.isReserving }
            unavailable?.let { InfoMessage(stringResource(it)) }
            BagInfo(bag)
            StoreInfo(
                bag,
                address = uiState.address,
                addressFailed = uiState.addressFailed,
                isFavorite = uiState.isFavorite,
                onFavoriteClick = viewModel::toggleFavorite
            )
            // Above the button, so it does not fall below the edge of the screen
            uiState.reserveError?.let { ErrorMessage(stringResource(it)) }
            if (unavailable == null) {
                ReserveSection(
                    quantity = uiState.quantity,
                    quantityLeft = bag.quantityLeft,
                    totalPrice = uiState.totalPrice,
                    isReserving = uiState.isReserving,
                    onQuantityChange = viewModel::onQuantityChange,
                    onReserve = viewModel::reserve
                )
            }
        }
    }
}

@Composable
private fun BagInfo(bag: BagDetail) {
    BagPhoto(bag)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(bag.title, style = MaterialTheme.typography.headlineSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(bag.price, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
            // The original value, struck through
            Text(
                bag.originalValue,
                style = MaterialTheme.typography.bodyLarge.copy(textDecoration = TextDecoration.LineThrough),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            StatusBadge(stringResource(R.string.discover_left, bag.quantityLeft), background = Mustard)
        }
        Text(stringResource(R.string.pickup_window, bag.pickupWindow), style = MaterialTheme.typography.bodyLarge)
    }
    // The merchant may leave the description empty
    if (bag.description.isNotBlank()) Text(bag.description, style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun StoreInfo(
    bag: BagDetail,
    address: String?,
    addressFailed: Boolean,
    isFavorite: Boolean,
    onFavoriteClick: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(bag.storeName, style = MaterialTheme.typography.titleMedium)
            Text(
                address ?: stringResource(
                    if (addressFailed) R.string.detail_address_failed else R.string.detail_address_loading
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        // Wait for the address, because it is saved with the favorite
        FavoriteButton(isFavorite, onClick = onFavoriteClick, enabled = address != null || addressFailed)
    }
    if (bag.storeLat != null && bag.storeLon != null) {
        val shape = MaterialTheme.shapes.medium
        OsmMap(
            pinLat = bag.storeLat,
            pinLon = bag.storeLon,
            onPinMoved = null,
            zoom = 16.0,
            modifier = Modifier.fillMaxWidth().height(180.dp).clip(shape).border(2.dp, MaterialTheme.colorScheme.outline, shape)
        )
    }
}

/** Choose how many, at most what is left, and reserve (K8). */
@Composable
private fun ReserveSection(
    quantity: Int,
    quantityLeft: Int,
    totalPrice: String,
    isReserving: Boolean,
    onQuantityChange: (Int) -> Unit,
    onReserve: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(R.string.label_bag_quantity),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f)
        )
        QuantityButton(
            symbol = "−",
            description = stringResource(R.string.quantity_less),
            enabled = quantity > 1 && !isReserving,
            onClick = { onQuantityChange(quantity - 1) }
        )
        Text(
            quantity.toString(),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 32.dp)
        )
        QuantityButton(
            symbol = "+",
            description = stringResource(R.string.quantity_more),
            enabled = quantity < quantityLeft && !isReserving,
            onClick = { onQuantityChange(quantity + 1) }
        )
    }
    SaveBiteButton(
        text = stringResource(R.string.reserve_for, totalPrice),
        onClick = onReserve,
        isLoading = isReserving,
        // Room for the hard shadow below the button
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun QuantityButton(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    OutlinedIconButton(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(2.dp, if (enabled) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.size(44.dp)
    ) {
        // TalkBack reads "Eén meer" instead of "+"
        Text(
            symbol,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.clearAndSetSemantics { contentDescription = description }
        )
    }
}

@Composable
private fun BagPhoto(bag: BagDetail) {
    val shape = MaterialTheme.shapes.large
    val modifier = Modifier.fillMaxWidth().height(200.dp).clip(shape).border(2.dp, MaterialTheme.colorScheme.outline, shape)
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
