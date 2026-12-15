package edu.ap.savebite.ui.codecheck

import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import edu.ap.savebite.R
import edu.ap.savebite.SaveBiteApplication
import edu.ap.savebite.data.AuthRepository
import edu.ap.savebite.data.CannotCollectException
import edu.ap.savebite.data.ReservationRepository
import edu.ap.savebite.data.model.Reservation
import edu.ap.savebite.data.model.ReservationStatus
import edu.ap.savebite.ui.authErrorMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

/** The reservation found with the code, ready to show. */
data class FoundReservation(
    val id: String,
    val bagTitle: String,
    val quantity: Int,
    /** e.g. "17:00–18:00" */
    val pickupWindow: String,
)

data class CodeCheckUiState(
    val code: String = "",
    val isSearching: Boolean = false,
    /** A reservation that can be collected; null when nothing (valid) was found. */
    val found: FoundReservation? = null,
    val isCollecting: Boolean = false,
    /** "Opgehaald" worked. */
    @StringRes val successMessage: Int? = null,
    /** Not found, already collected, cancelled or no internet. */
    @StringRes val errorMessage: Int? = null,
)

/** Code controleren (H6): the merchant types or scans a pickup code and marks the reservation as collected. */
class CodeCheckViewModel(
    private val authRepository: AuthRepository,
    private val reservationRepository: ReservationRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CodeCheckUiState())
    val uiState: StateFlow<CodeCheckUiState> = _uiState.asStateFlow()

    /** Capitals only and at most 6 characters, like the codes themselves (K9). */
    fun onCodeChange(code: String) = _uiState.update {
        it.copy(
            code = code.uppercase().filter { c -> c.isLetterOrDigit() }.take(CODE_LENGTH),
            found = null,
            successMessage = null,
            errorMessage = null
        )
    }

    /** A scanned QR code holds the pickup code (X1), so search it at once. Any other QR code is not one of ours. */
    fun onCodeScanned(code: String) {
        onCodeChange(code)
        if (code.length == CODE_LENGTH) search()
        else _uiState.update { it.copy(code = "", errorMessage = R.string.error_code_not_found) }
    }

    fun search() {
        val state = _uiState.value
        if (state.isSearching) return
        if (state.code.length != CODE_LENGTH) {
            _uiState.update { it.copy(errorMessage = R.string.error_code_length) }
            return
        }
        val storeId = authRepository.currentUid ?: return
        _uiState.update { it.copy(isSearching = true, found = null, successMessage = null, errorMessage = null) }
        viewModelScope.launch {
            try {
                val reservation = reservationRepository.findByCode(storeId, state.code)
                _uiState.update { it.copy(isSearching = false).withResult(reservation) }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "Searching the code failed", e)
                _uiState.update {
                    it.copy(isSearching = false, errorMessage = authErrorMessage(e, R.string.error_code_search_failed))
                }
            }
        }
    }

    private fun CodeCheckUiState.withResult(reservation: Reservation?): CodeCheckUiState = when (reservation?.status) {
        null -> copy(errorMessage = R.string.error_code_not_found)
        ReservationStatus.COLLECTED.value -> copy(errorMessage = R.string.error_code_already_collected)
        ReservationStatus.CANCELLED.value -> copy(errorMessage = R.string.error_code_cancelled)
        else -> copy(
            found = FoundReservation(
                id = reservation.id,
                bagTitle = reservation.bagTitle,
                quantity = reservation.quantity,
                pickupWindow = listOfNotNull(reservation.pickupStart, reservation.pickupEnd)
                    .joinToString("–") { timeFormat.format(it.toDate()) }
            )
        )
    }

    fun markCollected() {
        val found = _uiState.value.found ?: return
        // A double tap must not start a second transaction
        if (_uiState.value.isCollecting) return
        _uiState.update { it.copy(isCollecting = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                reservationRepository.markCollected(found.id)
                // Empty again, ready for the next customer
                _uiState.update { CodeCheckUiState(successMessage = R.string.code_collected) }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "Marking as collected failed", e)
                // Firestore can wrap an exception from inside the transaction, so look at the cause too
                val message = if (e is CannotCollectException || e.cause is CannotCollectException) {
                    R.string.error_code_not_reserved
                } else {
                    authErrorMessage(e, R.string.error_collect_failed)
                }
                _uiState.update { it.copy(isCollecting = false, found = null, errorMessage = message) }
            }
        }
    }

    companion object {
        private const val TAG = "CodeCheckViewModel"
        private const val CODE_LENGTH = 6
        private val timeFormat = SimpleDateFormat("HH:mm", Locale.forLanguageTag("nl-BE"))

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SaveBiteApplication).container
                CodeCheckViewModel(container.authRepository, container.reservationRepository)
            }
        }
    }
}
