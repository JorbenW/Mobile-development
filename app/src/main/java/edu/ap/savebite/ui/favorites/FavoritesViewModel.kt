package edu.ap.savebite.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import edu.ap.savebite.SaveBiteApplication
import edu.ap.savebite.data.FavoriteRepository
import edu.ap.savebite.data.local.FavoriteStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FavoritesUiState(
    val stores: List<FavoriteStore> = emptyList(),
    val isLoading: Boolean = true,
)

/** Favorieten (K12): the saved stores from Room. */
class FavoritesViewModel(private val favoriteRepository: FavoriteRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(FavoritesUiState())
    val uiState: StateFlow<FavoritesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            favoriteRepository.observeFavorites().collect { _uiState.value = FavoritesUiState(it, isLoading = false) }
        }
    }

    fun remove(storeId: String) {
        viewModelScope.launch { favoriteRepository.remove(storeId) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SaveBiteApplication).container
                FavoritesViewModel(container.favoriteRepository)
            }
        }
    }
}
