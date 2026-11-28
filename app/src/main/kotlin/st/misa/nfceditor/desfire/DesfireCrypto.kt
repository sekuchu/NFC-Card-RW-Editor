package st.misa.nfceditor.desfire

import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * The block ciphers behind the DESFire authentication handshakes: AES-128 or DES/3DES in CBC mode
 * without padding, which is what the card uses. The IV carries over from one frame of a handshake
 * to the next, so callers pass the previous ciphertext block in.
 */
object DesfireCrypto {

    fun aesCbcEncrypt(key: ByteArray, iv: ByteArray, data: ByteArray): ByteArray =
        cbc("AES", 16, key, iv, data, Cipher.ENCRYPT_MODE)

    fun aesCbcDecrypt(key: ByteArray, iv: ByteArray, data: ByteArray): ByteArray =
        cbc("AES", 16, key, iv, data, Cipher.DECRYPT_MODE)

    /** DES for an 8-byte key, 2K3DES for 16, 3K3DES for 24; all run through 3DES. */
    fun desCbcEncrypt(key: ByteArray, iv: ByteArray, data: ByteArray): ByteArray =
        cbc("DESede", 8, expandDesKey(key), iv, data, Cipher.ENCRYPT_MODE)

    fun desCbcDecrypt(key: ByteArray, iv: ByteArray, data: ByteArray): ByteArray =
        cbc("DESede", 8, expandDesKey(key), iv, data, Cipher.DECRYPT_MODE)

    fun encrypt(scheme: KeyScheme, key: ByteArray, iv: ByteArray, data: ByteArray): ByteArray =
        when (scheme) {
            KeyScheme.Aes -> aesCbcEncrypt(key, iv, data)
            KeyScheme.TripleDes -> desCbcEncrypt(key, iv, data)
        }

    fun decrypt(scheme: KeyScheme, key: ByteArray, iv: ByteArray, data: ByteArray): ByteArray =
        when (scheme) {
            KeyScheme.Aes -> aesCbcDecrypt(key, iv, data)
            KeyScheme.TripleDes -> desCbcDecrypt(key, iv, data)
        }

    /** DESFire rotates a random number left by one byte between the two handshake frames. */
    fun rotateLeft(bytes: ByteArray): ByteArray =
        if (bytes.isEmpty()) bytes else bytes.copyOfRange(1, bytes.size) + bytes[0]

    private fun expandDesKey(key: ByteArray): ByteArray = when (key.size) {
        8 -> key + key + key
        16 -> key + key.copyOfRange(0, 8)
        else -> key
    }

    private fun cbc(
        algorithm: String,
        blockSize: Int,
        key: ByteArray,
        iv: ByteArray,
        data: ByteArray,
        mode: Int,
    ): ByteArray {
        require(iv.size == blockSize) { "IV must be $blockSize bytes" }
        require(data.size % blockSize == 0) { "Data must be whole blocks of $blockSize bytes" }
        val cipher = Cipher.getInstance("$algorithm/CBC/NoPadding")
        cipher.init(mode, SecretKeySpec(key, algorithm), IvParameterSpec(iv))
        return cipher.doFinal(data)
    }
}
