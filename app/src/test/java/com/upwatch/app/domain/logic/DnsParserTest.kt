package com.upwatch.app.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes parser DoH JSON (contoh resmi Cloudflare/Google) + validasi input host (PRD §13.1 & §16). */
class DnsParserTest {

    // Contoh dari dokumentasi Cloudflare DoH JSON (query AAAA example.com).
    private val cloudflareAaaa = """
        {
          "Status": 0, "TC": false, "RD": true, "RA": true, "AD": true, "CD": false,
          "Question": [ { "name": "example.com.", "type": 28 } ],
          "Answer": [ { "name": "example.com.", "type": 28, "TTL": 1726, "data": "2606:2800:220:1:248:1893:25c8:1946" } ]
        }
    """.trimIndent()

    private val aWithCname = """
        {
          "Status": 0, "AD": true,
          "Answer": [
            { "name": "api.example.com.", "type": 5, "TTL": 300, "data": "edge.example.net." },
            { "name": "edge.example.net.", "type": 1, "TTL": 120, "data": "104.21.48.112" }
          ]
        }
    """.trimIndent()

    @Test
    fun `parses AAAA answer with AD flag and TTL`() {
        val result = DohParser.parse(cloudflareAaaa)
        assertEquals(0, result.status)
        assertTrue(result.isNoError)
        assertTrue(result.dnssecAuthenticated)
        val records = result.recordsOf("AAAA")
        assertEquals(1, records.size)
        assertEquals("2606:2800:220:1:248:1893:25c8:1946", records[0].data)
        assertEquals(1726, records[0].ttlSeconds)
        assertEquals("example.com", records[0].name)
        assertEquals(1726, result.minTtlSeconds("AAAA"))
    }

    @Test
    fun `parses CNAME chain and picks requested type records`() {
        val result = DohParser.parse(aWithCname)
        assertEquals(2, result.records.size)
        assertEquals("CNAME", result.records[0].type)
        assertEquals("A", result.records[1].type)
        assertEquals(listOf("104.21.48.112"), result.recordsOf("A").map { it.data })
        assertEquals(120, result.minTtlSeconds("A"))
        assertTrue(result.recordsOf("AAAA").isEmpty())
    }

    @Test
    fun `parses NXDOMAIN with null Answer`() {
        val result = DohParser.parse("""{"Status":3,"AD":false,"Answer":null}""")
        assertEquals(3, result.status)
        assertTrue(result.isNxDomain)
        assertTrue(result.records.isEmpty())
        assertEquals("NXDOMAIN", DohParser.statusLabel(result.status))
        assertEquals("NOERROR", DohParser.statusLabel(0))
    }

    @Test
    fun `parses TXT records with surrounding quotes stripped`() {
        val body = """{"Status":0,"Answer":[{"name":"example.com.","type":16,"TTL":600,"data":"\"v=spf1 include:_spf.example.com ~all\""}]}"""
        val result = DohParser.parse(body)
        assertEquals(listOf("v=spf1 include:_spf.example.com ~all"), result.recordsOf("TXT").map { it.data })
    }

    @Test
    fun `parses MX and NS numeric types`() {
        val body = """{"Status":0,"Answer":[{"name":"example.com.","type":15,"TTL":300,"data":"10 mail.example.com."},{"name":"example.com.","type":2,"TTL":3600,"data":"ns1.example.com."}]}"""
        val result = DohParser.parse(body)
        assertEquals("MX", result.records[0].type)
        assertEquals("10 mail.example.com.", result.records[0].data)
        assertEquals("NS", result.records[1].type)
    }

    @Test
    fun `malformed JSON or missing Status throws`() {
        try {
            DohParser.parse("not json")
            throw AssertionError("harus throw")
        } catch (_: MiniJson.ParseException) {
            // expected
        }
        try {
            DohParser.parse("""{"Answer":[]}""")
            throw AssertionError("harus throw")
        } catch (_: MiniJson.ParseException) {
            // expected
        }
    }

    @Test
    fun `resultsDiffer compares status and data of requested type`() {
        val first = DohParser.parse(aWithCname)
        val same = DohParser.parse(aWithCname)
        val differentIp = DohParser.parse(
            """{"Status":0,"Answer":[{"name":"api.example.com.","type":1,"TTL":120,"data":"1.2.3.4"}]}""",
        )
        val nxdomain = DohParser.parse("""{"Status":3}""")
        assertFalse(DohParser.resultsDiffer(first, same, "A"))
        assertTrue(DohParser.resultsDiffer(first, differentIp, "A"))
        assertTrue(DohParser.resultsDiffer(first, nxdomain, "A"))
    }

    @Test
    fun `input normalizer strips scheme path port and validates host`() {
        assertEquals("api.example.com", DnsInput.normalize("https://api.example.com/health?x=1"))
        assertEquals("api.example.com", DnsInput.normalize("  api.example.com  "))
        assertEquals("api.example.com", DnsInput.normalize("api.example.com:8080"))
        assertEquals("8.8.8.8", DnsInput.normalize("8.8.8.8"))
        assertEquals("2606:4700:4700::1111", DnsInput.normalize("[2606:4700:4700::1111]"))
        assertEquals("localhost", DnsInput.normalize("localhost"))
        assertNotNull(DnsInput.normalize("sub.example.co.id"))
        assertNull(DnsInput.normalize(""))
        assertNull(DnsInput.normalize("https://"))
        assertNull(DnsInput.normalize("bad host!"))
        assertNull(DnsInput.normalize("999.1.1.1"))
        assertNull(DnsInput.normalize("-bad.example.com"))
        assertNull(DnsInput.normalize("a..b"))
    }
}
