package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.AttackCategory
import com.upwatch.app.domain.model.AttackLog
import com.upwatch.app.domain.model.AttackLogIcon
import com.upwatch.app.domain.model.GeoRule
import com.upwatch.app.domain.model.IpRule
import com.upwatch.app.domain.model.IpRuleAction
import com.upwatch.app.domain.model.LogBadgeKind
import com.upwatch.app.domain.model.SecurityConfig
import com.upwatch.app.domain.model.SecurityProvider
import com.upwatch.app.domain.model.SecurityTone
import com.upwatch.app.domain.model.TrafficKind
import com.upwatch.app.domain.model.TrafficRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** Tes logika murni keamanan: data demo, filter log, validasi IP, GeoIP, JSON, ekspor, globe. */
class SecurityLogicTest {

    // --- SecurityDemo & daftar log ---

    @Test
    fun `attackLogs has 8 rows and AI row follows block state`() {
        val monitored = SecurityDemo.attackLogs(aiBlocked = false)
        val blocked = SecurityDemo.attackLogs(aiBlocked = true)

        assertEquals(8, monitored.size)
        assertEquals((1..8).toList(), monitored.map { it.id })
        val aiMonitored = monitored.single { it.isAiLog }
        assertEquals("Dipantau", aiMonitored.badgeText)
        assertEquals(LogBadgeKind.MONITORED, aiMonitored.badgeKind)

        val aiBlocked = blocked.single { it.isAiLog }
        assertEquals("Diblokir", aiBlocked.badgeText)
        assertEquals(LogBadgeKind.BLOCKED, aiBlocked.badgeKind)
        // Baris non-AI tidak berubah.
        assertEquals(
            monitored.filterNot { it.isAiLog },
            blocked.filterNot { it.isAiLog },
        )
    }

    @Test
    fun `filterAttackLogs filters by category and query`() {
        val logs = SecurityDemo.attackLogs(aiBlocked = false)

        assertEquals(logs, SecurityLogic.filterAttackLogs(logs, query = "  ", category = null))
        assertEquals(2, SecurityLogic.filterAttackLogs(logs, "", AttackCategory.DDOS).size)
        assertEquals(2, SecurityLogic.filterAttackLogs(logs, "", AttackCategory.WAF).size)

        val byIp = SecurityLogic.filterAttackLogs(logs, "185.220.101.42", null)
        assertEquals(listOf("DDoS L7"), byIp.map { it.title })

        val byCountry = SecurityLogic.filterAttackLogs(logs, "cn", null)
        assertEquals(listOf("Bot Scraper"), byCountry.map { it.title })

        val byMeta = SecurityLogic.filterAttackLogs(logs, "OWASP CRS", null)
        assertEquals(listOf("SQL Injection"), byMeta.map { it.title })

        // Filter gabungan: kategori Brute hanya menyisakan 2 baris, query mempersempit ke 1.
        assertEquals(2, SecurityLogic.filterAttackLogs(logs, "", AttackCategory.BRUTE).size)
        val combined = SecurityLogic.filterAttackLogs(logs, "wp-login", AttackCategory.BRUTE)
        assertEquals(listOf("Credential Stuffing"), combined.map { it.title })
    }

    @Test
    fun `demo dataset covers all providers ranges and summary`() {
        assertEquals(SecurityProvider.entries.toSet(), SecurityDemo.providerSnapshots.keys)
        for ((provider, snapshot) in SecurityDemo.providerSnapshots) {
            assertEquals(provider, snapshot.provider)
            assertEquals("bar 24 jam untuk $provider", 24, snapshot.bars.size)
            assertTrue(snapshot.bars.all { it > 0 })
            assertTrue("spike di dalam rentang bar", snapshot.spikes.all { it in snapshot.bars.indices })
            assertTrue(snapshot.connectionLabel.isNotBlank())
            assertTrue(snapshot.blocked24h.isNotBlank())
        }
        for (provider in SecurityProvider.entries) {
            val creds = SecurityDemo.demoCredentials(provider)
            assertTrue(creds.zoneValue.isNotBlank())
            assertTrue(creds.tokenValue.isNotBlank())
            assertTrue(creds.statusLabel.isNotBlank())
        }
        assertEquals(TrafficRange.entries.toSet(), SecurityDemo.rangeStats.keys)
        for ((range, stats) in SecurityDemo.rangeStats) {
            assertEquals("persen $range harus 100", 100, stats.humanPercent + stats.botPercent + stats.aiPercent)
            assertEquals(5, stats.geoValues.size)
            assertEquals(5, stats.geoPercents.size)
        }
        assertEquals(4, SecurityDemo.geoCountries.size)
        assertEquals(3, SecurityDemo.seededIpRules.size)
        assertEquals(3, SecurityDemo.previewLogs.size)
        assertEquals(8, SecurityDemo.streamEvents.size)
        assertEquals(3, SecurityDemo.recentDetections.size)
        assertEquals(5, SecurityDemo.geoOriginRows.size)
        assertEquals(10, SecurityDemo.origins.size)
        assertEquals("1.428", SecurityDemo.logSummary.total)
        assertEquals("1.192", SecurityDemo.logSummary.blocked)
        assertEquals("236", SecurityDemo.logSummary.challenge)
    }

    // --- Validasi & aturan IP ---

    @Test
    fun `validateIpRule accepts valid IPv4 and CIDR`() {
        assertNull(SecurityLogic.validateIpRule("185.220.101.42"))
        assertNull(SecurityLogic.validateIpRule(" 103.149.70.0/24 "))
        assertNull(SecurityLogic.validateIpRule("0.0.0.0/0"))
        assertNull(SecurityLogic.validateIpRule("255.255.255.255/32"))
    }

    @Test
    fun `validateIpRule rejects malformed input with specific messages`() {
        assertEquals("Masukkan IP atau CIDR", SecurityLogic.validateIpRule("   "))
        assertEquals("Format CIDR tidak valid", SecurityLogic.validateIpRule("1.2.3.4/24/1"))
        assertEquals("Masukkan alamat IPv4 atau CIDR yang valid", SecurityLogic.validateIpRule("1.2.3"))
        assertEquals("Masukkan alamat IPv4 atau CIDR yang valid", SecurityLogic.validateIpRule("1.2.3."))
        assertEquals("Masukkan alamat IPv4 atau CIDR yang valid", SecurityLogic.validateIpRule("1.2.3.abc"))
        assertEquals("Oktet IP harus 0\u2013255", SecurityLogic.validateIpRule("256.1.1.1"))
        assertEquals("Oktet IP harus 0\u2013255", SecurityLogic.validateIpRule("1.2.3.999"))
        assertEquals("Prefix CIDR harus 0\u201332", SecurityLogic.validateIpRule("1.2.3.4/33"))
        assertEquals("Prefix CIDR harus 0\u201332", SecurityLogic.validateIpRule("1.2.3.4/"))
        assertEquals("Prefix CIDR harus 0\u201332", SecurityLogic.validateIpRule("1.2.3.4/x"))
    }

    @Test
    fun `addIpRule prepends and replaces duplicates`() {
        val base = SecurityConfig(ipRules = null)
        val blocked = SecurityLogic.addIpRule(base, IpRuleAction.BLOCK, " 185.220.101.42 ")
        assertEquals(
            listOf(IpRule("185.220.101.42", IpRuleAction.BLOCK, "Ditambahkan ke daftar blokir manual")),
            blocked.ipRules,
        )

        val allowed = SecurityLogic.addIpRule(blocked, IpRuleAction.ALLOW, "103.149.70.5")
        assertEquals(
            listOf(
                IpRule("103.149.70.5", IpRuleAction.ALLOW, "Ditambahkan ke allowlist manual"),
                IpRule("185.220.101.42", IpRuleAction.BLOCK, "Ditambahkan ke daftar blokir manual"),
            ),
            allowed.ipRules,
        )

        // Menambah CIDR yang sama mengganti aturan lama, bukan menduplikasi.
        val replaced = SecurityLogic.addIpRule(allowed, IpRuleAction.BLOCK, "103.149.70.5")
        assertEquals(2, replaced.ipRules!!.size)
        assertEquals(IpRuleAction.BLOCK, replaced.ipRules!!.first().action)
        assertEquals("103.149.70.5", replaced.ipRules!!.first().cidr)
    }

    @Test
    fun `removeIpRule removes matching rule and tolerates missing list`() {
        val config = SecurityConfig(ipRules = SecurityDemo.seededIpRules)
        val removed = SecurityLogic.removeIpRule(config, "45.155.205.0/24")
        assertEquals(
            listOf("185.220.101.42", "103.149.70.5"),
            removed.ipRules!!.map { it.cidr },
        )
        assertEquals(config, SecurityLogic.removeIpRule(config, "9.9.9.9"))
        assertEquals(emptyList<IpRule>(), SecurityLogic.removeIpRule(SecurityConfig(), "1.1.1.1").ipRules)
    }

    // --- GeoIP & konfigurasi awal ---

    @Test
    fun `geo rules default to allow and cycle allow challenge block`() {
        val empty = SecurityConfig()
        assertEquals(GeoRule.ALLOW, SecurityLogic.geoRule(empty, "RU"))

        val challenge = SecurityLogic.cycleGeoRule(empty, "RU")
        assertEquals(GeoRule.CHALLENGE, SecurityLogic.geoRule(challenge, "RU"))
        val block = SecurityLogic.cycleGeoRule(challenge, "RU")
        assertEquals(GeoRule.BLOCK, SecurityLogic.geoRule(block, "RU"))
        val allow = SecurityLogic.cycleGeoRule(block, "RU")
        assertEquals(GeoRule.ALLOW, SecurityLogic.geoRule(allow, "RU"))
    }

    @Test
    fun `restrictedGeoCount counts blocked and challenge countries`() {
        val defaults = SecurityConfig(geoRules = SecurityDemo.defaultGeoRules)
        assertEquals(2, SecurityLogic.restrictedGeoCount(defaults))

        val extra = SecurityLogic.cycleGeoRule(defaults, "US")
        assertEquals(3, SecurityLogic.restrictedGeoCount(extra))

        assertEquals(0, SecurityLogic.restrictedGeoCount(SecurityConfig()))
    }

    @Test
    fun `initialWorkingConfig seeds demo data only when demo active`() {
        val persisted = SecurityConfig(provider = SecurityProvider.AWS_WAF)

        val demo = SecurityLogic.initialWorkingConfig(persisted, demoActive = true)
        assertEquals(SecurityProvider.AWS_WAF, demo.provider)
        assertEquals(SecurityLogic.demoZones(), demo.zones)
        assertEquals(3, demo.ipRules!!.size)
        assertEquals(SecurityDemo.defaultGeoRules, demo.geoRules)

        val plain = SecurityLogic.initialWorkingConfig(persisted, demoActive = false)
        assertEquals(persisted, plain)
        assertNull(plain.ipRules)
        assertTrue(plain.zones.isEmpty())
        assertTrue(plain.geoRules.isEmpty())
    }

    @Test
    fun `initialWorkingConfig keeps intentional empty ip rules and existing values`() {
        val cleared = SecurityConfig(ipRules = emptyList())
        val demoCleared = SecurityLogic.initialWorkingConfig(cleared, demoActive = true)
        assertEquals(emptyList<IpRule>(), demoCleared.ipRules)

        val custom = SecurityConfig(
            zones = mapOf(SecurityProvider.CLOUDFLARE to "zone-saya"),
            ipRules = listOf(IpRule("1.2.3.4", IpRuleAction.BLOCK, "x")),
            geoRules = mapOf("ID" to GeoRule.BLOCK),
        )
        assertEquals(custom, SecurityLogic.initialWorkingConfig(custom, demoActive = true))
        assertEquals(custom, SecurityLogic.initialWorkingConfig(custom, demoActive = false))
    }

    // --- SecurityConfigJson ---

    @Test
    fun `config json round trips all fields`() {
        val config = SecurityConfig(
            provider = SecurityProvider.AWS_WAF,
            zones = mapOf(SecurityProvider.CLOUDFLARE to "cf_zone_1", SecurityProvider.AWS_WAF to "arn:aws:wafv2:prod"),
            ddosAlert = false,
            bruteForceAlert = false,
            underAttackMode = true,
            blockAiScrapers = true,
            ipRules = listOf(
                IpRule("185.220.101.42", IpRuleAction.BLOCK, "Tor \u00b7 \"exit\""),
                IpRule("103.149.70.5", IpRuleAction.ALLOW, "Kantor"),
            ),
            geoRules = mapOf("RU" to GeoRule.BLOCK, "US" to GeoRule.CHALLENGE),
        )

        val decoded = SecurityConfigJson.decode(SecurityConfigJson.encode(config))
        assertEquals(config, decoded)
    }

    @Test
    fun `config json distinguishes null and empty ip rules`() {
        val untouched = SecurityConfig()
        val decodedNull = SecurityConfigJson.decode(SecurityConfigJson.encode(untouched))
        assertNull(decodedNull.ipRules)
        assertEquals(untouched, decodedNull)

        val cleared = SecurityConfig(ipRules = emptyList())
        val decodedEmpty = SecurityConfigJson.decode(SecurityConfigJson.encode(cleared))
        assertEquals(emptyList<IpRule>(), decodedEmpty.ipRules)
    }

    @Test
    fun `config json falls back safely on corrupt or partial input`() {
        assertEquals(SecurityConfig(), SecurityConfigJson.decode(null))
        assertEquals(SecurityConfig(), SecurityConfigJson.decode("   "))
        assertEquals(SecurityConfig(), SecurityConfigJson.decode("bukan json"))
        assertEquals(SecurityConfig(), SecurityConfigJson.decode("{\"provider\":\"TIDAK_ADA\"}"))
        assertEquals(SecurityConfig(), SecurityConfigJson.decode("[1,2,3]"))

        val partial = SecurityConfigJson.decode(
            """
            {
              "provider":"SUCURI",
              "zones":{"SUCURI":"sc_live_1","UNKNOWN":"x","FAIL2BAN":"  "},
              "blockAiScrapers":true,
              "ipRules":[
                {"cidr":"1.2.3.4","action":"ALLOW","note":"ok"},
                {"cidr":"","action":"BLOCK","note":"tanpa cidr"},
                {"cidr":"5.6.7.8","action":"NOPE","note":"aksi salah"},
                "bukan objek"
              ],
              "geoRules":{"RU":"BLOCK","CN":"NOPE","ID":5}
            }
            """.trimIndent(),
        )
        assertEquals(SecurityProvider.SUCURI, partial.provider)
        assertEquals(mapOf(SecurityProvider.SUCURI to "sc_live_1"), partial.zones)
        assertTrue(partial.ddosAlert)
        assertTrue(partial.bruteForceAlert)
        assertFalse(partial.underAttackMode)
        assertTrue(partial.blockAiScrapers)
        assertEquals(listOf(IpRule("1.2.3.4", IpRuleAction.ALLOW, "ok")), partial.ipRules)
        assertEquals(mapOf("RU" to GeoRule.BLOCK), partial.geoRules)
    }

    // --- AttackLogExport ---

    private fun sampleLog(
        id: Int = 1,
        detail: String = "GET /a,b \"kutip\"\nbaris dua",
        meta: String = "AS1 \u00b7 Ray 1",
    ) = AttackLog(
        id = id,
        category = AttackCategory.WAF,
        isAiLog = false,
        title = "SQL Injection",
        ip = "91.240.118.172",
        countryCode = "NL",
        badgeText = "Diblokir",
        badgeKind = LogBadgeKind.BLOCKED,
        detail = detail,
        meta = meta,
        timeLabel = "1 jam lalu",
        icon = AttackLogIcon.SECURITY,
        titleTone = SecurityTone.DOWN,
    )

    @Test
    fun `csv export writes header rows and escapes special characters`() {
        val logs = listOf(sampleLog(id = 1), sampleLog(id = 2, detail = "GET /polos", meta = "AS2"))
        val csv = AttackLogExport.csv(logs)
        val lines = csv.trimEnd('\n').split('\n')
        // Header + 2 baris data; baris dengan newline di detail dilipat jadi satu field berkutip.
        assertEquals("id,kategori,judul,ip,negara,badge,jenis_badge,detail,meta,waktu", lines[0])
        assertTrue(csv.contains("\"GET /a,b \"\"kutip\"\"\nbaris dua\""))
        assertTrue(csv.endsWith("GET /polos,AS2,1 jam lalu\n"))
        assertTrue(csv.contains(",WAF,SQL Injection,91.240.118.172,NL,Diblokir,BLOCKED,"))
    }

    @Test
    fun `csv export handles empty list and demo logs`() {
        assertEquals("id,kategori,judul,ip,negara,badge,jenis_badge,detail,meta,waktu", AttackLogExport.csv(emptyList()))

        val demo = AttackLogExport.csv(SecurityDemo.attackLogs(aiBlocked = false)).trimEnd('\n').split('\n')
        // Header + 8 log; baris AI dengan koma di detail tetap satu baris karena dikutip.
        assertEquals(9, demo.size)
        assertTrue(demo[1].contains("\"GET /v1/docs \u00b7 GPTBot/1.2 (62,7 rb req)\""))
        assertTrue(demo[1].contains(",Bot,AI Scraper,20.171.207.45,US,Dipantau,MONITORED,"))
    }

    @Test
    fun `json export is valid and carries all fields`() {
        assertEquals("[]", AttackLogExport.json(emptyList()))

        val logs = SecurityDemo.attackLogs(aiBlocked = true)
        val parsed = MiniJson.parse(AttackLogExport.json(logs)).asJsonArray()!!
        assertEquals(8, parsed.size)
        val first = parsed[0].asJsonObject()!!
        assertEquals(1L, first["id"])
        assertEquals("bot", first["category"])
        assertEquals("AI Scraper", first["title"])
        assertEquals("20.171.207.45", first["ip"])
        assertEquals("US", first["countryCode"])
        assertEquals("Diblokir", first["badge"])
        assertEquals("BLOCKED", first["badgeKind"])
        assertEquals("AS8075 \u00b7 Ray 8f12d11a", first["meta"])
        assertEquals("Baru saja", first["time"])
        assertEquals(AttackLogExport.json(logs), AttackLogExport.json(logs))
    }

    // --- Snapshot trafik langsung ---

    @Test
    fun `initial live snapshot matches design values`() {
        val live = SecurityDemo.initialLiveSnapshot()
        assertEquals(180, live.rps)
        assertEquals(44, live.activeConnections)
        assertEquals(19, live.latencyMs)
        assertEquals(24, live.bars.size)
        assertEquals(138, live.averageRps)
        assertEquals(176, live.peakRps)
        assertEquals(listOf("Baru saja", "2 dtk", "4 dtk"), live.stream.map { it.ageLabel })
        assertEquals(SecurityDemo.streamEvents.take(3).toList(), live.stream.map { it.event })
    }

    @Test
    fun `advance live snapshot shifts bars stream and recomputes stats`() {
        val previous = SecurityDemo.initialLiveSnapshot()
        val nextEvent = SecurityDemo.streamEvents[3]
        val next = SecurityDemo.advanceLiveSnapshot(
            previous = previous,
            rps = 150,
            connections = 50,
            latencyMs = 22,
            nextEvent = nextEvent,
        )

        assertEquals(150, next.rps)
        assertEquals(50, next.activeConnections)
        assertEquals(22, next.latencyMs)
        assertEquals(24, next.bars.size)
        assertEquals(previous.bars[1], next.bars.first())
        assertEquals(150, next.bars.last().rps)
        assertEquals(TrafficKind.HUMAN, next.bars.last().kind)
        // (3320 - 112 + 150) / 24 = 139.9 -> 140; puncak tetap 176.
        assertEquals(140, next.averageRps)
        assertEquals(176, next.peakRps)

        assertEquals(3, next.stream.size)
        assertEquals(nextEvent, next.stream[0].event)
        assertEquals("Baru saja", next.stream[0].ageLabel)
        assertEquals(previous.stream[0].event, next.stream[1].event)
        assertEquals("2 dtk", next.stream[1].ageLabel)
        assertEquals(previous.stream[1].event, next.stream[2].event)
        assertEquals("4 dtk", next.stream[2].ageLabel)
    }

    // --- VisitorGlobe ---

    @Test
    fun `project maps front hemisphere and rejects back side`() {
        val front = VisitorGlobe.project(0.0, 0.0, 0.0, 0.0)
        assertNotNull(front)
        assertTrue(abs(front!!.x - 120f) < 0.01f)
        assertTrue(abs(front.y - 120f) < 0.01f)
        assertTrue(abs(front.z - 1f) < 0.001f)

        assertNull(VisitorGlobe.project(0.0, 180.0, 0.0, 0.0))
        assertNull(VisitorGlobe.project(0.0, 120.0, 0.0, 0.0))

        // Kutub utara berada di tepi atas globe saat rotasi nol.
        val pole = VisitorGlobe.project(90.0, 0.0, 0.0, 0.0)
        assertNotNull(pole)
        assertTrue(abs(pole!!.x - 120f) < 0.01f)
        assertTrue(abs(pole.y - 16f) < 0.01f)
    }

    @Test
    fun `normalizeLon wraps into minus 180 to 180`() {
        assertEquals(0.0, VisitorGlobe.normalizeLon(0.0), 0.0001)
        assertEquals(-180.0, VisitorGlobe.normalizeLon(180.0), 0.0001)
        assertEquals(-170.0, VisitorGlobe.normalizeLon(190.0), 0.0001)
        assertEquals(170.0, VisitorGlobe.normalizeLon(-190.0), 0.0001)
        assertEquals(0.0, VisitorGlobe.normalizeLon(360.0), 0.0001)
        assertEquals(-180.0, VisitorGlobe.normalizeLon(540.0), 0.0001)
    }

    @Test
    fun `formatCoordinate formats hemisphere padded degrees`() {
        assertEquals("08\u00b0N \u00b7 95\u00b0E", VisitorGlobe.formatCoordinate(8.0, 95.0))
        assertEquals("06\u00b0S \u00b7 107\u00b0W", VisitorGlobe.formatCoordinate(-6.2, -106.8))
        assertEquals("00\u00b0N \u00b7 00\u00b0E", VisitorGlobe.formatCoordinate(0.0, 0.0))
        assertEquals("90\u00b0N \u00b7 179\u00b0W", VisitorGlobe.formatCoordinate(91.0, 181.0))
        assertEquals("45\u00b0S \u00b7 90\u00b0E", VisitorGlobe.formatCoordinate(-45.0, 90.0))
    }

    @Test
    fun `globe land points exist and land check separates land and ocean`() {
        assertTrue(VisitorGlobe.landPoints.isNotEmpty())
        assertTrue(VisitorGlobe.isLand(45.0, 10.0))
        assertTrue(VisitorGlobe.isLand(60.0, 100.0))
        assertFalse(VisitorGlobe.isLand(0.0, -140.0))
        assertFalse(VisitorGlobe.isLand(-45.0, -120.0))
        assertTrue(VisitorGlobe.landPoints.all { it.first in -60.0..75.0 && it.second in -180.0..180.0 })
    }

    @Test
    fun `canControl requires selected provider to be connected unless demo active`() {
        val unconnected = SecurityConfig(provider = SecurityProvider.CLOUDFLARE)
        assertFalse(SecurityLogic.canControl(unconnected))
        assertTrue(SecurityLogic.canControl(unconnected, demoActive = true))

        val otherConnected = SecurityConfig(
            provider = SecurityProvider.CLOUDFLARE,
            connectedProviders = setOf(SecurityProvider.AWS_WAF),
        )
        assertFalse(SecurityLogic.canControl(otherConnected))

        val connected = SecurityConfig(
            provider = SecurityProvider.CLOUDFLARE,
            connectedProviders = setOf(SecurityProvider.CLOUDFLARE),
        )
        assertTrue(SecurityLogic.canControl(connected))
    }

    @Test
    fun `config json round trips connected providers and ignores unknown names`() {
        val config = SecurityConfig(
            provider = SecurityProvider.CLOUDFLARE,
            connectedProviders = setOf(SecurityProvider.CLOUDFLARE, SecurityProvider.SUCURI),
        )
        assertEquals(config, SecurityConfigJson.decode(SecurityConfigJson.encode(config)))
        val decoded = SecurityConfigJson.decode(
            """{"provider":"CLOUDFLARE","connectedProviders":["CLOUDFLARE","TIDAK_ADA",5]}""",
        )
        assertEquals(setOf(SecurityProvider.CLOUDFLARE), decoded.connectedProviders)
        assertTrue(SecurityConfigJson.decode("{}").connectedProviders.isEmpty())
    }
}
