package com.campsitereservationapp.model

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter

/**
 * Builds and reads the QR code links that open a campsite in the app (US 02.02.01).
 *
 * **Purpose:** an owner shares a QR code (or its link) for a campsite. Scanning it
 * opens `gambit://campsite/<campsiteId>`, which the app's deep link sends to the
 * campsite details screen.
 *
 * **Design rationale:** pure Kotlin plus zxing core (plain Java), with no Android
 * classes, so the link format and the encoder can be unit tested. Turning the
 * [BitMatrix] into an image for the screen lives in the UI layer.
 *
 * **Outstanding issues:** some phone camera apps show custom-scheme links as plain
 * text instead of offering to open them.
 */
object CampsiteQr {
    /** URI scheme the app registers in the manifest. */
    const val SCHEME = "gambit"

    /** URI host for campsite links. */
    const val HOST = "campsite"

    private const val PREFIX = "$SCHEME://$HOST/"

    /**
     * Returns the link that opens the campsite with [campsiteId].
     *
     * @throws IllegalArgumentException if [campsiteId] is blank or contains a '/'
     */
    fun linkFor(campsiteId: String): String {
        require(campsiteId.isNotBlank()) { "campsiteId must not be blank" }
        require('/' !in campsiteId) { "campsiteId must not contain '/'" }
        return PREFIX + campsiteId
    }

    /**
     * Reads the campsite ID back out of a link made by [linkFor].
     *
     * @return the campsite ID, or null if [link] is not a campsite link
     * (wrong scheme or host, blank ID, or extra path segments)
     */
    fun campsiteIdFrom(link: String): String? {
        val trimmed = link.trim()
        if (!trimmed.startsWith(PREFIX)) return null
        val id = trimmed.removePrefix(PREFIX)
        if (id.isBlank() || '/' in id) return null
        return id
    }

    /**
     * Encodes [link] as a square QR code.
     *
     * @param link text to encode, usually from [linkFor]
     * @param size width and height of the matrix in pixels
     * @return the QR code, where `true` is a dark pixel
     */
    fun encode(link: String, size: Int = 512): BitMatrix =
        QRCodeWriter().encode(
            link,
            BarcodeFormat.QR_CODE,
            size,
            size,
            mapOf(EncodeHintType.MARGIN to 1),
        )
}
