package com.upwatch.app.domain.model

/** Pilihan latar belakang bawaan aplikasi (digambar prosedural di Compose, statis). */
enum class AppBackgroundOption(
    val id: String,
    val label: String,
    val description: String,
) {
    PLAIN("plain", "Polos", "Warna latar bawaan tema"),
    AURORA("aurora", "Aurora", "Cahaya lembut di sudut layar"),
    GRID("grid", "Kisi", "Garis kisi halus"),
    WAVES("waves", "Ombak", "Gelombang bertumpuk"),
    DOTS("dots", "Titik", "Pola titik teratur"),
    CUSTOM("custom", "Foto", "Pilih foto dari galeri"),
    ;

    companion object {
        fun fromId(id: String?): AppBackgroundOption =
            entries.firstOrNull { it.id == id } ?: PLAIN
    }
}

/** Pilihan ikon launcher bawaan; aliasClassName null berarti activity utama. */
enum class LauncherIconOption(
    val id: String,
    val label: String,
    val description: String,
    val aliasSuffix: String?,
) {
    DEFAULT("default", "Default", "Ikon standar UpWatch", null),
    MONOKROM("monokrom", "Monokrom", "Siluet putih di latar gelap", ".MainActivityMonokrom"),
    MERAH("merah", "Merah", "Latar merah khas UpWatch", ".MainActivityMerah"),
    SIAN("sian", "Sian", "Latar sian terang", ".MainActivitySian"),
    MALAM("malam", "Malam", "Latar biru malam", ".MainActivityMalam"),
    ;

    companion object {
        fun fromId(id: String?): LauncherIconOption =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}
