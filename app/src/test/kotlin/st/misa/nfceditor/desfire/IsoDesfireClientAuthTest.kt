package st.misa.nfceditor.desfire

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Handshake vectors published in "DESFire EV1 Communication Examples" (hack.cert.pl), captured on
 * a card with the all-zero factory key. RndA is pinned so the exact bytes on the wire can be
 * compared, and the card's rotated RndA must be accepted.
 */
class IsoDesfireClientAuthTest {

    private val factoryKey = ByteArray(16)

    @Test
    fun answersThe3desChallengeWithThePublishedVector() = runBlocking {
        val sent = mutableListOf<ByteArray>()
        val client = IsoDesfireClient(
            transceiver = { apdu ->
                sent += apdu
                if (sent.size == 1) {
                    hex("DE 50 F9 23 10 CA F5 A5") + sw(0xAF)
                } else {
                    hex("1D 9D 29 54 69 7D E7 60") + sw(0x00)
                }
            },
            randomBytes = { hex("C9 6C E3 5E 4D 60 87 F2") },
        )

        client.authenticate(CardKey(KeyScheme.TripleDes, 0, factoryKey))

        assertEquals(2, sent.size)
        assertEquals(0x1A, sent[0][1].toInt() and 0xFF)
        assertContentEquals(
            hex("E0 06 16 66 87 04 D5 54 9C 8D 6A 13 A0 F8 FC ED"),
            sent[1].copyOfRange(5, 21),
        )
    }

    @Test
    fun answersTheAesChallengeWithThePublishedVector() = runBlocking {
        val sent = mutableListOf<ByteArray>()
        val client = IsoDesfireClient(
            transceiver = { apdu ->
                sent += apdu
                if (sent.size == 1) {
                    hex("B9 69 FD FE 56 FD 91 FC 9D E6 F6 F2 13 B8 FD 1E") + sw(0xAF)
                } else {
                    hex("80 0D B6 80 BC 14 6B D1 21 D6 57 8F 2D 2E 20 59") + sw(0x00)
                }
            },
            randomBytes = { hex("F4 4B 26 F5 68 6F 3A 39 1C D3 8E BD 10 77 22 81") },
        )

        client.authenticate(CardKey(KeyScheme.Aes, 0, factoryKey))

        assertEquals(2, sent.size)
        assertEquals(0xAA, sent[0][1].toInt() and 0xFF)
        assertContentEquals(
            hex(
                "36 AA D7 DF 6E 43 6B A0 8D 18 61 38 30 A7 0D 5A " +
                    "D4 3E 3D 3F 4A 8D 47 54 1E EE 62 3A 93 4E 47 74",
            ),
            sent[1].copyOfRange(5, 37),
        )
    }

    @Test
    fun rejectsACardThatDoesNotProveItKnowsTheKey(): Unit = runBlocking {
        var calls = 0
        val client = IsoDesfireClient(
            transceiver = {
                calls++
                if (calls == 1) {
                    hex("B9 69 FD FE 56 FD 91 FC 9D E6 F6 F2 13 B8 FD 1E") + sw(0xAF)
                } else {
                    hex("00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00") + sw(0x00)
                }
            },
            randomBytes = { hex("F4 4B 26 F5 68 6F 3A 39 1C D3 8E BD 10 77 22 81") },
        )

        assertFailsWith<DesfireError.AuthenticationFailed> {
            client.authenticate(CardKey(KeyScheme.Aes, 0, factoryKey))
        }
    }

    @Test
    fun surfacesARejectedKeyAsAnAuthenticationError(): Unit = runBlocking {
        val client = IsoDesfireClient(
            transceiver = { sw(0xAE) },
            randomBytes = { ByteArray(16) },
        )

        assertFailsWith<DesfireError.AuthenticationRequired> {
            client.authenticate(CardKey(KeyScheme.Aes, 0, factoryKey))
        }
    }
}

private fun hex(text: String): ByteArray =
    text.split(" ").filter { it.isNotBlank() }.map { it.toInt(16).toByte() }.toByteArray()

private fun sw(code: Int): ByteArray = byteArrayOf(0x91.toByte(), code.toByte())
