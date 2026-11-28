package st.misa.nfceditor.desfire

class UnsupportedWriteException(message: String) : Exception(message)

class WriteVerificationException(message: String) : Exception(message)

/**
 * Writes an exact byte range to a standard or backup data file, then reads it back and compares.
 *
 * Backup files are written inside a transaction so the change becomes visible only when the whole
 * range is in. Standard files are written directly. When [key] is supplied it authenticates in the
 * application first; a file whose write key is still not the authenticated one reports DESFire's
 * permission-denied status.
 */
object CardWriter {

    suspend fun write(
        client: DesfireClient,
        aid: Aid,
        fileId: Int,
        offset: Int,
        bytes: ByteArray,
        key: CardKey? = null,
    ) {
        if (bytes.isEmpty()) throw UnsupportedWriteException("There is nothing to write.")

        client.selectApplication(aid)
        key?.let { client.authenticate(it) }
        val settings = client.getFileSettings(fileId)
        if (settings.type == null || !settings.type.isWritableData) {
            throw UnsupportedWriteException(
                "${settings.type?.label ?: "This file type"} cannot be written as raw bytes.",
            )
        }
        val size = settings.size
        if (size != null && offset + bytes.size > size) {
            throw UnsupportedWriteException(
                "The range ends at ${offset + bytes.size}, past the file's $size bytes.",
            )
        }

        if (settings.type == FileType.Backup) {
            client.startTransaction()
            try {
                client.writeData(fileId, offset, bytes)
                client.commitTransaction()
            } catch (t: Throwable) {
                runCatching { client.abortTransaction() }
                throw t
            }
        } else {
            client.writeData(fileId, offset, bytes)
        }

        val readBack = client.readData(fileId, offset, bytes.size)
        if (!readBack.contentEquals(bytes)) {
            throw WriteVerificationException(
                "The card answered, but read-back differs. " +
                    "Expected ${bytes.toHexString()}, got ${readBack.toHexString()}.",
            )
        }
    }
}
