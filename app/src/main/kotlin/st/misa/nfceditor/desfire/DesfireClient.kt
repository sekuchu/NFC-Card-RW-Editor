package st.misa.nfceditor.desfire

data class FileSettings(
    val type: FileType?,
    val communication: Int,
    val accessRights: Int,
    /** Byte size for data files, record size for record files, null for value files. */
    val size: Int?,
    val rawHex: String,
)

/**
 * The DESFire commands this app uses. Every application is opened with [authenticate] when the
 * user supplied a key, then read or written in plain communication mode.
 */
interface DesfireClient {
    suspend fun getVersion(): CardVersion
    suspend fun getApplicationIds(): List<Aid>
    suspend fun selectApplication(aid: Aid)
    suspend fun getFileIds(): List<Int>
    suspend fun getFileSettings(fileId: Int): FileSettings

    /** Authenticates with [key] in the application that is currently selected. */
    suspend fun authenticate(key: CardKey)

    /** [length] of 0 reads from [offset] to the end of the file. */
    suspend fun readData(fileId: Int, offset: Int = 0, length: Int = 0): ByteArray
    suspend fun getValue(fileId: Int): Int
    suspend fun readRecords(fileId: Int, offset: Int = 0, count: Int = 0): ByteArray

    /** Writes [data] at [offset] in one or more WriteData commands. */
    suspend fun writeData(fileId: Int, offset: Int, data: ByteArray)

    suspend fun startTransaction()
    suspend fun commitTransaction()
    suspend fun abortTransaction()
}
