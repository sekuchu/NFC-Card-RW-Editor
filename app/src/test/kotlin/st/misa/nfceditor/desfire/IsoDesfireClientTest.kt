package st.misa.nfceditor.desfire

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class IsoDesfireClientTest {

    @Test
    fun chunksWriteDataIntoFortyByteCommandsAtAdvancingOffsets() = runBlocking {
        val sent = mutableListOf<ByteArray>()
        val client = IsoDesfireClient(
            transceiver = { apdu ->
                sent += apdu
                byteArrayOf(0x91.toByte(), 0x00)
            },
        )

        client.selectApplication(Aid(0x00000D))
        client.writeData(fileId = 2, offset = 10, data = ByteArray(100) { it.toByte() })

        val writes = sent.drop(1)
        assertEquals(3, writes.size)
        assertEquals(listOf(0x3D, 0x3D, 0x3D), writes.map { it[1].toInt() and 0xFF })
        assertEquals(listOf(40, 40, 20), writes.map { (it[4].toInt() and 0xFF) - 7 })
        assertEquals(
            listOf(10, 50, 90),
            writes.map {
                (it[6].toInt() and 0xFF) or
                    ((it[7].toInt() and 0xFF) shl 8) or
                    ((it[8].toInt() and 0xFF) shl 16)
            },
        )
    }
}
