package st.misa.nfceditor.desfire

/** The key ciphers a DESFire card can be set up with. */
enum class KeyScheme(
    val label: String,
    val shortLabel: String,
    val allowedLengths: List<Int>,
    val blockSize: Int,
) {
    Aes("AES (EV1, EV2, EV3)", "AES", listOf(16), 16),
    TripleDes("DES / 3DES (EV1 and older)", "3DES", listOf(8, 16, 24), 8),
    ;

    val defaultLength: Int get() = 16

    companion object {
        val Default = Aes

        /** The factory default key of a blank card: 16 zero bytes, valid for either cipher. */
        fun defaultHex(): String = List(16) { "00" }.joinToString(" ")
    }
}

/** A card key exactly as the user entered it: cipher, key slot and bytes. */
data class CardKey(val scheme: KeyScheme, val keyNo: Int, val bytes: ByteArray) {
    init {
        require(keyNo in 0..13) { "Key number must be between 0 and 13" }
        require(bytes.size in scheme.allowedLengths) {
            "A ${scheme.shortLabel} key is ${scheme.allowedLengths.joinToString(" or ")} bytes"
        }
    }

    val summary: String get() = "${scheme.shortLabel} key $keyNo"
}
