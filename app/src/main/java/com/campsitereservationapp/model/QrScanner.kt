package com.campsitereservationapp.model

import android.graphics.Bitmap
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

/**
 * Reads QR codes out of a photo.
 *
 * **Purpose:** lets an entrant scan a campsite's QR code to open its details
 * (US 01.12.01). Used by `CampsiteListScreen`, which passes the photo in and
 * turns the scanned text into a campsite ID with `CampsiteQr`.
 *
 * **Design rationale:** a thin wrapper around Google ML Kit's barcode scanner,
 * so screens don't deal with ML Kit options or closing the scanner themselves.
 *
 * **Outstanding issues:** it uses Android and ML Kit classes, so it can't be
 * unit tested and fits `service/` better than `model/`.
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; class and method KDoc.
 */
class QrScanner {

    /**
     * Looks for QR codes in [bitmap] and reports the text inside each one.
     *
     * The work runs in the background; exactly one of the callbacks is called
     * when it finishes, and the scanner is closed either way.
     *
     * @param bitmap the photo to scan
     * @param onResult called with the text of every QR code found (empty if none)
     * @param onError called if ML Kit fails to process the photo
     */
    fun scanQrFromBitmap(
        bitmap: Bitmap,
        onResult: (List<String>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()

        val image = InputImage.fromBitmap(bitmap, 0)

        val scanner = BarcodeScanning.getClient(options)

        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                val qrValues = barcodes.mapNotNull { it.rawValue }
                onResult(qrValues)
            }
            .addOnFailureListener { exception ->
                onError(exception)
            }
            .addOnCompleteListener {
                scanner.close()
            }
    }
}