package st.misa.nfceditor

import android.app.Application
import st.misa.nfceditor.nfc.AndroidNfcReader
import st.misa.nfceditor.ui.KeyStore

class NfcEditorApplication : Application() {
    val nfcReader: AndroidNfcReader by lazy { AndroidNfcReader(this) }
    val keyStore: KeyStore by lazy { KeyStore(this) }
}
