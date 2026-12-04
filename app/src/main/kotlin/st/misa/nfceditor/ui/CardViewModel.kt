package st.misa.nfceditor.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import st.misa.nfceditor.desfire.AppDump
import st.misa.nfceditor.desfire.CardDumper
import st.misa.nfceditor.desfire.CardDump
import st.misa.nfceditor.desfire.CardWriter
import st.misa.nfceditor.desfire.DesfireError
import st.misa.nfceditor.desfire.IsoDesfireClient
import st.misa.nfceditor.desfire.KeyScheme
import st.misa.nfceditor.desfire.RawFile
import st.misa.nfceditor.desfire.UnsupportedWriteException
import st.misa.nfceditor.desfire.WriteVerificationException
import st.misa.nfceditor.desfire.toHexString
import st.misa.nfceditor.nfc.NfcReader
import st.misa.nfceditor.nfc.NfcTag
import st.misa.nfceditor.nfc.TagLostException
import st.misa.nfceditor.nfc.UnsupportedTagException

class CardViewModel(
    private val reader: NfcReader,
    private val keyStore: KeyStore,
) : ViewModel() {

    private val _state = MutableStateFlow(
        CardUiState(
            nfcStatus = reader.status.value,
            key = keyStore.load() ?: KeyState(),
        ),
    )
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            reader.status.collect { status -> _state.update { it.copy(nfcStatus = status) } }
        }
        viewModelScope.launch {
            reader.tags.collect { tag -> handleTag(tag) }
        }
    }

    fun selectTab(tab: AppTab) {
        _state.update { it.copy(tab = tab) }
    }

    fun selectFile(app: AppDump, file: RawFile) {
        val data = file.data
        if (data == null) {
            _state.update {
                it.copy(notice = Notice("File 0x${file.id.toString(16).uppercase().padStart(2, '0')} has no readable data.", true))
            }
            return
        }
        val hex = data.toHexLines()
        _state.update {
            it.copy(
                tab = AppTab.Write,
                editor = EditorState(
                    key = FileKey(app.aid, file.id),
                    fileType = file.type,
                    size = data.size,
                    offset = "0",
                    hex = hex,
                    originalHex = hex,
                ),
                notice = null,
            )
        }
    }

    fun updateOffset(value: String) {
        _state.update { state ->
            state.copy(editor = state.editor?.copy(offset = value, error = null))
        }
    }

    fun updateHex(value: String) {
        _state.update { state ->
            state.copy(editor = state.editor?.copy(hex = value, error = null))
        }
    }

    fun useWholeFile() {
        _state.update { state ->
            val editor = state.editor ?: return@update state
            state.copy(editor = editor.copy(offset = "0", hex = editor.originalHex, error = null))
        }
    }

    fun updateKeyHex(value: String) {
        _state.update { it.copy(key = it.key.copy(hex = value, auto = false)) }
        rememberKey()
    }

    fun updateKeyScheme(scheme: KeyScheme) {
        _state.update { it.copy(key = it.key.copy(scheme = scheme, auto = false)) }
        rememberKey()
    }

    fun updateKeyNumber(value: String) {
        _state.update { it.copy(key = it.key.copy(keyNo = value, auto = false)) }
        rememberKey()
    }

    fun useDefaultKey() {
        _state.update {
            it.copy(key = it.key.copy(hex = KeyScheme.defaultHex(), keyNo = "0", auto = true))
        }
        rememberKey()
    }

    /** The key survives app restarts, so it is only entered once. */
    private fun rememberKey() {
        keyStore.save(_state.value.key)
    }

    fun requestWrite() {
        val editor = _state.value.editor ?: return
        if (!editor.writable) return
        val plan = editor.planWrite().getOrElse { error ->
            _state.update {
                it.copy(editor = editor.copy(error = error.message))
            }
            return
        }
        _state.update {
            it.copy(showConfirm = true, editor = editor.copy(error = null))
        }
    }

    fun dismissConfirm() {
        _state.update { it.copy(showConfirm = false) }
    }

    fun confirmWrite() {
        val editor = _state.value.editor ?: return
        val dump = _state.value.dump ?: return
        if (!editor.writable) return
        val plan = editor.planWrite().getOrElse { error ->
            _state.update { it.copy(showConfirm = false, editor = editor.copy(error = error.message)) }
            return
        }
        _state.update {
            it.copy(
                showConfirm = false,
                pending = PendingWrite(
                    uid = dump.uid,
                    aid = editor.key.aid,
                    fileId = editor.key.fileId,
                    offset = plan.offset,
                    bytes = plan.bytes,
                    key = it.key.plan().getOrNull(),
                ),
                tab = AppTab.Read,
                notice = null,
            )
        }
    }

    fun cancelPending() {
        _state.update { it.copy(pending = null) }
    }

    fun dismissNotice() {
        _state.update { it.copy(notice = null) }
    }

    private suspend fun handleTag(tag: NfcTag) {
        val current = _state.value
        val requested = current.pending
        val differentCard = requested != null && requested.uid != tag.uid
        val pending: PendingWrite? = if (differentCard) null else requested
        val keyPlan = current.key.plan()
        val cardKey = pending?.key ?: keyPlan.getOrNull()
        val keyProblem = if (pending == null && cardKey == null) {
            keyPlan.exceptionOrNull()?.message
        } else {
            null
        }

        _state.update {
            it.copy(
                busy = if (pending != null) "Writing to card…" else "Reading card…",
                notice = null,
                pending = if (differentCard) null else it.pending,
            )
        }

        var wrote = false
        var dump: CardDump? = null
        var failure: Throwable? = null

        withContext(Dispatchers.IO) {
            try {
                tag.useTransceiver { transceiver ->
                    val client = IsoDesfireClient(transceiver)
                    if (pending != null) {
                        CardWriter.write(
                            client,
                            pending.aid,
                            pending.fileId,
                            pending.offset,
                            pending.bytes,
                            cardKey,
                        )
                        wrote = true
                    }
                    dump = CardDumper(client, key = cardKey).dump(tag.uid)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failure = e
            }
        }

        val newDump = dump
        val error = failure

        _state.update { state ->
            var next = state.copy(busy = null, pending = null)

            if (newDump != null) {
                next = next.copy(dump = newDump)
                val detected = newDump.version?.defaultScheme
                if (next.key.auto && detected != null && detected != next.key.scheme) {
                    next = next.copy(key = next.key.copy(scheme = detected))
                }
                if (wrote && requested != null) {
                    next = next.copy(
                        editor = refreshedEditor(newDump, requested.aid, requested.fileId)
                            ?: next.editor,
                        notice = Notice(
                            "Wrote ${requested.bytes.size} bytes at 0x${requested.offset.toString(16).uppercase()} " +
                                "and verified them.",
                            false,
                        ),
                    )
                }
            }

            when {
                differentCard -> next.copy(
                    notice = Notice(
                        "A different card was presented, so the pending write was cancelled.",
                        true,
                    ),
                )
                error != null && wrote -> next.copy(
                    notice = Notice(
                        "The bytes were written, but reading the card afterwards failed: ${describe(error)}",
                        true,
                    ),
                )
                error != null -> next.copy(
                    notice = Notice(
                        if (requested != null) "Write failed: ${describe(error)}" else "Read failed: ${describe(error)}",
                        true,
                    ),
                )
                newDump == null -> next.copy(
                    notice = Notice("The card did not return any data.", true),
                )
                keyProblem != null -> next.copy(
                    notice = Notice("Reading without a key: $keyProblem", true),
                )
                else -> next
            }
        }
    }

    private fun refreshedEditor(dump: CardDump, aid: st.misa.nfceditor.desfire.Aid, fileId: Int): EditorState? {
        val app = dump.apps.firstOrNull { it.aid == aid } ?: return null
        val file = app.file(fileId) ?: return null
        val data = file.data ?: return null
        val hex = data.toHexLines()
        return EditorState(
            key = FileKey(aid, fileId),
            fileType = file.type,
            size = data.size,
            offset = "0",
            hex = hex,
            originalHex = hex,
        )
    }

    private fun describe(error: Throwable): String = when (error) {
        is DesfireError.AuthenticationRequired -> "the card rejected the key. Check the key bytes, the key number and whether it is AES or 3DES."
        is DesfireError.AuthenticationFailed -> error.message ?: "the card rejected the key."
        is DesfireError.PermissionDenied -> "the card refused it (permission denied). This file's write key is not the one in use."
        is DesfireError.ApplicationNotFound -> "that application is not on this card."
        is DesfireError.FileNotFound -> "that file is not on this card."
        is DesfireError.Status -> "the card returned status 0x${error.code.toString(16).uppercase()}."
        is UnsupportedWriteException -> error.message ?: "this file cannot be written."
        is WriteVerificationException -> "the write was not stored correctly."
        is TagLostException -> "the card left the field. Hold it still and try again."
        is UnsupportedTagException -> "this tag does not speak ISO-DEP."
        else -> error.message ?: error::class.simpleName ?: "unknown error"
    }
}
