package st.misa.nfceditor.desfire

import java.security.SecureRandom

/**
 * DESFire native commands wrapped in ISO 7816 APDUs. The command loop follows `91 AF`
 * continuation frames, so multi-frame responses read in full.
 */
class IsoDesfireClient(
    private val transceiver: Transceiver,
    private val randomBytes: (Int) -> ByteArray = defaultRandom(),
) : DesfireClient {

    override suspend fun getVersion(): CardVersion {
        val data = command(GET_VERSION)
        if (data.size < CardVersion.SOFTWARE_OFFSET + 7) {
            throw DesfireError.Malformed("version response of ${data.size} bytes")
        }
        return CardVersion.fromSoftwareBytes(data)
    }

    override suspend fun getApplicationIds(): List<Aid> {
        val data = command(GET_APPLICATION_IDS)
        if (data.size % 3 != 0) throw DesfireError.Malformed("application id list length ${data.size}")
        return List(data.size / 3) { Aid.fromWireBytes(data, it * 3) }
    }

    override suspend fun selectApplication(aid: Aid) {
        command(SELECT_APPLICATION, aid.toWireBytes())
    }

    override suspend fun getFileIds(): List<Int> =
        command(GET_FILE_IDS).map { it.toInt() and 0xFF }

    override suspend fun getFileSettings(fileId: Int): FileSettings {
        val data = command(GET_FILE_SETTINGS, byteArrayOf(fileId.toByte()))
        if (data.size < 4) throw DesfireError.Malformed("file settings length ${data.size}")
        val type = FileType.fromCode(data[0].toInt() and 0xFF)
        val size = when (type) {
            FileType.Standard, FileType.Backup, FileType.LinearRecord, FileType.CyclicRecord ->
                if (data.size >= 7) u24le(data, 4) else null
            else -> null
        }
        return FileSettings(
            type = type,
            communication = data[1].toInt() and 0xFF,
            accessRights = (data[2].toInt() and 0xFF) or ((data[3].toInt() and 0xFF) shl 8),
            size = size,
            rawHex = data.toHexString(),
        )
    }

    /**
     * The three-frame challenge of AuthenticateAES (0xAA) or AuthenticateISO (0x1A): the card
     * enciphers RndB, we answer with RndA followed by the rotated RndB, and the card proves it
     * recovered RndA by sending it back rotated. Both commands work on EV1, EV2 and EV3, and plain
     * ReadData/WriteData need nothing further once the handshake is in.
     */
    override suspend fun authenticate(key: CardKey) {
        val blockSize = key.scheme.blockSize
        val command = if (key.scheme == KeyScheme.Aes) AUTHENTICATE_AES else AUTHENTICATE_ISO

        val challenge = frameOnce(command, byteArrayOf(key.keyNo.toByte())).payload
        if (challenge.size != blockSize) {
            throw DesfireError.Malformed("authentication challenge of ${challenge.size} bytes")
        }

        val rndB = DesfireCrypto.decrypt(key.scheme, key.bytes, ByteArray(blockSize), challenge)
        val rndA = randomBytes(blockSize)
        val answer = DesfireCrypto.encrypt(
            key.scheme,
            key.bytes,
            challenge,
            rndA + DesfireCrypto.rotateLeft(rndB),
        )

        val reply = frameOnce(ADDITIONAL_FRAME, answer).payload
        if (reply.size < blockSize) throw DesfireError.Malformed("authentication reply of ${reply.size} bytes")
        val cardRndA = DesfireCrypto.decrypt(
            key.scheme,
            key.bytes,
            answer.copyOfRange(blockSize, 2 * blockSize),
            reply.copyOfRange(0, blockSize),
        )
        if (!cardRndA.contentEquals(DesfireCrypto.rotateLeft(rndA))) {
            throw DesfireError.AuthenticationFailed("the card's answer did not match the challenge")
        }
    }

    override suspend fun readData(fileId: Int, offset: Int, length: Int): ByteArray =
        command(READ_DATA, byteArrayOf(fileId.toByte()) + le24(offset) + le24(length))

    override suspend fun getValue(fileId: Int): Int {
        val data = command(GET_VALUE, byteArrayOf(fileId.toByte()))
        if (data.size != 4) throw DesfireError.Malformed("value length ${data.size}")
        return (data[0].toInt() and 0xFF) or
            ((data[1].toInt() and 0xFF) shl 8) or
            ((data[2].toInt() and 0xFF) shl 16) or
            ((data[3].toInt() and 0xFF) shl 24)
    }

    override suspend fun readRecords(fileId: Int, offset: Int, count: Int): ByteArray =
        command(READ_RECORDS, byteArrayOf(fileId.toByte()) + le24(offset) + le24(count))

    /**
     * Writes in small chunks: 47 bytes per APDU (7 header bytes + 40 data bytes) stays inside the
     * frame size every DESFire generation accepts. Each chunk lands at its own offset.
     */
    override suspend fun writeData(fileId: Int, offset: Int, data: ByteArray) {
        var written = 0
        while (written < data.size) {
            val end = minOf(written + MAX_WRITE_CHUNK, data.size)
            val chunk = data.copyOfRange(written, end)
            command(
                WRITE_DATA,
                byteArrayOf(fileId.toByte()) + le24(offset + written) + le24(chunk.size) + chunk,
            )
            written = end
        }
    }

    override suspend fun startTransaction() {
        command(START_TRANSACTION)
    }

    override suspend fun commitTransaction() {
        command(COMMIT_TRANSACTION)
    }

    override suspend fun abortTransaction() {
        command(ABORT_TRANSACTION)
    }

    /** Sends [instruction] and follows `91 AF` continuation frames until the card reports completion. */
    private suspend fun command(instruction: Int, data: ByteArray = ByteArray(0)): ByteArray {
        var payload = ByteArray(0)
        var next = frameOnce(instruction, data)
        payload += next.payload
        while (next.status == STATUS_MORE) {
            next = frameOnce(ADDITIONAL_FRAME, ByteArray(0))
            payload += next.payload
        }
        return payload
    }

    /** One APDU exchange, returning the body and the DESFire status byte. */
    private suspend fun frameOnce(instruction: Int, data: ByteArray): Frame {
        val response = transceiver.transceive(frame(instruction, data))
        if (response.size < 2) throw DesfireError.Malformed("response of ${response.size} bytes")
        val sw1 = response[response.size - 2].toInt() and 0xFF
        val sw2 = response[response.size - 1].toInt() and 0xFF
        val payload = response.copyOfRange(0, response.size - 2)
        return when {
            sw1 == 0x90 && sw2 == 0x00 -> Frame(STATUS_OK, payload)
            sw1 != 0x91 -> throw DesfireError.Malformed("status ${sw1.hex(2)}${sw2.hex(2)}")
            sw2 == STATUS_OK || sw2 == STATUS_MORE -> Frame(sw2, payload)
            else -> throw DesfireError.fromStatus(sw2)
        }
    }

    private data class Frame(val status: Int, val payload: ByteArray)

    private fun frame(instruction: Int, data: ByteArray): ByteArray =
        if (data.isEmpty()) {
            byteArrayOf(0x90.toByte(), instruction.toByte(), 0x00, 0x00, 0x00)
        } else {
            byteArrayOf(0x90.toByte(), instruction.toByte(), 0x00, 0x00, data.size.toByte()) + data + 0x00
        }

    private fun le24(value: Int) =
        byteArrayOf(value.toByte(), (value shr 8).toByte(), (value shr 16).toByte())

    private fun u24le(bytes: ByteArray, offset: Int) =
        (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16)

    private companion object {
        const val GET_VERSION = 0x60
        const val GET_APPLICATION_IDS = 0x6A
        const val SELECT_APPLICATION = 0x5A
        const val GET_FILE_IDS = 0x6F
        const val GET_FILE_SETTINGS = 0xF5
        const val READ_DATA = 0xBD
        const val WRITE_DATA = 0x3D
        const val GET_VALUE = 0x6C
        const val READ_RECORDS = 0xBB
        const val AUTHENTICATE_ISO = 0x1A
        const val AUTHENTICATE_AES = 0xAA
        const val START_TRANSACTION = 0x1C
        const val COMMIT_TRANSACTION = 0x1D
        const val ABORT_TRANSACTION = 0x1E
        const val ADDITIONAL_FRAME = 0xAF
        const val STATUS_OK = 0x00
        const val STATUS_MORE = 0xAF
        const val MAX_WRITE_CHUNK = 40

        fun defaultRandom(): (Int) -> ByteArray {
            val random = SecureRandom()
            return { size -> ByteArray(size).also(random::nextBytes) }
        }
    }
}
