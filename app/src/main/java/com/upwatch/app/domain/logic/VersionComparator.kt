package com.upwatch.app.domain.logic

/** Bandingkan versi semver sederhana ("v1.3.0" > "1.2.0") untuk fitur pembaruan aplikasi. */
object VersionComparator {
    fun parse(version: String): List<Int> {
        val cleaned = version.trim().removePrefix("v").removePrefix("V").substringBefore('-').substringBefore('+')
        return cleaned.split('.').map { part -> part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
    }

    /** True jika [remote] lebih baru dari [current]; bagian yang tidak ada dianggap 0. */
    fun isNewer(remote: String, current: String): Boolean {
        val r = parse(remote)
        val c = parse(current)
        val size = maxOf(r.size, c.size)
        for (i in 0 until size) {
            val rv = r.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (rv != cv) return rv > cv
        }
        return false
    }

    /** Versi untuk ditampilkan tanpa awalan "v": "v1.3.0" -> "1.3.0". */
    fun display(version: String): String = version.trim().removePrefix("v").removePrefix("V")
}
