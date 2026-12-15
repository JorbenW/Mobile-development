package edu.ap.savebite.ui.orders

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import edu.ap.savebite.R
import edu.ap.savebite.data.model.ReservationStatus
import edu.ap.savebite.ui.components.ErrorMessage
import edu.ap.savebite.ui.components.PickupQrCode
import edu.ap.savebite.ui.components.SaveBiteSecondaryButton
import edu.ap.savebite.ui.components.StatusBadge
import edu.ap.savebite.ui.components.hardShadow
import edu.ap.savebite.ui.theme.CreamDark
import edu.ap.savebite.ui.theme.Ink
import edu.ap.savebite.ui.theme.Mustard
import edu.ap.savebite.ui.theme.StatusGreen

/** Bestellingen (K10): active and past reservations with status and pickup code, from Room. */
@Composable
fun OrdersScreen(viewModel: OrdersViewModel = viewModel(factory = OrdersViewModel.Factory)) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    uiState.confirmCancel?.let { order ->
        AlertDialog(
            onDismissRequest = viewModel::onCancelDismiss,
            title = { Text(stringResource(R.string.cancel_title)) },
            text = { Text(stringResource(R.string.cancel_question, order.quantity, order.bagTitle, order.storeName)) },
            confirmButton = {
                TextButton(onClick = viewModel::cancel) {
                    Text(stringResource(R.string.cancel_confirm), color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onCancelDismiss) {
                    Text(stringResource(R.string.cancel_keep), color = MaterialTheme.colorScheme.onSurface)
                }
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    }

    when {
        uiState.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        uiState.active.isEmpty() && uiState.past.isEmpty() -> Text(
            stringResource(R.string.orders_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(32.dp)
        )
        else -> LazyColumn(
            contentPadding = PaddingValues(start = 18.dp, end = 22.dp, top = 10.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            uiState.errorMessage?.let { item { ErrorMessage(stringResource(it)) } }
            if (uiState.active.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.orders_active)) }
                items(uiState.active, key = { it.id }) { order ->
                    OrderRow(
                        order,
                        active = true,
                        isCancelling = order.id == uiState.cancellingId,
                        onCancel = { viewModel.onCancelClick(order) }
                    )
                }
            }
            if (uiState.past.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.orders_past)) }
                items(uiState.past, key = { it.id }) { order -> OrderRow(order, active = false) }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun OrderRow(
    order: OrderItem,
    active: Boolean,
    isCancelling: Boolean = false,
    onCancel: () -> Unit = {}
) {
    val shape = MaterialTheme.shapes.large
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .hardShadow(cornerRadius = 16.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest, shape)
            .border(2.dp, MaterialTheme.colorScheme.outline, shape)
            .padding(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
            Text(
                stringResource(R.string.reserved_bags, order.quantity, order.bagTitle),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            StatusBadge(stringResource(order.status.label(active)), background = order.status.color(active))
        }
        Text(order.storeName, style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(R.string.pickup_window, order.pickupWindow), style = MaterialTheme.typography.bodyMedium)
        if (active) {
            // Big, so the merchant can read it from the screen
            Text(
                order.pickupCode,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 4.sp
                ),
                // Always dark on mustard, also in dark mode
                color = Ink,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Mustard, MaterialTheme.shapes.small)
                    .border(2.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
                    .padding(vertical = 8.dp)
            )
            PickupQrCode(order.pickupCode, Modifier.align(Alignment.CenterHorizontally))
        } else {
            Text(
                stringResource(R.string.orders_code, order.pickupCode),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (order.canCancel) {
            SaveBiteSecondaryButton(
                text = stringResource(if (isCancelling) R.string.cancel_busy else R.string.cancel_reservation),
                onClick = onCancel,
                enabled = !isCancelling,
                modifier = Modifier.padding(top = 4.dp, bottom = 3.dp)
            )
        }
    }
}

/** A reservation that was never collected and whose window is over is shown as "Verlopen". */
private fun ReservationStatus.label(active: Boolean): Int = when (this) {
    ReservationStatus.RESERVED -> if (active) R.string.status_reserved else R.string.status_expired
    ReservationStatus.COLLECTED -> R.string.status_collected
    ReservationStatus.CANCELLED -> R.string.status_cancelled
}

private fun ReservationStatus.color(active: Boolean): Color = when (this) {
    ReservationStatus.RESERVED -> if (active) Mustard else CreamDark
    ReservationStatus.COLLECTED -> StatusGreen
    ReservationStatus.CANCELLED -> CreamDark
}
