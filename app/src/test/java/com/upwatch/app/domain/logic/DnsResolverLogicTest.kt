package com.upwatch.app.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes katalog resolver DoH: validasi endpoint, form manual, toggle, dan serialisasi. */
class DnsResolverLogicTest {

    @Test
    fun `presets contain six resolvers and default active is cloudflare plus google`() {
        assertEquals(6, DnsResolverLogic.PRESETS.size)
        assertEquals(listOf("cloudflare", "google"), DnsResolverLogic.DEFAULT_ACTIVE.map { it.id })
        assertTrue(DnsResolverLogic.PRESETS.all { it.builtIn && it.endpoint.startsWith("https://") })
        assertEquals(6, DnsResolverLogic.PRESETS.map { it.id }.toSet().size)
    }

    @Test
    fun `normalizeEndpoint requires https with a valid host`() {
        assertEquals(
            "https://dns.example.com/dns-query",
            DnsResolverLogic.normalizeEndpoint("  https://dns.example.com/dns-query "),
        )
        assertEquals("https://1.1.1.1/dns-query", DnsResolverLogic.normalizeEndpoint("https://1.1.1.1/dns-query"))
        assertNull(DnsResolverLogic.normalizeEndpoint("http://dns.example.com/dns-query"))
        assertNull(DnsResolverLogic.normalizeEndpoint("https://"))
        assertNull(DnsResolverLogic.normalizeEndpoint("https:///path"))
        assertNull(DnsResolverLogic.normalizeEndpoint("https://bad host/dns-query"))
        assertNull(DnsResolverLogic.normalizeEndpoint("https://.example.com/dns-query"))
        assertNull(DnsResolverLogic.normalizeEndpoint(""))
    }

    @Test
    fun `validateCustom rejects blank invalid duplicate and over-limit input`() {
        val existing = DnsResolverLogic.PRESETS.take(2)
        assertNotNull(DnsResolverLogic.validateCustom("", "", "https://a.example/dns-query", existing))
        assertNotNull(
            DnsResolverLogic.validateCustom("A".repeat(33), "", "https://a.example/dns-query", existing),
        )
        assertNotNull(DnsResolverLogic.validateCustom("Baru", "", "http://a.example", existing))
        assertNotNull(
            DnsResolverLogic.validateCustom("Baru", "", existing[0].endpoint, existing),
        )
        assertNotNull(
            DnsResolverLogic.validateCustom("cloudflare", "", "https://a.example/dns-query", existing),
        )
        assertNotNull(
            DnsResolverLogic.validateCustom("Baru", "x".repeat(65), "https://a.example/dns-query", existing),
        )
        val full = DnsResolverLogic.PRESETS
        assertNotNull(
            DnsResolverLogic.validateCustom("Baru", "", "https://a.example/dns-query", full),
        )
        assertNull(
            DnsResolverLogic.validateCustom("Baru", "10.0.0.1", "https://a.example/dns-query", existing),
        )
    }

    @Test
    fun `custom id skips existing ids`() {
        val first = DnsResolverLogic.newCustomId(DnsResolverLogic.DEFAULT_ACTIVE)
        assertEquals("custom_1", first)
        val withCustom = DnsResolverLogic.DEFAULT_ACTIVE + DnsResolverConfig(
            "custom_1", "Kantor", "", "https://dns.kantor.id/dns-query",
        )
        assertEquals("custom_2", DnsResolverLogic.newCustomId(withCustom))
    }

    @Test
    fun `toggle keeps at least one resolver and enforces maximum`() {
        val single = listOf(DnsResolverLogic.PRESETS[0])
        // Satu-satunya resolver aktif tidak bisa dimatikan, tetapi resolver lain tetap bisa ditambah.
        assertEquals(single, DnsResolverLogic.toggle(single, DnsResolverLogic.PRESETS[0]))
        assertEquals(
            listOf("cloudflare", "google"),
            DnsResolverLogic.toggle(single, DnsResolverLogic.PRESETS[1]).map { it.id },
        )
        val removed = DnsResolverLogic.toggle(DnsResolverLogic.DEFAULT_ACTIVE, DnsResolverLogic.PRESETS[0])
        assertEquals(listOf("google"), removed.map { it.id })
        val full = DnsResolverLogic.PRESETS
        val extra = DnsResolverConfig("custom_x", "Kantor", "", "https://dns.kantor.id/dns-query")
        assertEquals(full, DnsResolverLogic.toggle(full, extra))
        assertEquals(5, DnsResolverLogic.toggle(full, DnsResolverLogic.PRESETS[0]).size)
        val added = DnsResolverLogic.toggle(DnsResolverLogic.DEFAULT_ACTIVE, DnsResolverLogic.PRESETS[2])
        assertEquals(listOf("cloudflare", "google", "quad9"), added.map { it.id })
    }

    @Test
    fun `addOrReplace replaces by id and caps at maximum`() {
        val custom = DnsResolverConfig("custom_1", "Kantor", "", "https://dns.kantor.id/dns-query")
        val added = DnsResolverLogic.addOrReplace(DnsResolverLogic.DEFAULT_ACTIVE, custom)
        assertEquals(3, added.size)
        val replaced = DnsResolverLogic.addOrReplace(
            added,
            custom.copy(name = "Kantor 2"),
        )
        assertEquals(3, replaced.size)
        assertEquals("Kantor 2", replaced.last().name)
        val capped = DnsResolverLogic.addOrReplace(
            DnsResolverLogic.PRESETS,
            custom,
        )
        assertEquals(DnsResolverLogic.MAX_RESOLVERS, capped.size)
        assertFalse(capped.any { it.id == "custom_1" })
    }

    @Test
    fun `encode then parse round trips and falls back on corrupt data`() {
        val list = DnsResolverLogic.DEFAULT_ACTIVE + DnsResolverConfig(
            id = "custom_1",
            name = "Kantor \"A\"",
            address = "10.0.0.1",
            endpoint = "https://dns.kantor.id/dns-query?x=1",
        )
        val parsed = DnsResolverLogic.parse(DnsResolverLogic.encode(list))
        assertEquals(list, parsed)
        assertEquals(DnsResolverLogic.DEFAULT_ACTIVE, DnsResolverLogic.parse(null))
        assertEquals(DnsResolverLogic.DEFAULT_ACTIVE, DnsResolverLogic.parse("bukan json"))
        assertEquals(DnsResolverLogic.DEFAULT_ACTIVE, DnsResolverLogic.parse("[]"))
        assertEquals(6, DnsResolverLogic.parse(DnsResolverLogic.encode(DnsResolverLogic.PRESETS)).size)
    }

    @Test
    fun `presetsBySelection marks active presets`() {
        val selection = DnsResolverLogic.presetsBySelection(DnsResolverLogic.DEFAULT_ACTIVE)
        assertEquals(6, selection.size)
        assertEquals(listOf(true, true, false, false, false, false), selection.map { it.second })
    }
}
