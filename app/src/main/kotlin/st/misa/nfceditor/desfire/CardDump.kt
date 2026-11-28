package st.misa.nfceditor.desfire

enum class FileType(val code: Int, val label: String) {
    Standard(0, "Standard data"),
    Backup(1, "Backup data"),
    Value(2, "Value"),
    LinearRecord(3, "Linear record"),
    CyclicRecord(4, "Cyclic record"),
    TransactionMac(5, "Transaction MAC"),
    ;

    val isWritableData: Boolean get() = this == Standard || this == Backup

    companion object {
        fun fromCode(code: Int): FileType? = entries.firstOrNull { it.code == code }
    }
}

/** Everything that could be read from a card in one tap, with no interpretation of the bytes. */
data class CardDump(
    val uid: String,
    val readAtEpochMillis: Long,
    val apps: List<AppDump>,
    val version: CardVersion? = null,
) {
    fun app(aid: Aid): AppDump? = apps.firstOrNull { it.aid == aid }
}

data class AppDump(
    val aid: Aid,
    val files: List<RawFile> = emptyList(),
    val error: String? = null,
    /** Null when no key was supplied; true when the card accepted it. */
    val authenticated: Boolean? = null,
    val authError: String? = null,
) {
    fun file(id: Int): RawFile? = files.firstOrNull { it.id == id }
}

data class RawFile(
    val id: Int,
    val type: FileType? = null,
    val size: Int? = null,
    val settingsHex: String? = null,
    val data: ByteArray? = null,
    val error: String? = null,
)
