package st.misa.nfceditor.ui

import st.misa.nfceditor.desfire.hex

/**
 * Turns raw card bytes into the text they hold. Valid UTF-8 is used as-is; anything else is shown
 * as printable ASCII with a middle dot for every byte that has no readable character, so a binary
 * file still lines up byte for byte.
 */
fun ByteArray.decodeText(): String {
    val utf8 = toString(Charsets.UTF_8)
    if (!utf8.contains('\uFFFD')) return utf8
    return buildString(size) {
        for (byte in this@decodeText) {
            val value = byte.toInt() and 0xFF
            append(
                when {
                    value == 0x09 -> '\t'
                    value == 0x0A -> '\n'
                    value == 0x0D -> '\r'
                    value in 0x20..0x7E -> value.toChar()
                    else -> '·'
                },
            )
        }
    }
}

/** True when enough of the bytes are readable to make a text preview useful. */
fun ByteArray.looksLikeText(): Boolean {
    if (isEmpty()) return false
    val printable = count { byte ->
        val value = byte.toInt() and 0xFF
        value == 0x09 || value == 0x0A || value == 0x0D || value in 0x20..0x7E
    }
    return printable * 100 / size >= 85
}

/** One-line, length-limited preview of the bytes as text, for list rows. */
fun ByteArray.textPreview(limit: Int = 48): String {
    val single = decodeText().replace('\n', ' ').replace('\r', ' ').replace('\t', ' ').trim()
    val collapsed = single.replace(Regex(" {2,}"), " ")
    return if (collapsed.length > limit) collapsed.take(limit) + "…" else collapsed
}

/** Encodes typed text as the spaced upper-case hex that goes on the card. */
fun String.encodeTextToHex(): String =
    toByteArray(Charsets.UTF_8).joinToString(" ") { (it.toInt() and 0xFF).hex(2) }
