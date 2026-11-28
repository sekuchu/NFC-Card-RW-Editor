package st.misa.nfceditor

import android.app.Application
import st.misa.nfceditor.nfc.AndroidNfcReader

class NfcEditorApplication : Application() {
    val nfcReader: AndroidNfcReader by lazy { AndroidNfcReader(this) }
}
