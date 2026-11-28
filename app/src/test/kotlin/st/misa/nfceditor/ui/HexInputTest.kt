package st.misa.nfceditor.ui

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HexInputTest {

    @Test
    fun parsesSpacedAndCompactHex() {
        assertContentEquals(byteArrayOf(0x05, 0x4D, 0x49), parseHexBytes("05 4D 49"))
        assertContentEquals(byteArrayOf(0x05, 0x4D, 0x49), parseHexBytes("054d49"))
        assertContentEquals(byteArrayOf(0x05, 0x4D), parseHexBytes("0x05,0x4D"))
        assertContentEquals(ByteArray(0), parseHexBytes("   "))
        assertNull(parseHexBytes("0G"))
        assertNull(parseHexBytes("123"))
    }

    @Test
    fun parsesDecimalAndHexOffsets() {
        assertEquals(16, parseOffset("16"))
        assertEquals(16, parseOffset("0x10"))
        assertEquals(16, parseOffset("10h"))
        assertNull(parseOffset("-1"))
        assertNull(parseOffset(""))
        assertNull(parseOffset("nope"))
    }
}
