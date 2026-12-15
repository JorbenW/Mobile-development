package edu.ap.savebite.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import edu.ap.savebite.R
import edu.ap.savebite.ui.components.SaveBiteButton
import edu.ap.savebite.ui.components.SaveBiteSecondaryButton
import edu.ap.savebite.ui.components.hardShadow
import edu.ap.savebite.ui.theme.Ink
import edu.ap.savebite.ui.theme.Mustard

/** Shown after reserving: the pickup code (K9) and where and when to pick up. */
@Composable
fun ReservationConfirmation(confirmation: Confirmation, address: String?, onDone: () -> Unit, onOrders: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 24.dp)
    ) {
        Text(stringResource(R.string.reserved_title), style = MaterialTheme.typography.headlineMedium)
        Text(
            stringResource(R.string.reserved_show_code),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        Text(
            confirmation.pickupCode,
            style = MaterialTheme.typography.displaySmall.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 6.sp
            ),
            color = Ink,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .hardShadow(cornerRadius = 16.dp)
                .background(Mustard, MaterialTheme.shapes.large)
                .border(2.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
                .padding(vertical = 22.dp)
        )
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.reserved_bags, confirmation.quantity, confirmation.bagTitle),
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                stringResource(R.string.reserved_total, confirmation.totalPrice),
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                stringResource(R.string.pickup_window, confirmation.pickupWindow),
                style = MaterialTheme.typography.bodyLarge
            )
            Text(confirmation.storeName, style = MaterialTheme.typography.titleMedium)
            if (address != null) Text(address, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SaveBiteButton(text = stringResource(R.string.reserved_to_orders), onClick = onOrders)
        SaveBiteSecondaryButton(
            text = stringResource(R.string.reserved_done),
            onClick = onDone,
            // Room for the hard shadow below the button
            modifier = Modifier.padding(bottom = 6.dp)
        )
    }
}
