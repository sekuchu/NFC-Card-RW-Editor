package st.misa.nfceditor.desfire

/** The hardware seam: sends one ISO 7816 APDU and returns the raw response including SW1 SW2. */
fun interface Transceiver {
    suspend fun transceive(apdu: ByteArray): ByteArray
}
