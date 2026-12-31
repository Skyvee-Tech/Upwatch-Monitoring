package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.AttackCategory
import com.upwatch.app.domain.model.AttackLog
import com.upwatch.app.domain.model.AttackLogIcon
import com.upwatch.app.domain.model.AttackLogSummary
import com.upwatch.app.domain.model.GeoCountry
import com.upwatch.app.domain.model.GeoRule
import com.upwatch.app.domain.model.GlobeOrigin
import com.upwatch.app.domain.model.IpRule
import com.upwatch.app.domain.model.IpRuleAction
import com.upwatch.app.domain.model.LandBox
import com.upwatch.app.domain.model.LogBadgeKind
import com.upwatch.app.domain.model.ProviderSecuritySnapshot
import com.upwatch.app.domain.model.SecurityConfig
import com.upwatch.app.domain.model.SecurityPreviewLog
import com.upwatch.app.domain.model.SecurityProvider
import com.upwatch.app.domain.model.SecurityTone
import com.upwatch.app.domain.model.TrafficKind
import com.upwatch.app.domain.model.TrafficLiveBar
import com.upwatch.app.domain.model.TrafficLiveSnapshot
import com.upwatch.app.domain.model.TrafficRange
import com.upwatch.app.domain.model.TrafficRangeStats
import com.upwatch.app.domain.model.TrafficRecentDetection
import com.upwatch.app.domain.model.TrafficStreamEvent
import com.upwatch.app.domain.model.TrafficStreamRow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.round
import kotlin.math.sin

/** Satu titik hasil proyeksi ortografis globe (koordinat canvas 240x240). */
data class GlobePoint(val x: Float, val y: Float, val z: Float)

/** Kredensial & status contoh satu penyedia (hanya dipakai saat data demo aktif). */
data class ProviderDemoCredentials(
    val zoneValue: String,
    val tokenValue: String,
    val statusLabel: String,
)

/**
 * Dataset & logika murni keamanan (layar Integrasi Keamanan, Keamanan Server, Analisis Trafik,
 * Log Serangan). Semua data contoh deterministik dari desain Stitch; build release tetap
 * menampilkannya kosong sampai user mengisi data sendiri atau memakai data demo (debug).
 */
object SecurityDemo {

    val providerSnapshots: Map<SecurityProvider, ProviderSecuritySnapshot> = mapOf(
        SecurityProvider.CLOUDFLARE to ProviderSecuritySnapshot(
            provider = SecurityProvider.CLOUDFLARE,
            connectionLabel = "API Terhubung \u00b7 Zone cf_89a2\u2026e1",
            blocked24h = "1.428",
            mitigationRate = "99,9%",
            ddosValue = "3x",
            ddosUnit = "L7",
            bruteValue = "418",
            bruteUnit = "IP",
            wafValue = "1.007",
            wafUnit = "req",
            rateLimitValue = "120",
            rateLimitUnit = "req/mnt",
            vectorDdos = "890 blok",
            vectorBrute = "418 blok",
            vectorSqli = "120 blok",
            bars = listOf(12, 14, 16, 13, 18, 22, 48, 20, 15, 14, 16, 64, 28, 15, 14, 17, 19, 54, 22, 16, 14, 15, 18, 14),
            spikes = setOf(6, 11, 17),
        ),
        SecurityProvider.AWS_WAF to ProviderSecuritySnapshot(
            provider = SecurityProvider.AWS_WAF,
            connectionLabel = "API Terhubung \u00b7 WebACL prod-edge-01",
            blocked24h = "964",
            mitigationRate = "99,8%",
            ddosValue = "2x",
            ddosUnit = "Shield",
            bruteValue = "285",
            bruteUnit = "IP",
            wafValue = "679",
            wafUnit = "req",
            rateLimitValue = "100",
            rateLimitUnit = "req/mnt",
            vectorDdos = "560 blok",
            vectorBrute = "285 blok",
            vectorSqli = "119 blok",
            bars = listOf(10, 12, 14, 11, 15, 38, 18, 14, 12, 13, 15, 14, 52, 20, 14, 12, 15, 16, 44, 18, 13, 12, 14, 12),
            spikes = setOf(5, 12, 18),
        ),
        SecurityProvider.SUCURI to ProviderSecuritySnapshot(
            provider = SecurityProvider.SUCURI,
            connectionLabel = "API Terhubung \u00b7 Key sc_live_44b9",
            blocked24h = "612",
            mitigationRate = "99,5%",
            ddosValue = "1x",
            ddosUnit = "HTTP",
            bruteValue = "310",
            bruteUnit = "IP",
            wafValue = "302",
            wafUnit = "req",
            rateLimitValue = "80",
            rateLimitUnit = "req/mnt",
            vectorDdos = "212 blok",
            vectorBrute = "310 blok",
            vectorSqli = "90 blok",
            bars = listOf(10, 11, 12, 14, 12, 13, 16, 40, 18, 14, 12, 11, 13, 15, 14, 36, 16, 12, 11, 13, 14, 12, 11, 10),
            spikes = setOf(7, 15),
        ),
        SecurityProvider.FAIL2BAN to ProviderSecuritySnapshot(
            provider = SecurityProvider.FAIL2BAN,
            connectionLabel = "Agen SSH/Nginx \u00b7 v1.1.0 aktif",
            blocked24h = "418",
            mitigationRate = "100%",
            ddosValue = "0x",
            ddosUnit = "L4",
            bruteValue = "418",
            bruteUnit = "IP",
            wafValue = "0",
            wafUnit = "req",
            rateLimitValue = "5",
            rateLimitUnit = "gagal/10m",
            vectorDdos = "0 blok",
            vectorBrute = "418 blok",
            vectorSqli = "0 blok",
            bars = listOf(12, 14, 18, 46, 22, 16, 14, 12, 14, 16, 38, 20, 14, 12, 15, 14, 16, 42, 18, 14, 12, 14, 13, 12),
            spikes = setOf(3, 10, 17),
        ),
    )

    fun demoCredentials(provider: SecurityProvider): ProviderDemoCredentials = when (provider) {
        SecurityProvider.CLOUDFLARE -> ProviderDemoCredentials("cf_89a24b7c1d3e90e1", "cf_tok_live_982144a0b2c448f2", "Terhubung \u00b7 42 ms")
        SecurityProvider.AWS_WAF -> ProviderDemoCredentials("arn:aws:wafv2:ap-southeast-1:prod", "AKIAIOSFODNN7EXAMPLE", "Terhubung \u00b7 68 ms")
        SecurityProvider.SUCURI -> ProviderDemoCredentials("sc_live_44b9810a2c", "sc_sec_7f2a91", "Siap diuji")
        SecurityProvider.FAIL2BAN -> ProviderDemoCredentials("https://api.example.com:9191/f2b", "f2b_agent_token_8c1", "Agen aktif \u00b7 12 ms")
    }

    val geoCountries: List<GeoCountry> = listOf(
        GeoCountry("RU", "Rusia (RU)", "312 req mencurigakan \u00b7 Brute-force"),
        GeoCountry("CN", "Tiongkok (CN)", "184 req mencurigakan \u00b7 Scraper"),
        GeoCountry("US", "Amerika Serikat (US)", "82,0 rb req \u00b7 Bot & AI"),
        GeoCountry("ID", "Indonesia (ID)", "212,3 rb req \u00b7 Trafik utama"),
    )

    val defaultGeoRules: Map<String, GeoRule> = mapOf(
        "RU" to GeoRule.BLOCK,
        "CN" to GeoRule.CHALLENGE,
        "US" to GeoRule.ALLOW,
        "ID" to GeoRule.ALLOW,
    )

    val seededIpRules: List<IpRule> = listOf(
        IpRule("185.220.101.42", IpRuleAction.BLOCK, "Tor exit node \u00b7 DDoS L7"),
        IpRule("45.155.205.0/24", IpRuleAction.BLOCK, "Rentang bot brute-force"),
        IpRule("103.149.70.5", IpRuleAction.ALLOW, "IP Kantor Jakarta \u00b7 Admin"),
    )

    val previewLogs: List<SecurityPreviewLog> = listOf(
        SecurityPreviewLog("DDoS L7", "185.220.101.42", "AS205100 \u00b7 /api/v1/search \u00b7 Diblokir WAF", "2 mnt lalu", SecurityTone.DOWN, AttackLogIcon.WARNING),
        SecurityPreviewLog("Brute-Force", "45.155.205.91", "/auth/login \u00b7 84 percobaan \u00b7 Rate Limit", "14 mnt lalu", SecurityTone.SLOW, AttackLogIcon.SCHEDULE),
        SecurityPreviewLog("Bot Diblokir", "103.149.70.12", "Scraper otomatis \u00b7 /pricing \u00b7 Tantangan JS", "38 mnt lalu", SecurityTone.NORMAL, AttackLogIcon.CHECK_CIRCLE),
    )

    val logSummary: AttackLogSummary = AttackLogSummary(total = "1.428", blocked = "1.192", challenge = "236")

    fun attackLogs(aiBlocked: Boolean): List<AttackLog> {
        val base = listOf(
            AttackLog(1, AttackCategory.BOT, true, "AI Scraper", "20.171.207.45", "US", "Dipantau", LogBadgeKind.MONITORED, "GET /v1/docs \u00b7 GPTBot/1.2 (62,7 rb req)", "AS8075 \u00b7 Ray 8f12d11a", "Baru saja", AttackLogIcon.PSYCHOLOGY, SecurityTone.DOWN),
            AttackLog(2, AttackCategory.DDOS, false, "DDoS L7", "185.220.101.42", "RU", "Diblokir", LogBadgeKind.BLOCKED, "POST /api/v1/search \u00b7 12,4 rb req/dtk", "AS205100 \u00b7 Ray 8f12c9a0", "2 mnt lalu", AttackLogIcon.WARNING, SecurityTone.DOWN),
            AttackLog(3, AttackCategory.BRUTE, false, "Brute-Force", "45.155.205.91", "RU", "Rate Limit", LogBadgeKind.RATE_LIMIT, "POST /auth/login \u00b7 84 percobaan gagal", "AS49877 \u00b7 Ray 8f12b41d", "14 mnt lalu", AttackLogIcon.SCHEDULE, SecurityTone.SLOW),
            AttackLog(4, AttackCategory.BOT, false, "Bot Scraper", "103.149.70.12", "CN", "Tantangan JS", LogBadgeKind.CHALLENGE, "GET /pricing \u00b7 Headless Chrome", "AS138915 \u00b7 Ray 8f129e04", "38 mnt lalu", AttackLogIcon.SMART_TOY, SecurityTone.NORMAL),
            AttackLog(5, AttackCategory.WAF, false, "SQL Injection", "91.240.118.172", "NL", "Diblokir", LogBadgeKind.BLOCKED, "GET /api/v1/users?id=1%20OR%201=1", "OWASP CRS 942100 \u00b7 Ray 8f1277b2", "1 jam lalu", AttackLogIcon.SECURITY, SecurityTone.DOWN),
            AttackLog(6, AttackCategory.BRUTE, false, "Credential Stuffing", "194.26.135.88", "DE", "Diblokir", LogBadgeKind.BLOCKED, "POST /wp-login.php \u00b7 210 req/mnt", "AS208091 \u00b7 Ray 8f1241c8", "2 jam lalu", AttackLogIcon.LOCK, SecurityTone.DOWN),
            AttackLog(7, AttackCategory.WAF, false, "Path Traversal", "172.104.241.55", "US", "Diblokir", LogBadgeKind.BLOCKED, "GET /../../etc/passwd", "AS63949 \u00b7 Ray 8f1210f1", "3 jam lalu", AttackLogIcon.SECURITY, SecurityTone.DOWN),
            AttackLog(8, AttackCategory.DDOS, false, "HTTP Flood", "5.188.210.14", "RU", "Diblokir", LogBadgeKind.BLOCKED, "GET / \u00b7 Lonjakan 8,2 rb req/dtk", "AS49505 \u00b7 Ray 8f11d8a3", "5 jam lalu", AttackLogIcon.WARNING, SecurityTone.DOWN),
        )
        if (!aiBlocked) return base
        return base.map { log ->
            if (log.isAiLog) log.copy(badgeText = "Diblokir", badgeKind = LogBadgeKind.BLOCKED) else log
        }
    }

    val rangeStats: Map<TrafficRange, TrafficRangeStats> = mapOf(
        TrafficRange.HOUR to TrafficRangeStats(
            total = "21,8 rb", uniqueIps = "3,4 rb IP unik",
            humanPercent = 71, botPercent = 17, aiPercent = 12,
            humanCount = "15,5 rb", botCount = "3,7 rb", aiCount = "2,6 rb",
            geoValues = listOf("9,8 rb \u00b7 45%", "4,4 rb \u00b7 20%", "3,5 rb \u00b7 16%", "1,7 rb \u00b7 8%", "2,4 rb \u00b7 11%"),
            geoPercents = listOf(45, 20, 16, 8, 11),
        ),
        TrafficRange.DAY to TrafficRangeStats(
            total = "482,4 rb", uniqueIps = "64,2 rb IP unik",
            humanPercent = 68, botPercent = 19, aiPercent = 13,
            humanCount = "328,0 rb", botCount = "91,7 rb", aiCount = "62,7 rb",
            geoValues = listOf("212,3 rb \u00b7 44%", "96,5 rb \u00b7 20%", "82,0 rb \u00b7 17%", "38,6 rb \u00b7 8%", "53,0 rb \u00b7 11%"),
            geoPercents = listOf(44, 20, 17, 8, 11),
        ),
        TrafficRange.WEEK to TrafficRangeStats(
            total = "3,2 jt", uniqueIps = "318 rb IP unik",
            humanPercent = 66, botPercent = 20, aiPercent = 14,
            humanCount = "2,1 jt", botCount = "640 rb", aiCount = "448 rb",
            geoValues = listOf("1,4 jt \u00b7 43%", "640 rb \u00b7 20%", "576 rb \u00b7 18%", "256 rb \u00b7 8%", "352 rb \u00b7 11%"),
            geoPercents = listOf(43, 20, 18, 8, 11),
        ),
        TrafficRange.MONTH to TrafficRangeStats(
            total = "14,1 jt", uniqueIps = "1,1 jt IP unik",
            humanPercent = 65, botPercent = 21, aiPercent = 14,
            humanCount = "9,2 jt", botCount = "2,9 jt", aiCount = "2,0 jt",
            geoValues = listOf("6,1 jt \u00b7 43%", "2,8 jt \u00b7 20%", "2,5 jt \u00b7 18%", "1,1 jt \u00b7 8%", "1,6 jt \u00b7 11%"),
            geoPercents = listOf(43, 20, 18, 8, 11),
        ),
    )

    val streamEvents: List<TrafficStreamEvent> = listOf(
        TrafficStreamEvent(TrafficKind.HUMAN, "114.124.180.9 \u00b7 ID", "GET /v1/status", "200", SecurityTone.NORMAL),
        TrafficStreamEvent(TrafficKind.AI, "20.171.207.45 \u00b7 US", "GET /v1/docs", "429", SecurityTone.DOWN),
        TrafficStreamEvent(TrafficKind.BOT, "66.249.66.12 \u00b7 US", "GET /robots.txt", "200", SecurityTone.NORMAL),
        TrafficStreamEvent(TrafficKind.HUMAN, "103.28.14.210 \u00b7 SG", "POST /v1/auth/token", "200", SecurityTone.NORMAL),
        TrafficStreamEvent(TrafficKind.AI, "34.117.59.81 \u00b7 US", "GET /v1/metrics", "403", SecurityTone.DOWN),
        TrafficStreamEvent(TrafficKind.HUMAN, "133.242.19.4 \u00b7 JP", "GET /v1/ping", "200", SecurityTone.NORMAL),
        TrafficStreamEvent(TrafficKind.BOT, "157.55.39.112 \u00b7 DE", "GET /sitemap.xml", "200", SecurityTone.NORMAL),
        TrafficStreamEvent(TrafficKind.HUMAN, "185.199.108.153 \u00b7 NL", "GET /v1/uptime", "200", SecurityTone.NORMAL),
    )

    private val initialSpark: List<Pair<Int, TrafficKind>> = listOf(
        112 to TrafficKind.HUMAN, 126 to TrafficKind.HUMAN, 118 to TrafficKind.HUMAN, 148 to TrafficKind.BOT,
        124 to TrafficKind.HUMAN, 132 to TrafficKind.HUMAN, 174 to TrafficKind.AI, 140 to TrafficKind.HUMAN,
        128 to TrafficKind.HUMAN, 152 to TrafficKind.BOT, 136 to TrafficKind.HUMAN, 116 to TrafficKind.HUMAN,
        130 to TrafficKind.HUMAN, 144 to TrafficKind.HUMAN, 168 to TrafficKind.AI, 138 to TrafficKind.HUMAN,
        122 to TrafficKind.HUMAN, 146 to TrafficKind.BOT, 134 to TrafficKind.HUMAN, 120 to TrafficKind.HUMAN,
        156 to TrafficKind.HUMAN, 176 to TrafficKind.AI, 138 to TrafficKind.HUMAN, 142 to TrafficKind.HUMAN,
    )

    fun initialLiveSnapshot(): TrafficLiveSnapshot {
        val bars = initialSpark.map { (rps, kind) -> TrafficLiveBar(rps, kind) }
        val stream = streamEvents.take(3).mapIndexed { index, event ->
            TrafficStreamRow(event, when (index) {
                0 -> "Baru saja"
                1 -> "2 dtk"
                else -> "4 dtk"
            })
        }
        return snapshotFrom(bars, 180, 44, 19, stream)
    }

    fun advanceLiveSnapshot(
        previous: TrafficLiveSnapshot,
        rps: Int,
        connections: Int,
        latencyMs: Int,
        nextEvent: TrafficStreamEvent,
    ): TrafficLiveSnapshot {
        val bars = previous.bars.drop(1) + TrafficLiveBar(rps, nextEvent.kind)
        val stream = listOf(
            TrafficStreamRow(nextEvent, "Baru saja"),
            previous.stream.getOrNull(0)?.let { it.copy(ageLabel = "2 dtk") },
            previous.stream.getOrNull(1)?.let { it.copy(ageLabel = "4 dtk") },
        ).filterNotNull()
        return snapshotFrom(bars, rps, connections, latencyMs, stream)
    }

    private fun snapshotFrom(
        bars: List<TrafficLiveBar>,
        rps: Int,
        connections: Int,
        latencyMs: Int,
        stream: List<TrafficStreamRow>,
    ): TrafficLiveSnapshot = TrafficLiveSnapshot(
        rps = rps,
        activeConnections = connections,
        bars = bars,
        averageRps = if (bars.isEmpty()) 0 else round(bars.sumOf { it.rps }.toDouble() / bars.size).toInt(),
        peakRps = bars.maxOfOrNull { it.rps } ?: 0,
        latencyMs = latencyMs,
        stream = stream,
    )

    val recentDetections: List<TrafficRecentDetection> = listOf(
        TrafficRecentDetection("AI Bot", "GPTBot/1.2", "20.171.207.45 \u00b7 Amerika Serikat (US)", "Baru saja", SecurityTone.DOWN, AttackLogIcon.PSYCHOLOGY),
        TrafficRecentDetection("Bot", "Googlebot/2.1", "66.249.66.12 \u00b7 Amerika Serikat (US)", "3 mnt lalu", SecurityTone.SLOW, AttackLogIcon.SMART_TOY),
        TrafficRecentDetection("Manusia", "Chrome 131 \u00b7 Android", "114.124.180.9 \u00b7 Indonesia (ID)", "5 mnt lalu", SecurityTone.NORMAL, AttackLogIcon.PERSON),
    )

    val geoOriginRows: List<Triple<String, String, SecurityTone>> = listOf(
        Triple("ID", "Indonesia", SecurityTone.NEUTRAL),
        Triple("SG", "Singapura", SecurityTone.NEUTRAL),
        Triple("US", "Amerika Serikat", SecurityTone.SLOW),
        Triple("DE", "Jerman", SecurityTone.NEUTRAL),
        Triple("NL+", "Belanda & Lainnya", SecurityTone.NORMAL),
    )

    val origins: List<GlobeOrigin> = listOf(
        GlobeOrigin("ID", -6.2, 106.8, TrafficKind.HUMAN, 5.5f),
        GlobeOrigin("SG", 1.35, 103.8, TrafficKind.HUMAN, 4.5f),
        GlobeOrigin("JP", 35.7, 139.7, TrafficKind.HUMAN, 3.8f),
        GlobeOrigin("AU", -33.9, 151.2, TrafficKind.HUMAN, 3.5f),
        GlobeOrigin("DE", 50.1, 8.7, TrafficKind.BOT, 4.2f),
        GlobeOrigin("NL", 52.4, 4.9, TrafficKind.HUMAN, 4.0f),
        GlobeOrigin("GB", 51.5, -0.1, TrafficKind.BOT, 3.5f),
        GlobeOrigin("US", 39.0, -77.5, TrafficKind.AI, 5.0f),
        GlobeOrigin("US-W", 37.3, -121.9, TrafficKind.BOT, 4.0f, showLabel = false),
        GlobeOrigin("BR", -23.5, -46.6, TrafficKind.HUMAN, 3.5f),
    )
}

/** Aksi murni konfigurasi keamanan (GeoIP, aturan IP, status AI). */
object SecurityLogic {

    val geoCountryCodes: List<String> = listOf("RU", "CN", "US", "ID")

    fun geoRule(config: SecurityConfig, code: String): GeoRule = config.geoRules[code] ?: GeoRule.ALLOW

    fun restrictedGeoCount(config: SecurityConfig): Int =
        SecurityDemo.geoCountries.count { geoRule(config, it.code).restricted }

    fun cycleGeoRule(config: SecurityConfig, code: String): SecurityConfig =
        config.copy(geoRules = config.geoRules + (code to geoRule(config, code).next()))

    /** Konfigurasi awal: geo default; aturan IP & zona contoh hanya saat demo aktif. */
    fun initialWorkingConfig(persisted: SecurityConfig, demoActive: Boolean): SecurityConfig {
        if (!demoActive) {
            return persisted.copy(geoRules = persisted.geoRules.ifEmpty { emptyMap() })
        }
        return persisted.copy(
            zones = persisted.zones.ifEmpty { demoZones() },
            ipRules = persisted.ipRules ?: SecurityDemo.seededIpRules,
            geoRules = if (persisted.geoRules.isEmpty()) SecurityDemo.defaultGeoRules else persisted.geoRules,
        )
    }

    fun demoZones(): Map<SecurityProvider, String> =
        SecurityProvider.entries.associateWith { SecurityDemo.demoCredentials(it).zoneValue }

    /** Validasi input aturan IP: IPv4 atau IPv4/CIDR (prefix 0..32). Null = valid. */
    fun validateIpRule(input: String): String? {
        val text = input.trim()
        if (text.isEmpty()) return "Masukkan IP atau CIDR"
        val parts = text.split('/')
        if (parts.size > 2) return "Format CIDR tidak valid"
        val octets = parts[0].split('.')
        if (octets.size != 4) return "Masukkan alamat IPv4 atau CIDR yang valid"
        for (part in octets) {
            if (part.isEmpty() || part.length > 3 || part.any { !it.isDigit() }) {
                return "Masukkan alamat IPv4 atau CIDR yang valid"
            }
            val value = part.toIntOrNull() ?: return "Masukkan alamat IPv4 atau CIDR yang valid"
            if (value !in 0..255) return "Oktet IP harus 0\u2013255"
        }
        if (parts.size == 2) {
            val prefix = parts[1].toIntOrNull() ?: return "Prefix CIDR harus 0\u201332"
            if (prefix !in 0..32) return "Prefix CIDR harus 0\u201332"
        }
        return null
    }

    fun addIpRule(config: SecurityConfig, action: IpRuleAction, input: String): SecurityConfig {
        val cidr = input.trim()
        val note = if (action == IpRuleAction.ALLOW) "Ditambahkan ke allowlist manual" else "Ditambahkan ke daftar blokir manual"
        val rest = (config.ipRules ?: emptyList()).filterNot { it.cidr == cidr }
        return config.copy(ipRules = listOf(IpRule(cidr, action, note)) + rest)
    }

    fun removeIpRule(config: SecurityConfig, cidr: String): SecurityConfig =
        config.copy(ipRules = (config.ipRules ?: emptyList()).filterNot { it.cidr == cidr })

    fun matchesQuery(log: AttackLog, query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        val text = listOf(log.title, log.ip, log.countryCode, log.badgeText, log.detail, log.meta, log.timeLabel)
            .joinToString(" ")
            .lowercase()
        return text.contains(q)
    }

    fun filterAttackLogs(logs: List<AttackLog>, query: String, category: AttackCategory?): List<AttackLog> =
        logs.filter { (category == null || it.category == category) && matchesQuery(it, query) }

    /** Aksi mitigasi hanya boleh aktif bila penyedia terpilih sudah terhubung (mode demo dikecualikan). */
    fun canControl(config: SecurityConfig, demoActive: Boolean = false): Boolean =
        demoActive || config.provider in config.connectedProviders
}

/** Serialisasi JSON konfigurasi keamanan lewat MiniJson; data rusak jatuh ke default. */
object SecurityConfigJson {

    fun encode(config: SecurityConfig): String = buildString {
        append('{')
        append("\"provider\":").append(MiniJson.quote(config.provider.name)).append(',')
        append("\"zones\":{")
        config.zones.entries.forEachIndexed { index, (provider, zone) ->
            if (index > 0) append(',')
            append(MiniJson.quote(provider.name)).append(':').append(MiniJson.quote(zone))
        }
        append("},")
        append("\"ddosAlert\":").append(config.ddosAlert).append(',')
        append("\"bruteForceAlert\":").append(config.bruteForceAlert).append(',')
        append("\"underAttackMode\":").append(config.underAttackMode).append(',')
        append("\"blockAiScrapers\":").append(config.blockAiScrapers).append(',')
        config.ipRules?.let { rules ->
            append("\"ipRules\":[")
            rules.forEachIndexed { index, rule ->
                if (index > 0) append(',')
                append('{')
                append("\"cidr\":").append(MiniJson.quote(rule.cidr)).append(',')
                append("\"action\":").append(MiniJson.quote(rule.action.name)).append(',')
                append("\"note\":").append(MiniJson.quote(rule.note))
                append('}')
            }
            append("],")
        }
        append("\"geoRules\":{")
        config.geoRules.entries.forEachIndexed { index, (code, rule) ->
            if (index > 0) append(',')
            append(MiniJson.quote(code)).append(':').append(MiniJson.quote(rule.name))
        }
        append("},\"connectedProviders\":[")
        config.connectedProviders.forEachIndexed { index, provider ->
            if (index > 0) append(',')
            append(MiniJson.quote(provider.name))
        }
        append("]}")
    }

    fun decode(raw: String?): SecurityConfig {
        if (raw.isNullOrBlank()) return SecurityConfig()
        return try {
            val obj = MiniJson.parse(raw).asJsonObject() ?: return SecurityConfig()
            val defaults = SecurityConfig()
            val provider = SecurityProvider.entries.firstOrNull { it.name == obj.jsonString("provider") } ?: defaults.provider
            val zones = obj["zones"].asJsonObject()?.mapNotNull { (key, value) ->
                val p = SecurityProvider.entries.firstOrNull { it.name == key } ?: return@mapNotNull null
                val zone = value as? String ?: return@mapNotNull null
                if (zone.isBlank()) null else p to zone
            }?.toMap().orEmpty()
            val ipRules = obj["ipRules"].asJsonArray()?.mapNotNull { item ->
                val rule = item.asJsonObject() ?: return@mapNotNull null
                val cidr = rule.jsonString("cidr")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val action = IpRuleAction.entries.firstOrNull { it.name == rule.jsonString("action") } ?: return@mapNotNull null
                IpRule(cidr, action, rule.jsonString("note").orEmpty())
            }
            val geoRules = obj["geoRules"].asJsonObject()?.mapNotNull { (code, value) ->
                val name = value as? String ?: return@mapNotNull null
                val rule = GeoRule.entries.firstOrNull { it.name == name } ?: return@mapNotNull null
                code to rule
            }?.toMap().orEmpty()
            val connectedProviders = obj["connectedProviders"].asJsonArray()?.mapNotNull { item ->
                val name = item as? String ?: return@mapNotNull null
                SecurityProvider.entries.firstOrNull { it.name == name }
            }?.toSet().orEmpty()
            SecurityConfig(
                provider = provider,
                zones = zones,
                ddosAlert = obj.jsonBoolean("ddosAlert") ?: defaults.ddosAlert,
                bruteForceAlert = obj.jsonBoolean("bruteForceAlert") ?: defaults.bruteForceAlert,
                underAttackMode = obj.jsonBoolean("underAttackMode") ?: defaults.underAttackMode,
                blockAiScrapers = obj.jsonBoolean("blockAiScrapers") ?: defaults.blockAiScrapers,
                ipRules = ipRules,
                geoRules = geoRules,
                connectedProviders = connectedProviders,
            )
        } catch (_: Exception) {
            SecurityConfig()
        }
    }
}

/** Ekspor log serangan ke CSV/JSON (murni Kotlin supaya bisa diuji). */
object AttackLogExport {

    fun csv(logs: List<AttackLog>): String {
        val header = "id,kategori,judul,ip,negara,badge,jenis_badge,detail,meta,waktu"
        if (logs.isEmpty()) return header
        return buildString {
            append(header).append('\n')
            logs.forEach { log ->
                append(
                    listOf(
                        log.id.toString(),
                        log.category.label,
                        log.title,
                        log.ip,
                        log.countryCode,
                        log.badgeText,
                        log.badgeKind.name,
                        log.detail,
                        log.meta,
                        log.timeLabel,
                    ).joinToString(",") { csvField(it) },
                ).append('\n')
            }
        }
    }

    fun json(logs: List<AttackLog>): String = buildString {
        append('[')
        logs.forEachIndexed { index, log ->
            if (index > 0) append(',')
            append('{')
            append("\"id\":").append(log.id).append(',')
            append("\"category\":").append(MiniJson.quote(log.category.name.lowercase())).append(',')
            append("\"title\":").append(MiniJson.quote(log.title)).append(',')
            append("\"ip\":").append(MiniJson.quote(log.ip)).append(',')
            append("\"countryCode\":").append(MiniJson.quote(log.countryCode)).append(',')
            append("\"badge\":").append(MiniJson.quote(log.badgeText)).append(',')
            append("\"badgeKind\":").append(MiniJson.quote(log.badgeKind.name)).append(',')
            append("\"detail\":").append(MiniJson.quote(log.detail)).append(',')
            append("\"meta\":").append(MiniJson.quote(log.meta)).append(',')
            append("\"time\":").append(MiniJson.quote(log.timeLabel))
            append('}')
        }
        append(']')
    }

    private fun csvField(value: String): String {
        val needsQuote = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuote) "\"${value.replace("\"", "\"\"")}\"" else value
    }
}

/** Proyeksi globe ortografis untuk globe asal pengunjung. */
object VisitorGlobe {

    const val SIZE = 240f
    const val RADIUS = 104f
    const val CENTER = 120f

    private val landBoxes: List<LandBox> = listOf(
        LandBox(50.0, 70.0, -165.0, -55.0),
        LandBox(30.0, 50.0, -125.0, -70.0),
        LandBox(15.0, 30.0, -110.0, -80.0),
        LandBox(-5.0, 12.0, -80.0, -35.0),
        LandBox(-25.0, -5.0, -70.0, -35.0),
        LandBox(-52.0, -25.0, -74.0, -55.0),
        LandBox(36.0, 70.0, -10.0, 40.0),
        LandBox(15.0, 36.0, -17.0, 50.0),
        LandBox(-34.0, 15.0, 10.0, 45.0),
        LandBox(40.0, 72.0, 40.0, 145.0),
        LandBox(20.0, 42.0, 40.0, 122.0),
        LandBox(8.0, 22.0, 72.0, 108.0),
        LandBox(-8.0, 6.0, 95.0, 140.0),
        LandBox(31.0, 44.0, 130.0, 145.0),
        LandBox(-38.0, -12.0, 114.0, 153.0),
    )

    fun isLand(lat: Double, lon: Double): Boolean {
        for (box in landBoxes) {
            if (lat in box.latMin..box.latMax && lon in box.lonMin..box.lonMax) {
                val n = sin(lat * 0.37 + lon * 0.23) + cos(lon * 0.19 - lat * 0.31)
                if (n > -0.75) return true
            }
        }
        return false
    }

    /** Titik-titik daratan (lat, lon) yang digambar di globe. */
    val landPoints: List<Pair<Double, Double>> by lazy {
        val points = ArrayList<Pair<Double, Double>>()
        var lat = -60
        while (lat <= 75) {
            val stepLon = max(5, round(5.0 / max(0.35, cos(lat * PI / 180.0))).toInt())
            var lon = -180
            while (lon < 180) {
                if (isLand(lat.toDouble(), lon.toDouble())) points += lat.toDouble() to lon.toDouble()
                lon += stepLon
            }
            lat += 5
        }
        points
    }

    fun project(lat: Double, lon: Double, rotLat: Double, rotLon: Double): GlobePoint? {
        val phi = lat * PI / 180.0
        val lam = lon * PI / 180.0
        val phi0 = rotLat * PI / 180.0
        val lam0 = rotLon * PI / 180.0
        val cosC = sin(phi0) * sin(phi) + cos(phi0) * cos(phi) * cos(lam - lam0)
        if (cosC < 0) return null
        val x = CENTER + RADIUS * cos(phi) * sin(lam - lam0)
        val y = CENTER - RADIUS * (cos(phi0) * sin(phi) - sin(phi0) * cos(phi) * cos(lam - lam0))
        return GlobePoint(x.toFloat(), y.toFloat(), cosC.toFloat())
    }

    fun normalizeLon(lon: Double): Double = ((lon + 180.0) % 360.0 + 360.0) % 360.0 - 180.0

    /** Teks koordinat globe: "08°N · 95°E". */
    fun formatCoordinate(rotLat: Double, rotLon: Double): String {
        val latVal = round(kotlin.math.abs(rotLat)).toInt().coerceAtMost(90)
        val latDir = if (rotLat >= 0) "N" else "S"
        val lonNorm = normalizeLon(rotLon)
        val lonVal = round(kotlin.math.abs(lonNorm)).toInt().coerceAtMost(180)
        val lonDir = if (lonNorm >= 0) "E" else "W"
        return "${latVal.toString().padStart(2, '0')}°$latDir \u00b7 ${lonVal.toString().padStart(2, '0')}°$lonDir"
    }
}
