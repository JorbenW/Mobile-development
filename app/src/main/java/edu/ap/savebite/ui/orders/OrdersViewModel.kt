package edu.ap.savebite.ui.orders

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import edu.ap.savebite.SaveBiteApplication
import edu.ap.savebite.data.AuthRepository
import edu.ap.savebite.data.ReservationRepository
import edu.ap.savebite.data.local.CachedReservation
import edu.ap.savebite.data.model.ReservationStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** One reservation in Bestellingen, ready to show. */
data class OrderItem(
    val id: String,
    val bagTitle: String,
    val storeName: String,
    val quantity: Int,
    val pickupCode: String,
    /** e.g. "8 dec. · 17:00–18:00" */
    val pickupWindow: String,
    val status: ReservationStatus,
)

data class OrdersUiState(
    /** Reserved and the pickup window is not over yet. */
    val active: List<OrderItem> = emptyList(),
    /** Collected, cancelled, or the pickup window is over. */
    val past: List<OrderItem> = emptyList(),
    val isLoading: Boolean = true,
)

/** Bestellingen (K10): the screen reads only from Room; Firestore fills Room in the background. */
class OrdersViewModel(
    authRepository: AuthRepository,
    private val reservationRepository: ReservationRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(OrdersUiState())
    val uiState: StateFlow<OrdersUiState> = _uiState.asStateFlow()

    init {
        val uid = authRepository.currentUid
        if (uid == null) {
            _uiState.update { it.copy(isLoading = false) }
        } else {
            observeRoom(uid)
            syncFromFirestore(uid)
        }
    }

    private fun observeRoom(uid: String) {
        viewModelScope.launch {
            reservationRepository.observeMyReservations(uid).collect { reservations ->
                val now = System.currentTimeMillis()
                val (active, past) = reservations.partition { it.isActive(now) }
                _uiState.update {
                    it.copy(active = active.map { r -> r.toItem() }, past = past.map { r -> r.toItem() }, isLoading = false)
                }
            }
        }
    }

    /** Without internet this simply waits; Room keeps showing the last known list. */
    private fun syncFromFirestore(uid: String) {
        viewModelScope.launch {
            try {
                reservationRepository.syncMyReservations(uid)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "Syncing the reservations failed", e)
            }
        }
    }

    private fun CachedReservation.isActive(now: Long) =
        status == ReservationStatus.RESERVED.value && (pickupEnd ?: 0) > now

    private fun CachedReservation.toItem() = OrderItem(
        id = id,
        bagTitle = bagTitle,
        storeName = storeName,
        quantity = quantity,
        pickupCode = pickupCode,
        pickupWindow = pickupWindow(pickupStart, pickupEnd),
        status = ReservationStatus.entries.find { it.value == status } ?: ReservationStatus.RESERVED,
    )

    private fun pickupWindow(start: Long?, end: Long?): String {
        if (start == null || end == null) return ""
        return "${dateFormat.format(Date(start))} · ${timeFormat.format(Date(start))}–${timeFormat.format(Date(end))}"
    }

    companion object {
        private const val TAG = "OrdersViewModel"
        private val BELGIUM = Locale.forLanguageTag("nl-BE")
        private val dateFormat = SimpleDateFormat("d MMM", BELGIUM)
        private val timeFormat = SimpleDateFormat("HH:mm", BELGIUM)

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SaveBiteApplication).container
                OrdersViewModel(container.authRepository, container.reservationRepository)
            }
        }
    }
}
