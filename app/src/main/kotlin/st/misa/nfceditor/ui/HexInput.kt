package st.misa.nfceditor.ui

import st.misa.nfceditor.desfire.hex
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Parses hex bytes with optional spaces, colons, commas, dashes and `0x` prefixes. Null when malformed. */
fun parseHexBytes(text: String): ByteArray? {
    val cleaned = text
        .replace("0x", "", ignoreCase = true)
        .filterNot { it.isWhitespace() || it == ':' || it == ',' || it == '-' }
    if (cleaned.isEmpty()) return ByteArray(0)
    if (cleaned.length % 2 != 0) return null
    if (cleaned.any { it.digitToIntOrNull(16) == null }) return null
    return ByteArray(cleaned.length / 2) { index ->
        cleaned.substring(index * 2, index * 2 + 2).toInt(16).toByte()
    }
}

/** Parses a byte offset written as `16`, `0x10`, or `10h`. Null when malformed or negative. */
fun parseOffset(text: String): Int? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return null
    val value = when {
        trimmed.startsWith("0x", ignoreCase = true) -> trimmed.substring(2).toIntOrNull(16)
        trimmed.endsWith("h", ignoreCase = true) -> trimmed.dropLast(1).toIntOrNull(16)
        else -> trimmed.toIntOrNull()
    }
    return value?.takeIf { it >= 0 }
}

/** Upper-case hex in rows of [bytesPerLine], suitable for an editable text field. */
fun ByteArray.toHexLines(bytesPerLine: Int = 16): String =
    asList().chunked(bytesPerLine).joinToString("\n") { row ->
        row.joinToString(" ") { (it.toInt() and 0xFF).hex(2) }
    }

/** `0000  05 4D 49 C5 A0 0B 53  .MI...S`, like `hexdump -C`. */
fun formatHexDump(bytes: ByteArray, bytesPerLine: Int = 8): String {
    if (bytes.isEmpty()) return "(empty)"
    val printable = 0x20..0x7E
    return bytes.asList().chunked(bytesPerLine).mapIndexed { index, row ->
        val hexPart = row.joinToString(" ") { (it.toInt() and 0xFF).hex(2) }
            .padEnd(bytesPerLine * 3 - 1)
        val text = row.joinToString("") {
            if ((it.toInt() and 0xFF) in printable) (it.toInt() and 0xFF).toChar().toString() else "."
        }
        (index * bytesPerLine).hex(4) + "  " + hexPart + "  " + text
    }.joinToString("\n")
}

fun formatReadTime(epochMillis: Long): String =
    DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.getDefault())
        .format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))
