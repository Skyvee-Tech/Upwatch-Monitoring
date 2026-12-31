package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.SslInfo
import java.security.cert.X509Certificate

/** Health sertifikat SSL berdasarkan sisa hari; tidak pernah mengubah status monitor (PRD §8.6). */
enum class SslHealth { VALID, EXPIRING, EXPIRED }

/** Perhitungan SSL murni agar bisa dites tanpa Android/OkHttp. */
object SslEvaluator {
    const val DAY_MS = 24L * 60L * 60L * 1_000L

    /** Sisa hari penuh; sertifikat yang sudah lewat bernilai negatif. */
    fun daysLeft(notAfterMillis: Long, nowMillis: Long): Int =
        Math.floorDiv(notAfterMillis - nowMillis, DAY_MS).toInt()

    fun health(daysLeft: Int, warnDays: Int): SslHealth = when {
        daysLeft < 0 -> SslHealth.EXPIRED
        daysLeft <= warnDays -> SslHealth.EXPIRING
        else -> SslHealth.VALID
    }
}

/** Ambil nama penerbit dari X.509 (CN diutamakan, fallback O, lalu DN mentah). */
fun X509Certificate.sslInfoFor(protocol: String?): SslInfo = SslInfo(
    notAfterMs = notAfter.time,
    issuer = parseCertificateIssuer(issuerX500Principal?.name ?: ""),
    protocol = protocol,
)

/** Parse DN RFC 2253 sederhana: "CN=Let's Encrypt (R3),O=..." -> "Let's Encrypt (R3)". */
fun parseCertificateIssuer(dn: String): String {
    val parts = dn.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    fun valueOf(prefix: String): String? = parts
        .firstOrNull { it.startsWith(prefix, ignoreCase = true) }
        ?.substring(prefix.length)
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
    return valueOf("CN=") ?: valueOf("O=") ?: dn.ifBlank { "Tidak diketahui" }
}

/** SSL dianggap relevan hanya untuk monitor HTTPS yang menyalakan cek sertifikat. */
fun Monitor.shouldReadSsl(): Boolean = isHttps && checkSsl
