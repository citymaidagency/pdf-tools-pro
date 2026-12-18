package com.citymaidagency.pdftoolspro

import org.junit.Assert.*
import org.junit.Test

class GuardTest {
    @Test fun fileHeaders() {
        assertEquals("pdf", validateHeader("%PDF-1.7".toByteArray()))
        assertThrows(IllegalArgumentException::class.java) { validateHeader("fake.pdf".toByteArray()) }
        assertThrows(IllegalArgumentException::class.java) { safeBase("../..") }
        assertFalse(safeBase("../বাংলা").contains('/'))
    }
    @Test fun largeSelectionsAreBounded() {
        assertEquals(10000, parsePages("1-10000", 10000).size)
        assertThrows(IllegalArgumentException::class.java) { parsePages("1-10000,1-10000", 10000) }
        assertThrows(IllegalArgumentException::class.java) { parsePages("2-1", 2) }
        assertThrows(IllegalArgumentException::class.java) { remaining(listOf(0), 1) }
        assertEquals(listOf(0,2), remaining(listOf(1,3), 4))
    }
    @Test fun compressionSavings() {
        assertEquals(25, savedPercent(400, 300))
        assertEquals(0, savedPercent(400, 410))
        assertTrue(Quality.HIGH.jpeg > Quality.SMALL.jpeg)
    }
}
