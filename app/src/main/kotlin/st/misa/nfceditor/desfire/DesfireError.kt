package st.misa.nfceditor.desfire

/** A DESFire status code other than OK, or a response that is not DESFire at all. */
sealed class DesfireError(message: String) : Exception(message) {
    class PermissionDenied : DesfireError("Permission denied (0x9D)")
    class FileNotFound : DesfireError("File not found (0xF0)")
    class ApplicationNotFound : DesfireError("Application not found (0xA0)")
    class AuthenticationRequired : DesfireError("The card refused the key (0xAE)")
    class AuthenticationFailed(detail: String) : DesfireError("Authentication failed: $detail")
    class Status(val code: Int) : DesfireError("DESFire status 0x" + code.hex(2))
    class Malformed(detail: String) : DesfireError("Not a DESFire response: $detail")

    companion object {
        fun fromStatus(code: Int): DesfireError = when (code) {
            0x9D -> PermissionDenied()
            0xF0 -> FileNotFound()
            0xA0 -> ApplicationNotFound()
            0xAE -> AuthenticationRequired()
            else -> Status(code)
        }
    }
}

fun Int.hex(width: Int): String = toString(16).uppercase().padStart(width, '0')

fun ByteArray.toHexString(): String = joinToString(" ") { (it.toInt() and 0xFF).hex(2) }
