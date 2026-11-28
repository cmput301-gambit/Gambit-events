package com.campsitereservationapp.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests for [CampsiteQr] (US 02.02.01). */
class CampsiteQrTest {

    @Test
    fun linkFor_usesGambitCampsiteFormat() {
        assertEquals("gambit://campsite/camp-1", CampsiteQr.linkFor("camp-1"))
    }

    @Test
    fun linkFor_thenCampsiteIdFrom_roundTrips() {
        for (id in listOf("campsite-lakeside-loop", "abc_123", "X9fK2pQ")) {
            assertEquals(id, CampsiteQr.campsiteIdFrom(CampsiteQr.linkFor(id)))
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun linkFor_blankId_throws() {
        CampsiteQr.linkFor("  ")
    }

    @Test(expected = IllegalArgumentException::class)
    fun linkFor_idWithSlash_throws() {
        CampsiteQr.linkFor("a/b")
    }

    @Test
    fun campsiteIdFrom_rejectsWrongSchemeOrHost() {
        assertNull(CampsiteQr.campsiteIdFrom("https://campsite/camp-1"))
        assertNull(CampsiteQr.campsiteIdFrom("http://campsite/camp-1"))
        assertNull(CampsiteQr.campsiteIdFrom("gambit://lottery/camp-1"))
        assertNull(CampsiteQr.campsiteIdFrom("camp-1"))
        assertNull(CampsiteQr.campsiteIdFrom(""))
    }

    @Test
    fun campsiteIdFrom_rejectsBlankOrMissingId() {
        assertNull(CampsiteQr.campsiteIdFrom("gambit://campsite"))
        assertNull(CampsiteQr.campsiteIdFrom("gambit://campsite/"))
        assertNull(CampsiteQr.campsiteIdFrom("gambit://campsite/   "))
    }

    @Test
    fun campsiteIdFrom_rejectsExtraPathSegments() {
        assertNull(CampsiteQr.campsiteIdFrom("gambit://campsite/a/b"))
    }

    @Test
    fun encode_producesNonEmptySquareMatrix() {
        val matrix = CampsiteQr.encode(CampsiteQr.linkFor("camp-1"), size = 256)

        assertEquals(256, matrix.width)
        assertEquals(256, matrix.height)
        var dark = 0
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                if (matrix.get(x, y)) dark++
            }
        }
        assertTrue("QR code should have dark modules", dark > 0)
        assertTrue("QR code should have light modules", dark < 256 * 256)
    }
}
