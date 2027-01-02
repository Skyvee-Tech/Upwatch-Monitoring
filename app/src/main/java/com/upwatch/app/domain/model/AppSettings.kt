package com.upwatch.app.domain.model

/** Pilihan tema tampilan (PRD §6 & §11.1); default DARK. */
enum class ThemeMode {
    SYSTEM,
    DARK,
    LIGHT,
    ;

    /** Tentukan gelap/terang akhir; [systemInDarkTheme] cuma dipakai mode SYSTEM. */
    fun isDark(systemInDarkTheme: Boolean): Boolean = when (this) {
        SYSTEM -> systemInDarkTheme
        DARK -> true
        LIGHT -> false
    }
}

/** Nilai yang diizinkan PRD §6 buat interval default, interval live mode, dan retensi. */
object SettingsOptions {
    val DefaultIntervalMinutes: List<Int> = listOf(15, 30, 60, 180)
    val LiveModeIntervalSec: List<Int> = listOf(30, 60)
    val RetentionDays: List<Int> = listOf(7, 14, 30, 90)
    const val NAV_OPACITY_MIN = 30
    const val NAV_OPACITY_MAX = 100
}

/** Semua setting aplikasi PRD §6; default mengikuti PRD. */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val defaultIntervalMinutes: Int = 15,
    // Satuan kanonik untuk UI v2 (bisa 1 detik); defaultIntervalMinutes dipertahankan untuk UI lama.
    val defaultIntervalSeconds: Int = defaultIntervalMinutes * 60,
    val liveModeEnabled: Boolean = false,
    val liveModeIntervalSec: Int = 30,
    val notifyOnDown: Boolean = true,
    val notifyOnRecovery: Boolean = true,
    val notifyOnSlow: Boolean = false,
    val retentionDays: Int = 30,
    val onboardingDone: Boolean = false,
    val lastCleanupAt: Long = 0L,
    // Tema & warna lanjutan (PRD §11).
    val amoled: Boolean = false,
    val dynamicColor: Boolean = false,
    val accentArgb: Long = 0xFFE5333AL,
    val savedCustomColors: List<Long> = emptyList(),
    val statusNormalArgb: Long? = null,
    val statusSlowArgb: Long? = null,
    val statusDownArgb: Long? = null,
    val statusPausedArgb: Long? = null,
    val colorBlindSafe: Boolean = false,
    // Notifikasi & saluran (PRD §6, §9.4).
    val notifyOnSsl: Boolean = true,
    val telegramEnabled: Boolean = false,
    val telegramChatId: String = "",
    val webhookEnabled: Boolean = false,
    val webhookUrl: String = "",
    val webhookHeaderName: String = "",
    // Notifikasi: tembus mode Prioritas (butuh izin Akses Jangan Ganggu).
    val bypassDnd: Boolean = false,
    // Tampilan: latar belakang bawaan, ikon launcher, dan efek visual.
    val backgroundId: String = "plain",
    // Dinaikkan tiap foto latar kustom diganti supaya bitmap di-decode ulang.
    val backgroundUpdatedAt: Long = 0L,
    val launcherIconId: String = "default",
    val reduceEffects: Boolean = false,
    // 30..100; hanya memengaruhi isian kaca pada dock navigasi bawah.
    val navOpacityPercent: Int = 100,
    // Cek DNS kustom (JSON array resolver {id,name,url}).
    val dnsResolversJson: String = "",
    // Lain-lain.
    val lastUpdateCheckAt: Long = 0L,
    // Keamanan (Integrasi Keamanan, Keamanan Server, Analisis Trafik, Log Serangan).
    val securityConfig: SecurityConfig = SecurityConfig(),
) {
    val notificationSettings: NotificationSettings
        get() = NotificationSettings(
            notifyOnDown = notifyOnDown,
            notifyOnRecovery = notifyOnRecovery,
            notifyOnSlow = notifyOnSlow,
        )
}
