package com.upwatch.app.domain.logic

/** Satu record jawaban DNS dari DoH JSON. */
data class DnsRecord(
    val name: String,
    val type: String,
    val ttlSeconds: Int,
    val data: String,
)

/** Hasil parse satu respons DoH (format JSON Cloudflare & Google sama). */
data class DohResponse(
    val status: Int,
    val dnssecAuthenticated: Boolean,
    val records: List<DnsRecord>,
) {
    val isNoError: Boolean get() = status == 0
    val isNxDomain: Boolean get() = status == 3

    fun recordsOf(type: String): List<DnsRecord> =
        records.filter { it.type.equals(type, ignoreCase = true) }

    fun minTtlSeconds(type: String): Int? = recordsOf(type).minOfOrNull { it.ttlSeconds }
}

/**
 * Parser DoH JSON Cloudflare (`cloudflare-dns.com/dns-query`) dan Google (`dns.google/resolve`).
 * Keduanya memakai skema sama: Status, AD, Answer[{name,type,TTL,data}] (PRD §13.1).
 */
object DohParser {
    val SUPPORTED_TYPES = listOf("A", "AAAA", "CNAME", "MX", "NS", "TXT")

    private val TYPE_NAMES = mapOf(
        1 to "A",
        2 to "NS",
        5 to "CNAME",
        15 to "MX",
        16 to "TXT",
        28 to "AAAA",
    )

    fun parse(body: String): DohResponse {
        val root = MiniJson.parse(body).asJsonObject()
            ?: throw MiniJson.ParseException("Respons DoH bukan objek JSON")
        val status = root.jsonInt("Status") ?: throw MiniJson.ParseException("Field Status tidak ada")
        val ad = root.jsonBoolean("AD") ?: false
        val answers = root["Answer"].asJsonArray().orEmpty().mapNotNull { item ->
            val obj = item.asJsonObject() ?: return@mapNotNull null
            val typeCode = obj.jsonInt("type")
            val type = typeCode?.let { TYPE_NAMES[it] } ?: obj.jsonString("type") ?: return@mapNotNull null
            val rawData = obj.jsonString("data") ?: ""
            DnsRecord(
                name = obj.jsonString("name")?.trimEnd('.') ?: "",
                type = type.uppercase(),
                ttlSeconds = obj.jsonInt("TTL") ?: 0,
                data = if (type.equals("TXT", ignoreCase = true)) unquoteTxt(rawData) else rawData,
            )
        }
        return DohResponse(status = status, dnssecAuthenticated = ad, records = answers)
    }

    /** Kode RCODE DNS jadi label singkat. */
    fun statusLabel(status: Int): String = when (status) {
        0 -> "NOERROR"
        1 -> "FORMERR"
        2 -> "SERVFAIL"
        3 -> "NXDOMAIN"
        4 -> "NOTIMP"
        5 -> "REFUSED"
        else -> "RCODE $status"
    }

    /**
     * Bandingkan dua respons untuk tipe record yang diminta (PRD §13.1: penanda
     * "Hasil berbeda antar resolver"). Status beda atau data record beda = tidak sepakat.
     */
    fun resultsDiffer(first: DohResponse, second: DohResponse, type: String): Boolean {
        if (first.status != second.status) return true
        val left = first.recordsOf(type).map { it.data }.sorted()
        val right = second.recordsOf(type).map { it.data }.sorted()
        return left != right
    }

    private fun unquoteTxt(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.length >= 2 && trimmed.startsWith('"') && trimmed.endsWith('"')) {
            return trimmed.substring(1, trimmed.length - 1).replace("\" \"", "")
        }
        return trimmed
    }
}

/** Validasi + normalisasi input host untuk Cek DNS (PRD §13.1: buang skema dan path). */
object DnsInput {
    private val IPV4_REGEX = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$")
    private val LABEL_REGEX = Regex("^[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?$")

    /** Null jika input tidak bisa jadi hostname/IP valid. */
    fun normalize(raw: String): String? {
        var value = raw.trim()
        if (value.isEmpty()) return null
        // Buang skema http(s):// atau // di depan.
        val schemeEnd = value.indexOf("://")
        if (schemeEnd >= 0) value = value.substring(schemeEnd + 3)
        value = value.substringBefore('/').substringBefore('?').substringBefore('#').trim()
        if (value.isEmpty()) return null

        // IPv6 dalam kurung siku [::1] atau polos (>= 2 titik dua); host:port cuma 1 titik dua.
        val bracketed = value.startsWith('[') && value.endsWith(']')
        if (bracketed) value = value.substring(1, value.length - 1)
        if (bracketed || value.count { it == ':' } >= 2) {
            return if (isValidIpv6(value)) value.lowercase() else null
        }
        // Hostname:port -> buang port.
        val colon = value.lastIndexOf(':')
        if (colon > 0) {
            val port = value.substring(colon + 1)
            if (port.isNotEmpty() && port.all { it.isDigit() }) value = value.substring(0, colon)
        }
        value = value.trimEnd('.')
        if (value.isEmpty() || value.length > 253) return null

        val ipv4 = IPV4_REGEX.matchEntire(value)
        if (ipv4 != null) {
            return if (ipv4.groupValues.drop(1).all { it.toInt() in 0..255 }) value else null
        }
        if (value.contains(':')) return null
        val labels = value.split('.')
        if (labels.any { it.isEmpty() || !LABEL_REGEX.matches(it) }) return null
        return value.lowercase()
    }

    private val IPV6_CHARS = Regex("^[0-9A-Fa-f:.]+$")

    private fun isValidIpv6(value: String): Boolean {
        // Cuma literal hex/kolom yang boleh diteruskan ke InetAddress supaya tidak memicu lookup DNS.
        if (!IPV6_CHARS.matches(value) || value.count { it == ':' } < 2) return false
        return try {
            java.net.InetAddress.getByName(value) is java.net.Inet6Address
        } catch (_: Exception) {
            false
        }
    }
}
