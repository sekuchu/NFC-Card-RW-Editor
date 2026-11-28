package st.misa.nfceditor.desfire

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CardWriterTest {

    private val aid = Aid(0x00000D)

    @Test
    fun writesTheWholeRangeAtTheGivenOffsetThenVerifies() = runBlocking {
        val fake = FakeClient(FileType.Standard, size = 100)
        val bytes = ByteArray(100) { (it + 1).toByte() }

        CardWriter.write(fake, aid, fileId = 2, offset = 0, bytes = bytes)

        assertEquals(listOf("write:0:100"), fake.writes)
        assertContentEquals(bytes, fake.content)
        assertEquals(null, fake.transaction)
    }

    @Test
    fun writesBackupFilesInsideOneCommittedTransaction() = runBlocking {
        val fake = FakeClient(FileType.Backup, size = 6)
        val bytes = byteArrayOf(1, 2, 3, 4, 5, 6)

        CardWriter.write(fake, aid, fileId = 4, offset = 0, bytes = bytes)

        assertEquals(listOf("start", "write:0:6", "commit"), fake.calls)
        assertContentEquals(bytes, fake.content)
    }

    @Test
    fun abortsTransactionWhenAWriteFails() = runBlocking {
        val fake = FakeClient(FileType.Backup, size = 6, refuseWrites = true)

        assertFailsWith<DesfireError.PermissionDenied> {
            CardWriter.write(fake, aid, fileId = 4, offset = 0, bytes = byteArrayOf(1, 2))
        }

        assertEquals(listOf("start", "write:0:2", "abort"), fake.calls)
    }

    @Test
    fun reportsVerificationFailureWhenReadBackDiffers(): Unit = runBlocking {
        val fake = FakeClient(FileType.Standard, size = 6, corruptReadBack = true)

        assertFailsWith<WriteVerificationException> {
            CardWriter.write(fake, aid, fileId = 2, offset = 0, bytes = byteArrayOf(1, 2, 3))
        }
    }

    @Test
    fun refusesValueFiles() = runBlocking {
        val fake = FakeClient(FileType.Value, size = null)

        assertFailsWith<UnsupportedWriteException> {
            CardWriter.write(fake, aid, fileId = 3, offset = 0, bytes = byteArrayOf(1))
        }

        assertTrue(fake.writes.isEmpty())
    }

    @Test
    fun authenticatesBeforeWritingWhenAKeyIsGiven() = runBlocking {
        val fake = FakeClient(FileType.Standard, size = 4)

        CardWriter.write(
            fake,
            aid,
            fileId = 2,
            offset = 0,
            bytes = byteArrayOf(1, 2),
            key = CardKey(KeyScheme.Aes, keyNo = 3, bytes = ByteArray(16)),
        )

        assertEquals(listOf("auth:3", "write:0:2"), fake.calls)
    }

    @Test
    fun refusesRangesPastTheFileEnd(): Unit = runBlocking {
        val fake = FakeClient(FileType.Standard, size = 4)

        assertFailsWith<UnsupportedWriteException> {
            CardWriter.write(fake, aid, fileId = 2, offset = 2, bytes = byteArrayOf(1, 2, 3))
        }
    }
}

private class FakeClient(
    private val type: FileType,
    private val size: Int?,
    private val refuseWrites: Boolean = false,
    private val corruptReadBack: Boolean = false,
) : DesfireClient {

    var content: ByteArray = ByteArray(size ?: 0)
    val writes = mutableListOf<String>()
    val calls = mutableListOf<String>()
    var transaction: String? = null

    override suspend fun getVersion(): CardVersion = CardVersion(
        vendorId = 0x04,
        type = 0x01,
        subtype = 0x01,
        major = 0x12,
        minor = 0x00,
        storage = 0x1A,
        protocol = 0x05,
    )

    override suspend fun getApplicationIds(): List<Aid> = listOf(Aid(0x00000D))

    override suspend fun selectApplication(aid: Aid) = Unit

    override suspend fun authenticate(key: CardKey) {
        calls += "auth:${key.keyNo}"
    }

    override suspend fun getFileIds(): List<Int> = listOf(2)

    override suspend fun getFileSettings(fileId: Int): FileSettings =
        FileSettings(type, communication = 0, accessRights = 0, size = size, rawHex = "")

    override suspend fun readData(fileId: Int, offset: Int, length: Int): ByteArray {
        val end = if (length == 0) content.size else offset + length
        val slice = content.copyOfRange(offset, end)
        return if (corruptReadBack && slice.isNotEmpty()) {
            slice.copyOf().also { it[it.lastIndex] = (it.last() + 1).toByte() }
        } else {
            slice
        }
    }

    override suspend fun getValue(fileId: Int): Int = 0

    override suspend fun readRecords(fileId: Int, offset: Int, count: Int): ByteArray = ByteArray(0)

    override suspend fun writeData(fileId: Int, offset: Int, data: ByteArray) {
        writes += "write:$offset:${data.size}"
        calls += "write:$offset:${data.size}"
        if (refuseWrites) throw DesfireError.PermissionDenied()
        data.copyInto(content, offset)
    }

    override suspend fun startTransaction() {
        transaction = "open"
        calls += "start"
    }

    override suspend fun commitTransaction() {
        transaction = null
        calls += "commit"
    }

    override suspend fun abortTransaction() {
        transaction = null
        calls += "abort"
    }
}
