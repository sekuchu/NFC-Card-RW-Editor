package st.misa.nfceditor.ui

import android.content.Context
import st.misa.nfceditor.desfire.KeyScheme

/** Keeps the last card key on the device so it does not have to be typed again. */
class KeyStore(context: Context) {

    private val prefs = context.getSharedPreferences("card_key", Context.MODE_PRIVATE)

    fun load(): KeyState? {
        val hex = prefs.getString(KEY_HEX, null) ?: return null
        val scheme = prefs.getString(KEY_SCHEME, null)
            ?.let { saved -> KeyScheme.entries.firstOrNull { it.name == saved } }
            ?: KeyScheme.Default
        val keyNo = prefs.getString(KEY_NUMBER, null) ?: "0"
        return KeyState(hex = hex, scheme = scheme, keyNo = keyNo, auto = false)
    }

    fun save(key: KeyState) {
        prefs.edit()
            .putString(KEY_HEX, key.hex)
            .putString(KEY_SCHEME, key.scheme.name)
            .putString(KEY_NUMBER, key.keyNo)
            .apply()
    }

    private companion object {
        const val KEY_HEX = "hex"
        const val KEY_SCHEME = "scheme"
        const val KEY_NUMBER = "number"
    }
}
