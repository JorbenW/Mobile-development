package edu.ap.savebite.ui.favorites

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import edu.ap.savebite.R
import edu.ap.savebite.data.local.FavoriteStore
import edu.ap.savebite.ui.components.FavoriteButton
import edu.ap.savebite.ui.components.hardShadow

/** Favorieten (K12): the saved stores, with a heart to remove them. A tap on a store does nothing. */
@Composable
fun FavoritesScreen(viewModel: FavoritesViewModel = viewModel(factory = FavoritesViewModel.Factory)) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when {
        uiState.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        uiState.stores.isEmpty() -> Text(
            stringResource(R.string.favorites_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(32.dp)
        )
        else -> LazyColumn(
            contentPadding = PaddingValues(start = 18.dp, end = 22.dp, top = 10.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(uiState.stores, key = { it.storeId }) { store ->
                FavoriteRow(store, onRemove = { viewModel.remove(store.storeId) })
            }
        }
    }
}

@Composable
private fun FavoriteRow(store: FavoriteStore, onRemove: () -> Unit) {
    val shape = MaterialTheme.shapes.large
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .hardShadow(cornerRadius = 16.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest, shape)
            .border(2.dp, MaterialTheme.colorScheme.outline, shape)
            .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                store.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (store.address.isNotBlank()) {
                Text(store.address, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        FavoriteButton(isFavorite = true, onClick = onRemove)
    }
}
