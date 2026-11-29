package com.campsitereservationapp.model

import android.graphics.Bitmap
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

class QrScanner {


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