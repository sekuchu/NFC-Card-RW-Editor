package st.misa.nfceditor.nfc

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import st.misa.nfceditor.desfire.Transceiver
import java.io.IOException

enum class NfcStatus { Ready, Disabled, Unavailable }

/**
 * The card reader of the device. How scanning starts and stops is up to the platform binding
 * (Android listens while the app is in the foreground).
 */
interface NfcReader {
    val status: StateFlow<NfcStatus>

    /** Emits once per card presented. */
    val tags: Flow<NfcTag>
}

/** A card in the field. */
interface NfcTag {
    /** Hex uid, upper case. */
    val uid: String

    /**
     * Connects, runs [block] against the card, and disconnects. Blocks the calling thread on I/O,
     * so call it from an IO dispatcher.
     */
    suspend fun <T> useTransceiver(block: suspend (Transceiver) -> T): T
}

class UnsupportedTagException : IOException("Tag does not support ISO-DEP")

/** The card moved away while it was being read or written. */
class TagLostException(message: String? = null) : IOException(message ?: "Tag was lost")
