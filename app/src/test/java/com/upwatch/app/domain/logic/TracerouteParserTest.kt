package com.upwatch.app.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes parser output ping untuk traceroute per TTL (PRD §13.2 & §16). */
class TracerouteParserTest {

    @Test
    fun `parses destination reply with RTT from iputils style output`() {
        val output = """
            PING 8.8.8.8 (8.8.8.8) 56(84) bytes of data.
            64 bytes from 8.8.8.8: icmp_seq=1 ttl=118 time=15.2 ms

            --- 8.8.8.8 ping statistics ---
            1 packets transmitted, 1 received, 0% packet loss, time 0ms
        """.trimIndent()
        val targetIp = TracerouteParser.parseTargetIp(output)
        assertEquals("8.8.8.8", targetIp)
        val reply = TracerouteParser.parseReply(output, targetIp)
        assertNotNull(reply)
        assertEquals("8.8.8.8", reply!!.address)
        assertEquals(15.2, reply.rttMs!!, 0.001)
        assertTrue(reply.reachedTarget)
        assertFalse(reply.timedOut)
        assertTrue(TracerouteParser.looksLikePingOutput(output))
    }

    @Test
    fun `parses TTL exceeded from intermediate router`() {
        val output = """
            PING api.example.com (104.21.48.112) 56(84) bytes of data.
            From 192.168.1.1: icmp_seq=1 Time to live exceeded
        """.trimIndent()
        val targetIp = TracerouteParser.parseTargetIp(output)
        assertEquals("104.21.48.112", targetIp)
        val reply = TracerouteParser.parseReply(output, targetIp)!!
        assertEquals("192.168.1.1", reply.address)
        assertNull(reply.rttMs)
        assertFalse(reply.reachedTarget)
        assertFalse(reply.timedOut)
        assertEquals("Time to live exceeded", reply.note)
    }

    @Test
    fun `parses unreachable without trailing colon after address`() {
        val output = """
            PING 10.0.0.5 (10.0.0.5) 56(84) bytes of data.
            From 10.0.0.1 icmp_seq=1 Destination Host Unreachable
        """.trimIndent()
        val reply = TracerouteParser.parseReply(output)!!
        assertEquals("10.0.0.1", reply.address)
        assertEquals("Destination Host Unreachable", reply.note)
    }

    @Test
    fun `hop without reply is timeout`() {
        val output = """
            PING 10.255.255.1 (10.255.255.1) 56(84) bytes of data.

            --- 10.255.255.1 ping statistics ---
            1 packets transmitted, 0 received, 100% packet loss, time 0ms
        """.trimIndent()
        val reply = TracerouteParser.parseReply(output)!!
        assertTrue(reply.timedOut)
        assertNull(reply.address)
        assertNull(reply.rttMs)
        assertFalse(reply.reachedTarget)
        assertTrue(TracerouteParser.looksLikePingOutput(output))
    }

    @Test
    fun `parses toybox style time under 1ms and toybox From line`() {
        val lanReply = """
            PING 192.168.1.1 (192.168.1.1) 56(84) bytes of data.
            64 bytes from 192.168.1.1: icmp_seq=1 ttl=64 time<1 ms
        """.trimIndent()
        val reply = TracerouteParser.parseReply(lanReply)!!
        assertEquals("192.168.1.1", reply.address)
        assertEquals(1.0, reply.rttMs!!, 0.001)
        assertTrue(reply.reachedTarget)

        val toyboxTtl = "From 10.0.0.1 icmp_seq=1 Time to live exceeded"
        assertEquals("10.0.0.1", TracerouteParser.parseReply(toyboxTtl)!!.address)
    }

    @Test
    fun `parses IPv6 reply and target address`() {
        val output = """
            PING 2606:4700:4700::1111(2606:4700:4700::1111) 56 data bytes
            64 bytes from 2606:4700:4700::1111: icmp_seq=1 ttl=57 time=10.5 ms
        """.trimIndent()
        val targetIp = TracerouteParser.parseTargetIp(output)
        assertEquals("2606:4700:4700::1111", targetIp)
        val reply = TracerouteParser.parseReply(output, targetIp)!!
        assertEquals("2606:4700:4700::1111", reply.address)
        assertTrue(reply.reachedTarget)
        assertEquals(10.5, reply.rttMs!!, 0.001)
    }

    @Test
    fun `usage or flag errors are not recognized as ping output`() {
        assertFalse(TracerouteParser.looksLikePingOutput("usage: ping [-c COUNT] [-W SECONDS] [-t TTL] HOST"))
        assertFalse(TracerouteParser.looksLikePingOutput("ping: unrecognized option '-t'"))
        assertNull(TracerouteParser.parseReply("ping: unrecognized option '-t'"))
        assertFalse(TracerouteParser.looksLikePingOutput(""))
        assertNull(TracerouteParser.parseRttMs("time 0ms"))
        assertEquals(12.3, TracerouteParser.parseRttMs("time=12.3 ms")!!, 0.001)
    }
}
