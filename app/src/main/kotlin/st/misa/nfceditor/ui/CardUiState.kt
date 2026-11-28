package st.misa.nfceditor.ui

import st.misa.nfceditor.desfire.Aid
import st.misa.nfceditor.desfire.CardDump
import st.misa.nfceditor.desfire.CardKey
import st.misa.nfceditor.desfire.FileType
import st.misa.nfceditor.desfire.KeyScheme
import st.misa.nfceditor.nfc.NfcStatus

enum class AppTab { Home, Read, Write, About }

data class FileKey(val aid: Aid, val fileId: Int)

/** The key as it sits in the panel: raw text until it is checked against the chosen cipher. */
data class KeyState(
    val hex: String = KeyScheme.defaultHex(),
    val scheme: KeyScheme = KeyScheme.Default,
    val keyNo: String = "0",
    /** True until the user edits anything, so the detected card type can pick the default. */
    val auto: Boolean = true,
) {
    fun plan(): Result<CardKey> {
        val bytes = parseHexBytes(hex) ?: return Result.failure(
            IllegalArgumentException("The key must be hexadecimal, for example 00 11 22."),
        )
        val number = parseOffset(keyNo) ?: return Result.failure(
            IllegalArgumentException("Key number must be a number between 0 and 13."),
        )
        if (number !in 0..13) return Result.failure(
            IllegalArgumentException("Key number must be between 0 and 13."),
        )
        if (bytes.size !in scheme.allowedLengths) return Result.failure(
            IllegalArgumentException(
                "A ${scheme.shortLabel} key is ${scheme.allowedLengths.joinToString(" or ")} bytes; " +
                    "this one is ${bytes.size}.",
            ),
        )
        return Result.success(CardKey(scheme, number, bytes))
    }
}

data class EditorState(
    val key: FileKey,
    val fileType: FileType?,
    val size: Int,
    val offset: String = "0",
    val hex: String,
    val originalHex: String,
    val error: String? = null,
) {
    val writable: Boolean get() = fileType?.isWritableData == true
}

data class PendingWrite(
    val uid: String,
    val aid: Aid,
    val fileId: Int,
    val offset: Int,
    val bytes: ByteArray,
    val key: CardKey? = null,
)

data class Notice(val text: String, val isError: Boolean)

data class CardUiState(
    val nfcStatus: NfcStatus = NfcStatus.Disabled,
    val dump: CardDump? = null,
    val tab: AppTab = AppTab.Home,
    val editor: EditorState? = null,
    val key: KeyState = KeyState(),
    val pending: PendingWrite? = null,
    val busy: String? = null,
    val notice: Notice? = null,
    val showConfirm: Boolean = false,
)

/** What the editor would write, or the reason it cannot. */
data class WritePlan(val offset: Int, val bytes: ByteArray)

fun EditorState.planWrite(): Result<WritePlan> {
    val offset = parseOffset(offset) ?: return Result.failure(
        IllegalArgumentException("Offset must be a number such as 0 or 0x10."),
    )
    val bytes = parseHexBytes(hex) ?: return Result.failure(
        IllegalArgumentException("Bytes must be hexadecimal, for example 0A FF 10."),
    )
    if (bytes.isEmpty()) return Result.failure(IllegalArgumentException("Enter at least one byte."))
    if (offset + bytes.size > size) return Result.failure(
        IllegalArgumentException(
            "That range ends at ${offset + bytes.size}, past the file's $size bytes.",
        ),
    )
    return Result.success(WritePlan(offset, bytes))
}
