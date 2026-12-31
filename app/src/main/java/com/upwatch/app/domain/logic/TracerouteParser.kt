package com.upwatch.app.domain.logic

/** Balasan satu probe `ping -c 1 -t <ttl>`. */
data class PingReply(
    val address: String?,
    val rttMs: Double?,
    val reachedTarget: Boolean,
    val timedOut: Boolean,
    val note: String? = null,
)

/** Parser output biner `ping` sistem untuk traceroute per TTL (PRD §13.2). */
object TracerouteParser {
    private val TARGET_IP_REGEX = Regex("""^PING\s+\S+\s*\(([^)]+)\)""", RegexOption.MULTILINE)
    private val BYTES_FROM_REGEX = Regex("""bytes from\s+([^\s]+)""")
    private val FROM_REGEX = Regex("""^\s*From\s+([^\s]+?):?\s+icmp_seq=""", RegexOption.MULTILINE)
    private val TIME_REGEX = Regex("""time\s*[=<]\s*([0-9]+(?:\.[0-9]+)?)\s*ms""", RegexOption.IGNORE_CASE)
    private val PING_HEADER_REGEX = Regex("""^PING\s+""", RegexOption.MULTILINE)

    /** IP tujuan dari baris `PING host (1.2.3.4) 56(84) bytes of data.` */
    fun parseTargetIp(output: String): String? =
        TARGET_IP_REGEX.find(output)?.groupValues?.getOrNull(1)?.trim()

    /** Output dikenali sebagai keluaran ping yang wajar (bukan pesan usage/flag tak dikenal). */
    fun looksLikePingOutput(output: String): Boolean =
        PING_HEADER_REGEX.containsMatchIn(output) ||
            output.contains("bytes from", ignoreCase = true) ||
            output.contains("packet loss", ignoreCase = true)

    /**
     * Parse balasan probe. Null berarti hop tidak membalas (timeout / `*`).
     * `From <ip> ... Time to live exceeded` menghasilkan alamat router tanpa RTT.
     */
    fun parseReply(output: String, targetIp: String? = parseTargetIp(output)): PingReply? {
        val timeMatch = TIME_REGEX.find(output)
        val rtt = timeMatch?.groupValues?.getOrNull(1)?.toDoubleOrNull()
        val bytesMatch = BYTES_FROM_REGEX.find(output)
        if (bytesMatch != null) {
            val address = normalizeAddress(bytesMatch.groupValues[1])
            val reached = targetIp != null && address == targetIp
            return PingReply(
                address = address,
                rttMs = rtt,
                reachedTarget = reached,
                timedOut = false,
                note = null,
            )
        }
        val fromMatch = FROM_REGEX.find(output)
        if (fromMatch != null) {
            val address = normalizeAddress(fromMatch.groupValues[1])
            val lower = output.lowercase()
            val note = when {
                lower.contains("time to live exceeded") -> "Time to live exceeded"
                lower.contains("destination host unreachable") -> "Destination Host Unreachable"
                lower.contains("destination net unreachable") -> "Destination Net Unreachable"
                lower.contains("destination port unreachable") -> "Destination Port Unreachable"
                lower.contains("unreachable") -> "Unreachable"
                else -> null
            }
            return PingReply(
                address = address,
                rttMs = null,
                reachedTarget = false,
                timedOut = false,
                note = note,
            )
        }
        // Baris khusus toybox/iputils: "ping: sendto: ..." atau "100% packet loss" → tidak ada balasan.
        if (output.contains("packet loss", ignoreCase = true) ||
            output.contains("no answer yet", ignoreCase = true) ||
            output.contains("Network is unreachable", ignoreCase = true)
        ) {
            return PingReply(
                address = null,
                rttMs = null,
                reachedTarget = false,
                timedOut = true,
                note = "Timeout",
            )
        }
        return null
    }

    /** Ambil RTT dari teks `time=12.3 ms` / `time<1ms`; null kalau tidak ada. */
    fun parseRttMs(text: String): Double? =
        TIME_REGEX.find(text)?.groupValues?.getOrNull(1)?.toDoubleOrNull()

    // Alamat dari "From 192.168.1.1:" atau IPv6 "2606:...:1:" — buang titik dua penutup.
    private fun normalizeAddress(raw: String): String = raw.trim().trimEnd(':').trim('[', ']')
}
