package com.upwatch.app.domain.logic

/** Satu hasil probe publik untuk Cek Status Global (PRD §13.3). Tidak pernah dipalsukan. */
data class GlobalProbe(
    val nodeCode: String,
    val country: String,
    val city: String,
    val success: Boolean,
    val latencyMs: Double?,
    val statusLabel: String? = null,
)

/** Kesimpulan Cek Status Global; teks Indonesia siap tampil. */
enum class GlobalVerdict(val title: String) {
    DOWN_FOR_EVERYONE("Down untuk semua orang"),
    REGIONAL("Gangguan regional"),
    LOCAL_NETWORK("Normal dari luar, masalahnya mungkin di jaringan kamu"),
    NORMAL("Normal"),
    NO_DATA("Data belum tersedia"),
}

/** Aturan verdict murni (PRD §13.3), wajib di-unit-test. */
object GlobalVerdictEvaluator {
    const val DOWN_RATIO_THRESHOLD = 0.7

    /**
     * @param probes hasil semua lokasi probe global.
     * @param localSuccess hasil cek dari perangkat ini; null kalau cek lokal belum/tidak jalan.
     */
    fun evaluate(probes: List<GlobalProbe>, localSuccess: Boolean?): GlobalVerdict {
        if (probes.isEmpty()) return GlobalVerdict.NO_DATA
        val failed = probes.count { !it.success }
        val ratio = failed.toDouble() / probes.size
        return when {
            ratio >= DOWN_RATIO_THRESHOLD -> GlobalVerdict.DOWN_FOR_EVERYONE
            failed > 0 -> GlobalVerdict.REGIONAL
            localSuccess == false -> GlobalVerdict.LOCAL_NETWORK
            else -> GlobalVerdict.NORMAL
        }
    }

    /** Kalimat ringkas di kartu kesimpulan, mis. "gagal dari perangkat Anda dan 5 dari 5 lokasi pengecekan global." */
    fun summary(verdict: GlobalVerdict, host: String, localSuccess: Boolean?, probes: List<GlobalProbe>): String {
        val failed = probes.count { !it.success }
        val total = probes.size
        return when (verdict) {
            GlobalVerdict.DOWN_FOR_EVERYONE ->
                "$host gagal dari perangkat Anda dan $failed dari $total lokasi pengecekan global."
            GlobalVerdict.REGIONAL ->
                "$host gagal di $failed dari $total lokasi global. Kemungkinan gangguan regional atau filter jaringan."
            GlobalVerdict.LOCAL_NETWORK ->
                "Semua $total lokasi global bisa mengakses $host, tetapi perangkat Anda gagal. Coba cek koneksi atau DNS lokal."
            GlobalVerdict.NORMAL ->
                "$host dapat diakses dari semua $total lokasi pengecekan global."
            GlobalVerdict.NO_DATA -> "Belum ada data lokasi yang bisa ditarik."
        }
    }

    /** Rata-rata latensi probe yang sukses; null kalau tidak ada yang sukses. */
    fun averageLatencyMs(probes: List<GlobalProbe>): Double? {
        val values = probes.mapNotNull { it.latencyMs }.takeIf { it.isNotEmpty() } ?: return null
        return values.average()
    }
}
