package com.campsitereservationapp.ui.components

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.google.zxing.common.BitMatrix

/**
 * Turns a zxing QR [BitMatrix] into an [ImageBitmap] Compose can draw (US 02.02.01).
 *
 * **Purpose:** `OwnerCampsiteDetailsScreen` uses it to show a campsite's QR code
 * so the owner can share it.
 *
 * **Design rationale:** an extension function, so callers write
 * `matrix.toImageBitmap()`. Dark modules become black and the rest white, so the
 * code scans in both light and dark themes.
 *
 * **Outstanding issues:** None.
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; Purpose / Design rationale / Outstanding issues lines.
 */
fun BitMatrix.toImageBitmap(): ImageBitmap {
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
        val row = y * width
        for (x in 0 until width) {
            pixels[row + x] = if (get(x, y)) Color.BLACK else Color.WHITE
        }
    }
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    return bitmap.asImageBitmap()
}
