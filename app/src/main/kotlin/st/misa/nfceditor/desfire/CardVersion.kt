package st.misa.nfceditor.desfire

/**
 * The software half of a GetVersion response. [major] is 0x00 on the original DESFire, 0x01 on
 * EV1, 0x12 on EV2 and 0x30 on EV3.
 */
data class CardVersion(
    val vendorId: Int,
    val type: Int,
    val subtype: Int,
    val major: Int,
    val minor: Int,
    val storage: Int,
    val protocol: Int,
) {
    val generation: String
        get() = when {
            major >= 0x30 -> "EV3"
            major >= 0x12 -> "EV2"
            major >= 0x01 -> "EV1"
            else -> "DESFire"
        }

    val label: String get() = "MIFARE DESFire $generation · software $major.$minor"

    /** EV2 and EV3 cards ship with AES keys; older cards ship with 3DES ones. */
    val defaultScheme: KeyScheme get() = if (major >= 0x12) KeyScheme.Aes else KeyScheme.TripleDes

    companion object {
        /** The software half of the 21-byte answer starts after the 7 hardware bytes. */
        const val SOFTWARE_OFFSET = 7

        fun fromSoftwareBytes(bytes: ByteArray, offset: Int = SOFTWARE_OFFSET): CardVersion {
            require(bytes.size >= offset + 7) { "Version response is too short: ${bytes.size} bytes" }
            return CardVersion(
                vendorId = bytes[offset].toInt() and 0xFF,
                type = bytes[offset + 1].toInt() and 0xFF,
                subtype = bytes[offset + 2].toInt() and 0xFF,
                major = bytes[offset + 3].toInt() and 0xFF,
                minor = bytes[offset + 4].toInt() and 0xFF,
                storage = bytes[offset + 5].toInt() and 0xFF,
                protocol = bytes[offset + 6].toInt() and 0xFF,
            )
        }
    }
}
