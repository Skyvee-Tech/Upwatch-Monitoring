package com.upwatch.app.domain.model

/** Penyedia keamanan yang didukung layar Integrasi Keamanan dan Keamanan Server. */
enum class SecurityProvider(
    val displayName: String,
    val providerSubtitle: String,
    val zoneLabel: String,
    val tokenLabel: String,
    val zonePlaceholder: String,
    val tokenPlaceholder: String,
) {
    CLOUDFLARE("Cloudflare", "Cloudflare WAF", "Cloudflare Zone ID", "API Token (Read-Only)", "Zone ID Cloudflare", "Token API baca-saja"),
    AWS_WAF("AWS WAF", "AWS WAF v2", "AWS WAF WebACL ARN", "IAM Access Key (Read-Only)", "arn:aws:wafv2:...", "IAM Access Key"),
    SUCURI("Sucuri", "Sucuri CloudProxy", "Sucuri API Key", "API Secret", "sc_live_...", "API Secret"),
    FAIL2BAN("Fail2ban", "Fail2ban Agent", "Endpoint Agen Fail2ban", "Bearer Token Agen", "https://host:9191/f2b", "Bearer token agen"),
    ;

    /** Kunci SecretStore untuk token/secret penyedia ini. */
    val secretKey: String get() = "security_token_${name.lowercase()}"
}

/** Aksi GeoIP per negara; siklus tombol: Izinkan -> Tantangan -> Diblokir -> Izinkan. */
enum class GeoRule(val label: String) {
    ALLOW("Izinkan"),
    CHALLENGE("Tantangan"),
    BLOCK("Diblokir"),
    ;

    fun next(): GeoRule = when (this) {
        ALLOW -> CHALLENGE
        CHALLENGE -> BLOCK
        BLOCK -> ALLOW
    }

    val restricted: Boolean get() = this != ALLOW
}

/** Jenis aturan IP manual. */
enum class IpRuleAction(val ruleLabel: String) {
    BLOCK("Diblokir"),
    ALLOW("Allowlist"),
}

/** Satu aturan IP/CIDR yang disimpan user (lokal sampai dikirim ke penyedia). */
data class IpRule(
    val cidr: String,
    val action: IpRuleAction,
    val note: String,
)

/**
 * Konfigurasi keamanan yang persisten di DataStore (JSON).
 * Token API tidak disimpan di sini, melainkan di SecretStore (Keystore).
 * [ipRules] null berarti belum pernah diatur; daftar kosong berarti sengaja dikosongkan.
 */
data class SecurityConfig(
    val provider: SecurityProvider = SecurityProvider.CLOUDFLARE,
    val zones: Map<SecurityProvider, String> = emptyMap(),
    val ddosAlert: Boolean = true,
    val bruteForceAlert: Boolean = true,
    val underAttackMode: Boolean = false,
    val blockAiScrapers: Boolean = false,
    val ipRules: List<IpRule>? = null,
    val geoRules: Map<String, GeoRule> = emptyMap(),
    /** Penyedia yang sudah lolos uji koneksi nyata dan konfigurasinya tersimpan. */
    val connectedProviders: Set<SecurityProvider> = emptySet(),
)

/** Warna semantik untuk angka/label keamanan. */
enum class SecurityTone { NEUTRAL, NORMAL, SLOW, DOWN }

/** Data keamanan satu penyedia untuk layar Keamanan Server (sumber: DemoData di build debug). */
data class ProviderSecuritySnapshot(
    val provider: SecurityProvider,
    val connectionLabel: String,
    val blocked24h: String,
    val mitigationRate: String,
    val ddosValue: String,
    val ddosUnit: String,
    val bruteValue: String,
    val bruteUnit: String,
    val wafValue: String,
    val wafUnit: String,
    val rateLimitValue: String,
    val rateLimitUnit: String,
    val vectorDdos: String,
    val vectorBrute: String,
    val vectorSqli: String,
    val bars: List<Int>,
    val spikes: Set<Int>,
)

/** Negara pada kontrol GeoIP. */
data class GeoCountry(
    val code: String,
    val title: String,
    val detail: String,
)

enum class AttackCategory(val label: String) {
    DDOS("DDoS"),
    BRUTE("Brute"),
    WAF("WAF"),
    BOT("Bot"),
}

enum class LogBadgeKind { BLOCKED, CHALLENGE, RATE_LIMIT, MONITORED }

enum class AttackLogIcon { PSYCHOLOGY, WARNING, SCHEDULE, SMART_TOY, SECURITY, LOCK, CHECK_CIRCLE, PERSON }

/** Satu baris log serangan; [isAiLog] menandai baris yang badge-nya ikut status blokir AI. */
data class AttackLog(
    val id: Int,
    val category: AttackCategory,
    val isAiLog: Boolean,
    val title: String,
    val ip: String,
    val countryCode: String,
    val badgeText: String,
    val badgeKind: LogBadgeKind,
    val detail: String,
    val meta: String,
    val timeLabel: String,
    val icon: AttackLogIcon,
    val titleTone: SecurityTone,
)

data class AttackLogSummary(
    val total: String,
    val blocked: String,
    val challenge: String,
)

enum class LogExportFormat(val label: String, val mimeType: String) {
    CSV("CSV", "text/csv"),
    JSON("JSON", "application/json"),
}

/** Baris ringkas log di Keamanan Server ("Log Serangan & Mitigasi"). */
data class SecurityPreviewLog(
    val label: String,
    val ip: String,
    val subtitle: String,
    val timeLabel: String,
    val tone: SecurityTone,
    val icon: AttackLogIcon,
)

enum class TrafficRange(val label: String) {
    HOUR("1J"),
    DAY("24J"),
    WEEK("7H"),
    MONTH("30H"),
}

/** Data agregat trafik demo untuk satu rentang waktu. */
data class TrafficRangeStats(
    val total: String,
    val uniqueIps: String,
    val humanPercent: Int,
    val botPercent: Int,
    val aiPercent: Int,
    val humanCount: String,
    val botCount: String,
    val aiCount: String,
    val geoValues: List<String>,
    val geoPercents: List<Int>,
)

enum class TrafficKind { HUMAN, BOT, AI }

data class TrafficLiveBar(val rps: Int, val kind: TrafficKind)

data class TrafficStreamEvent(
    val kind: TrafficKind,
    val ipLabel: String,
    val endpoint: String,
    val code: String,
    val codeTone: SecurityTone,
)

data class TrafficStreamRow(
    val event: TrafficStreamEvent,
    val ageLabel: String,
)

data class TrafficLiveSnapshot(
    val rps: Int,
    val activeConnections: Int,
    val bars: List<TrafficLiveBar>,
    val averageRps: Int,
    val peakRps: Int,
    val latencyMs: Int,
    val stream: List<TrafficStreamRow>,
)

/** Deteksi pengunjung terbaru di Analisis Trafik. */
data class TrafficRecentDetection(
    val label: String,
    val agent: String,
    val origin: String,
    val timeLabel: String,
    val tone: SecurityTone,
    val icon: AttackLogIcon,
)

/** Titik asal pengunjung pada globe ortografis. */
data class GlobeOrigin(
    val code: String,
    val lat: Double,
    val lon: Double,
    val kind: TrafficKind,
    val radius: Float,
    val showLabel: Boolean = true,
)

/** Kotak daratan sederhana untuk menghasilkan titik-titik benua di globe. */
data class LandBox(
    val latMin: Double,
    val latMax: Double,
    val lonMin: Double,
    val lonMax: Double,
)
