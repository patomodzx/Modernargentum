package com.argentum.tuner

import org.junit.Assert.*
import org.junit.Test
import java.io.BufferedReader
import java.io.IOException
import java.io.StringReader

class AdbResultTest {
    private fun closingReader(vararg lines: String) = object : BufferedReader(StringReader("")) {
        var index = 0
        override fun readLine(): String = if (index < lines.size) lines[index++] else throw IOException("Stream closed")
    }
    @Test fun closeAfterAcknowledgmentIsValid() {
        val result = AdbResult.read(closingReader("running rev=45 enabled=1", "__rc=0"))
        assertTrue(result.ok)
        assertEquals("running rev=45 enabled=1", result.out)
    }
    @Test fun prematureClosureIsAnError() {
        val result = AdbResult.read(closingReader("parcial"))
        assertFalse(result.ok); assertTrue(result.out.contains("sin confirmación"))
        assertFalse(AdbResult.read(BufferedReader(StringReader(""))).ok)
    }
    @Test fun unsuccessfulExitRetainsTheReason() {
        val result = AdbResult.read(closingReader("sin permiso__rc=3"))
        assertFalse(result.ok); assertEquals("sin permiso", result.out)
    }
}
