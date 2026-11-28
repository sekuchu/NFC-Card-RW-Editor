package st.misa.nfceditor.nfc

import android.app.Activity
import android.content.Context
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.os.Bundle
import android.util.Log
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import st.misa.nfceditor.desfire.Transceiver
import java.io.IOException

/**
 * Android's reader mode only works while an activity is in the foreground, so the activity calls
 * [enable] from `onResume` and [disable] from `onPause`.
 */
class AndroidNfcReader(context: Context) : NfcReader {
    private val adapter: NfcAdapter? = NfcAdapter.getDefaultAdapter(context)

    private val _status = MutableStateFlow(currentStatus())
    override val status: StateFlow<NfcStatus> = _status.asStateFlow()

    private val _tags = MutableSharedFlow<NfcTag>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    override val tags: Flow<NfcTag> = _tags.asSharedFlow()

    /** Shared by every tag: one conversation with a card at a time. */
    private val ioLock = Mutex()

    fun enable(activity: Activity) {
        _status.value = currentStatus()
        val options = Bundle().apply {
            putInt(NfcAdapter.EXTRA_READER_PRESENCE_CHECK_DELAY, PRESENCE_CHECK_MS)
        }
        adapter?.enableReaderMode(
            activity,
            { tag -> _tags.tryEmit(IsoDepTag(tag, ioLock)) },
            NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK,
            options,
        )
    }

    fun disable(activity: Activity) {
        adapter?.disableReaderMode(activity)
    }

    private fun currentStatus(): NfcStatus = when {
        adapter == null -> NfcStatus.Unavailable
        !adapter.isEnabled -> NfcStatus.Disabled
        else -> NfcStatus.Ready
    }

    private companion object {
        const val PRESENCE_CHECK_MS = 250
    }
}

private class IsoDepTag(private val tag: Tag, private val lock: Mutex) : NfcTag {
    override val uid: String = tag.id.joinToString("") { (it.toInt() and 0xFF).toString(16).uppercase().padStart(2, '0') }

    override suspend fun <T> useTransceiver(block: suspend (Transceiver) -> T): T =
        withIsoDep(lock, open = { IsoDep.get(tag)?.let(::PlatformIsoDep) }, block)
}

private class PlatformIsoDep(private val isoDep: IsoDep) : IsoDepLink {
    override fun connect() = isoDep.connect()
    override fun setTimeout(millis: Int) {
        isoDep.timeout = millis
    }

    override fun transceive(apdu: ByteArray): ByteArray = isoDep.transceive(apdu)
    override fun close() = isoDep.close()
}

/** The part of `android.nfc.tech.IsoDep` this reader uses. */
private interface IsoDepLink {
    fun connect()
    fun setTimeout(millis: Int)
    fun transceive(apdu: ByteArray): ByteArray
    fun close()
}

private const val TIMEOUT_MS = 5_000

/** Text of the exception `BasicTagTechnology.connect()` throws when its `Tag` still counts as connected. */
private const val ALREADY_CONNECTED = "Only one TagTechnology can be connected at a time"

private const val LOG_TAG = "NfcEditor"

/**
 * Connects, runs [block], and always closes. [lock] makes sure only one read or write talks to the
 * card at a time, because Android allows a single connection per `Tag`.
 */
private suspend fun <T> withIsoDep(
    lock: Mutex,
    open: () -> IsoDepLink?,
    block: suspend (Transceiver) -> T,
): T = lock.withLock {
    val link = open() ?: throw UnsupportedTagException()
    connect(link)
    try {
        link.setTimeout(TIMEOUT_MS)
        block { apdu -> translatingNfcErrors { link.transceive(apdu) } }
    } finally {
        runCatching { link.close() }
    }
}

private fun connect(link: IsoDepLink) {
    try {
        translatingNfcErrors { link.connect() }
    } catch (e: IOException) {
        if (e.message?.startsWith(ALREADY_CONNECTED) != true) throw e
        Log.w(LOG_TAG, "Tag was still marked connected; using the existing connection")
    }
}

private inline fun <T> translatingNfcErrors(action: () -> T): T = try {
    action()
} catch (e: android.nfc.TagLostException) {
    throw TagLostException(e.message)
} catch (e: SecurityException) {
    throw TagLostException(e.message)
} catch (e: IllegalStateException) {
    throw IOException(e.message)
}
