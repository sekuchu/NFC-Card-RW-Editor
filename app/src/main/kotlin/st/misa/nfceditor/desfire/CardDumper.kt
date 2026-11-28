package st.misa.nfceditor.desfire

import java.time.Clock

/**
 * Reads every application and file on the card that allows it, without knowing what any of it
 * means. When a [key] is supplied it is used to authenticate in each application before the files
 * are read, so key-protected files can be opened. A file or application that refuses to be read is
 * recorded with its error instead of aborting the dump.
 */
class CardDumper(
    private val client: DesfireClient,
    private val key: CardKey? = null,
    private val now: () -> Long = { Clock.systemUTC().millis() },
) {
    /** @throws DesfireError if the card does not answer DESFire commands at all. */
    suspend fun dump(uid: String): CardDump {
        val version = runCatching { client.getVersion() }.getOrNull()
        val apps = client.getApplicationIds().filter { it != Aid.PICC }.map { dumpApplication(it) }
        return CardDump(uid = uid, readAtEpochMillis = now(), apps = apps, version = version)
    }

    private suspend fun dumpApplication(aid: Aid): AppDump = try {
        client.selectApplication(aid)
        var authenticated: Boolean? = null
        var authError: String? = null
        if (key != null) {
            try {
                client.authenticate(key)
                authenticated = true
            } catch (e: DesfireError) {
                authenticated = false
                authError = "${key.summary} was rejected: ${e.message}"
            }
        }
        AppDump(
            aid = aid,
            files = client.getFileIds().map { readFile(it) },
            authenticated = authenticated,
            authError = authError,
        )
    } catch (e: DesfireError) {
        AppDump(aid, error = e.message)
    }

    private suspend fun readFile(id: Int): RawFile {
        val settings = try {
            client.getFileSettings(id)
        } catch (e: DesfireError) {
            null
        }
        return try {
            val data = when (settings?.type) {
                FileType.Value -> client.getValue(id).toLittleEndianBytes()
                FileType.LinearRecord, FileType.CyclicRecord -> client.readRecords(id)
                else -> client.readData(id)
            }
            RawFile(id, settings?.type, settings?.size, settings?.rawHex, data)
        } catch (e: DesfireError) {
            RawFile(id, settings?.type, settings?.size, settings?.rawHex, error = e.message)
        }
    }

    private fun Int.toLittleEndianBytes() =
        byteArrayOf(toByte(), (this shr 8).toByte(), (this shr 16).toByte(), (this shr 24).toByte())
}
