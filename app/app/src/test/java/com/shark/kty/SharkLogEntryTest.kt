package com.shark.kty

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SharkLogEntryTest {
    @Test
    fun formatIncomingLine_handlesEvAndPlainLines() {
        val (okText, okFail) = SharkLogEntry.formatIncomingLine(
            "EV|phase=p1|step=spray|status=ok|ms=14|detail=done",
        )
        assertEquals("[+] p1/spray 14ms done", okText)
        assertFalse(okFail)

        val (failText, failFlag) = SharkLogEntry.formatIncomingLine(
            "EV|phase=p2|step=race|status=fail|detail=timeout",
        )
        assertEquals("[-] p2/race timeout", failText)
        assertTrue(failFlag)

        val (plainText, plainFail) = SharkLogEntry.formatIncomingLine("hello world")
        assertEquals("hello world", plainText)
        assertFalse(plainFail)
    }

    @Test
    fun parse_extractsTagsAndProcessMetadata() {
        val ok = SharkLogEntry.parse("12:34:56  [+] verify uid=0 pid=1234 comm=ksud")
        assertEquals("12:34:56", ok.time)
        assertEquals(SharkLogStatus.SUCCESS, ok.status)
        assertEquals("verify", ok.title)
        assertEquals("0", ok.uid)
        assertEquals("1234", ok.pid)
        assertEquals("ksud", ok.process)
        assertEquals("uid=0 pid=1234 comm=ksud", ok.detail)

        val err = SharkLogEntry.parse("12:34:57  [-] error failed")
        assertEquals(SharkLogStatus.FAIL, err.status)
        assertEquals("error", err.title)
        assertEquals("failed", err.detail)

        val warn = SharkLogEntry.parse("12:34:58  [!] warn msg")
        assertEquals(SharkLogStatus.WARN, warn.status)
        assertEquals("warn", warn.title)
        assertEquals("msg", warn.detail)
    }

    @Test
    fun parse_handlesPlainAndShortLinesSafely() {
        val plain = SharkLogEntry.parse("01:02:03  plain info line")
        assertEquals("01:02:03", plain.time)
        assertEquals(SharkLogStatus.INFO, plain.status)
        assertEquals("plain info line", plain.title)
        assertNull(plain.process)
        assertNull(plain.uid)
        assertNull(plain.pid)
        assertEquals("", plain.detail)

        val short = SharkLogEntry.parse("hi")
        assertEquals("", short.time)
        assertEquals("hi", short.title)
        assertEquals(SharkLogStatus.INFO, short.status)
    }
}
