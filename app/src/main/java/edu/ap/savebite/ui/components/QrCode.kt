package edu.ap.savebite.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeEncoder
import edu.ap.savebite.R

/** QR code of a pickup code (X1), made on the device, so it also works offline. Always black on white to stay scannable. */
@Composable
fun PickupQrCode(pickupCode: String, modifier: Modifier = Modifier) {
    // Size 0: ZXing makes the smallest image, one pixel per block; Image scales it up
    val bitmap = remember(pickupCode) {
        BarcodeEncoder().encodeBitmap(pickupCode, BarcodeFormat.QR_CODE, 0, 0).asImageBitmap()
    }
    Image(
        bitmap = bitmap,
        contentDescription = stringResource(R.string.qr_code),
        // None keeps the blocks sharp
        filterQuality = FilterQuality.None,
        modifier = modifier.size(160.dp)
    )
}
