package com.aerodeck.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PairingAndQrTest {
    @Test
    fun pairingUriRoundTripWithSpecialCharacters() {
        val original =
            PairingPayload(
                host = "192.168.1.42",
                port = 8765,
                pin = "7391",
                hostName = "Frank's Studio PC",
            )
        val uri = PairingUri.build(original)
        assertTrue(uri.startsWith("aerodeck://connect?"))

        val parsed = PairingUri.parse(uri)
        assertNotNull(parsed)
        assertEquals(original, parsed)
    }

    @Test
    fun malformedPairingUrisReturnNull() {
        assertNull(PairingUri.parse("https://example.com?host=1.2.3.4&port=8765&pin=1234"))
        assertNull(PairingUri.parse("aerodeck://connect?host=192.168.1.10&port=80&pin=1234"))
        assertNull(PairingUri.parse("aerodeck://connect?host=192.168.1.10&port=8765&pin=12ab"))
        assertNull(PairingUri.parse("aerodeck://connect?port=8765&pin=1234"))
    }

    @Test
    fun qrCodeMatrixEncodesPairingUriWithValidFinderPatterns() {
        val uri =
            PairingUri.build(
                PairingPayload(
                    host = "192.168.1.105",
                    port = 8765,
                    pin = "4242",
                    hostName = "AeroHost",
                ),
            )
        val matrix = QrCodeMatrix.encode(uri)
        assertTrue(matrix.size >= 21)
        assertEquals(matrix.size * matrix.size, matrix.modules.size)

        // Verify top-left 7x7 finder outer ring and center 3x3 dark core.
        for (i in 0..6) {
            assertTrue(matrix[i, 0])
            assertTrue(matrix[i, 6])
            assertTrue(matrix[0, i])
            assertTrue(matrix[6, i])
        }
        assertTrue(matrix[3, 3])
        // Separator around top-left finder must be light.
        assertTrue(!matrix[7, 0])
        assertTrue(!matrix[0, 7])
    }
}
