package edu.ap.savebite.ui.location

import android.Manifest
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import edu.ap.savebite.R
import edu.ap.savebite.ui.components.ErrorMessage
import edu.ap.savebite.ui.components.InfoMessage
import edu.ap.savebite.ui.components.OsmMap
import edu.ap.savebite.ui.components.PermissionMessage
import edu.ap.savebite.ui.components.PermissionRefused
import edu.ap.savebite.ui.components.SaveBiteButton
import edu.ap.savebite.ui.components.SaveBiteSecondaryButton
import edu.ap.savebite.ui.theme.Ink
import edu.ap.savebite.ui.theme.Tomato

/** Where the customer is in the permission flow. Only screen state, so it lives here. */
private enum class LocationStep {
    EXPLAIN,
    APPROXIMATE,
    /** Refused once: the dialog can still be shown again. */
    REFUSED,
    /** Refused for good (second refusal or "Niet meer vragen"): only the app settings can allow it. */
    DENIED_FOREVER,
}

private val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION
)

/**
 * K1: asks the customer where to search, shown by Kaart (and Ontdekken) while there is no chosen location.
 * Explanation first, the system dialog only after a tap (ADR 0006: RequestMultiplePermissions, no Accompanist).
 * Precise or approximate: the device location. Refused: the customer sets a pin.
 * Setting the location in LocationRepository is enough: the tab then shows its own content.
 */
@Composable
fun LocationContent(
    modifier: Modifier = Modifier,
    viewModel: LocationViewModel = viewModel(factory = LocationViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val activity = LocalActivity.current
    var step by rememberSaveable { mutableStateOf(LocationStep.EXPLAIN) }
    var pinLat by rememberSaveable { mutableStateOf<Double?>(null) }
    var pinLon by rememberSaveable { mutableStateOf<Double?>(null) }

    val launcher = rememberLauncherForActivityResult(RequestMultiplePermissions()) { results ->
        step = when {
            results[Manifest.permission.ACCESS_FINE_LOCATION] == true -> {
                viewModel.useDeviceLocation()
                LocationStep.EXPLAIN
            }
            // Only approximate: still usable, but tell the customer the distances can be off
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true -> LocationStep.APPROXIMATE
            // Checked here, right after the answer: the step must change for the screen to update
            activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
                activity, Manifest.permission.ACCESS_FINE_LOCATION
            ) -> LocationStep.REFUSED
            else -> LocationStep.DENIED_FOREVER
        }
    }

    // On opening and after returning from the app settings: permission already there, so no need to ask.
    // Reads `step` itself, not rememberUpdatedState: ON_RESUME comes right after the answer, before a recomposition
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && step != LocationStep.APPROXIMATE &&
                viewModel.hasPermission()
            ) {
                viewModel.useDeviceLocation()
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(stringResource(R.string.location_title), style = MaterialTheme.typography.headlineSmall)

        if (uiState.isLoading) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(color = Tomato)
                Text(stringResource(R.string.location_loading), style = MaterialTheme.typography.bodyMedium)
            }
            return@Column
        }

        when (step) {
            LocationStep.EXPLAIN -> PermissionMessage(
                text = stringResource(R.string.location_customer_explain),
                buttonText = stringResource(R.string.location_permission_allow),
                onClick = { launcher.launch(LOCATION_PERMISSIONS) }
            )
            LocationStep.APPROXIMATE -> {
                PermissionMessage(
                    text = stringResource(R.string.location_customer_approximate),
                    buttonText = stringResource(R.string.location_allow_precise),
                    onClick = { launcher.launch(LOCATION_PERMISSIONS) }
                )
                SaveBiteSecondaryButton(
                    text = stringResource(R.string.location_continue_approximate),
                    onClick = viewModel::useDeviceLocation
                )
            }
            LocationStep.REFUSED, LocationStep.DENIED_FOREVER -> PermissionRefused(
                shouldShowRationale = step == LocationStep.REFUSED,
                rationale = stringResource(R.string.location_customer_rationale),
                askAgainText = stringResource(R.string.location_permission_ask_again),
                onAskAgain = { launcher.launch(LOCATION_PERMISSIONS) },
                deniedForever = stringResource(R.string.location_customer_denied_forever),
            )
        }

        uiState.errorMessage?.let { ErrorMessage(stringResource(it)) }

        // Without the device location, the customer picks the place on the map
        if (step == LocationStep.REFUSED || step == LocationStep.DENIED_FOREVER || uiState.errorMessage != null) {
            InfoMessage(stringResource(R.string.location_pin_hint))
            OsmMap(
                pinLat = pinLat,
                pinLon = pinLon,
                onPinMoved = { lat, lon -> pinLat = lat; pinLon = lon },
                zoom = 12.0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .border(2.dp, Ink, MaterialTheme.shapes.medium)
            )
            val lat = pinLat
            val lon = pinLon
            if (lat != null && lon != null) {
                SaveBiteButton(
                    text = stringResource(R.string.location_use_pin),
                    onClick = { viewModel.usePin(lat, lon) }
                )
            }
        }
    }
}
