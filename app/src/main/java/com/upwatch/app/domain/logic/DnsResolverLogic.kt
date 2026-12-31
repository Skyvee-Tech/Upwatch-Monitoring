package com.upwatch.app.domain.logic

/** Satu resolver DoH yang dipakai layar Cek DNS (preset atau tambahan manual). */
data class DnsResolverConfig(
    val id: String,
    val name: String,
    val address: String,
    val endpoint: String,
    val builtIn: Boolean = false,
)

/**
 * Katalog resolver bawaan + validasi/serialisasi resolver pilihan pengguna.
 * Preset hanya berisi endpoint DoH resmi yang mendukung JSON API (`application/dns-json`).
 */
object DnsResolverLogic {
    const val MAX_RESOLVERS = 6
    const val MAX_NAME_LENGTH = 32

    val PRESETS: List<DnsResolverConfig> = listOf(
        DnsResolverConfig("cloudflare", "Cloudflare", "1.1.1.1", "https://cloudflare-dns.com/dns-query", true),
        DnsResolverConfig("google", "Google DNS", "8.8.8.8", "https://dns.google/resolve", true),
        DnsResolverConfig("quad9", "Quad9", "9.9.9.9", "https://dns.quad9.net/dns-query", true),
        DnsResolverConfig("adguard", "AdGuard DNS", "94.140.14.14", "https://dns.adguard-dns.com/dns-query", true),
        DnsResolverConfig("dns0", "DNS0.EU", "193.110.81.0", "https://dns0.eu/", true),
        DnsResolverConfig("mullvad", "Mullvad DNS", "194.242.2.2", "https://dns.mullvad.net/dns-query", true),
    )

    /** Resolver aktif default: Cloudflare + Google (perilaku sebelum kustomisasi). */
    val DEFAULT_ACTIVE: List<DnsResolverConfig> = PRESETS.take(2)

    fun parse(json: String?): List<DnsResolverConfig> {
        if (json.isNullOrBlank()) return DEFAULT_ACTIVE
        return try {
            val array = MiniJson.parse(json).asJsonArray() ?: return DEFAULT_ACTIVE
            val parsed = array.mapNotNull { item ->
                val obj = item.asJsonObject() ?: return@mapNotNull null
                val id = obj.jsonString("id")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val name = obj.jsonString("name")?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                val address = obj.jsonString("address")?.trim().orEmpty()
                val url = obj.jsonString("url")?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                DnsResolverConfig(id, name, address, url, obj.jsonBoolean("builtIn") ?: false)
            }.take(MAX_RESOLVERS)
            parsed.ifEmpty { DEFAULT_ACTIVE }
        } catch (_: Exception) {
            DEFAULT_ACTIVE
        }
    }

    fun encode(resolvers: List<DnsResolverConfig>): String = buildString {
        append('[')
        resolvers.forEachIndexed { index, resolver ->
            if (index > 0) append(',')
            append('{')
            append("\"id\":").append(MiniJson.quote(resolver.id)).append(',')
            append("\"name\":").append(MiniJson.quote(resolver.name)).append(',')
            append("\"address\":").append(MiniJson.quote(resolver.address)).append(',')
            append("\"url\":").append(MiniJson.quote(resolver.endpoint)).append(',')
            append("\"builtIn\":").append(resolver.builtIn)
            append('}')
        }
        append(']')
    }

    /** Normalisasi URL endpoint; null bila bukan URL https yang valid. */
    fun normalizeEndpoint(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return null
        if (!trimmed.startsWith("https://", ignoreCase = true)) return null
        val rest = trimmed.substringAfter("https://")
        if (rest.isEmpty() || rest.startsWith("/")) return null
        val host = rest.substringBefore('/').substringBefore('?').substringBefore('#').substringBefore(':')
        if (host.isEmpty() || host.contains(' ') || host.startsWith(".") || host.endsWith(".")) return null
        return trimmed
    }

    /** Validasi form resolver manual; mengembalikan pesan error atau null bila valid. */
    fun validateCustom(name: String, address: String, endpoint: String, existing: List<DnsResolverConfig>): String? {
        val trimmedName = name.trim()
        val normalized = normalizeEndpoint(endpoint)
        return when {
            trimmedName.isEmpty() -> "Nama resolver wajib diisi."
            trimmedName.length > MAX_NAME_LENGTH -> "Nama maksimal $MAX_NAME_LENGTH karakter."
            normalized == null -> "URL endpoint harus diawali https:// dan berisi host yang valid."
            existing.size >= MAX_RESOLVERS -> "Maksimal $MAX_RESOLVERS resolver aktif."
            existing.any { it.endpoint.equals(normalized, ignoreCase = true) } -> "Resolver dengan URL itu sudah ada."
            existing.any { it.name.equals(trimmedName, ignoreCase = true) } -> "Nama resolver sudah dipakai."
            else -> {
                val addr = address.trim()
                if (addr.isNotEmpty() && addr.length > 64) "Alamat maksimal 64 karakter." else null
            }
        }
    }

    /** ID unik untuk resolver manual baru. */
    fun newCustomId(existing: List<DnsResolverConfig>): String {
        var n = 1
        while (existing.any { it.id == "custom_$n" }) n++
        return "custom_$n"
    }

    /** Tambah/timpa resolver di daftar aktif dengan batas MAX_RESOLVERS. */
    fun addOrReplace(active: List<DnsResolverConfig>, resolver: DnsResolverConfig): List<DnsResolverConfig> {
        if (active.any { it.id == resolver.id }) {
            return active.map { if (it.id == resolver.id) resolver else it }
        }
        return (active + resolver).take(MAX_RESOLVERS)
    }

    /** Toggle resolver preset/custom; minimal satu resolver aktif dipertahankan. */
    fun toggle(active: List<DnsResolverConfig>, resolver: DnsResolverConfig): List<DnsResolverConfig> {
        val exists = active.any { it.id == resolver.id }
        return when {
            exists && active.size == 1 -> active
            exists -> active.filterNot { it.id == resolver.id }
            active.size >= MAX_RESOLVERS -> active
            else -> active + resolver
        }
    }

    fun presetsBySelection(active: List<DnsResolverConfig>): List<Pair<DnsResolverConfig, Boolean>> =
        PRESETS.map { preset -> preset to active.any { it.id == preset.id } }
}
