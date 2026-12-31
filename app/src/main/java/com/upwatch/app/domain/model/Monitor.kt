package com.upwatch.app.domain.model

/**
 * Model domain satu monitor; field-nya cermin MonitorEntity (PRD §6) tapi sudah bertipe enum.
 * `currentStatus` adalah status tersimpan; status tampilan PAUSED dihitung dari `isActive`.
 */
data class Monitor(
    val id: Long = 0L,
    val name: String,
    val type: MonitorType,
    val target: String,
    val httpMethod: HttpMethod = HttpMethod.GET,
    val intervalMinutes: Int = 15,
    // Satuan interval kanonik (1..86400 detik); intervalMinutes dipertahankan untuk ekspor & data lama.
    val intervalSeconds: Int = intervalMinutes * 60,
    val timeoutMs: Int = 10_000,
    val expectedStatusMin: Int = 200,
    val expectedStatusMax: Int = 399,
    val keyword: String? = null,
    val slowThresholdMs: Int = 2_000,
    val failureThreshold: Int = 1,
    val ignoreSslErrors: Boolean = false,
    val isActive: Boolean = true,
    val currentStatus: MonitorStatus = MonitorStatus.UNKNOWN,
    val consecutiveFailures: Int = 0,
    val lastCheckedAt: Long? = null,
    val lastStatusChangeAt: Long? = null,
    val lastResponseTimeMs: Int? = null,
    val sortOrder: Int = 0,
    val createdAt: Long = 0L,
    // Tambahan v2.
    val deviceKind: DeviceKind = DeviceKind.WEBSITE_API,
    val groupId: Long? = null,
    val checkSsl: Boolean = true,
    val sslWarnDays: Int = 14,
    val sslNotAfter: Long? = null,
    val sslIssuer: String? = null,
    val sslCheckedAt: Long? = null,
    val sslProtocol: String? = null,
    // Ikon kustom dari galeri (path file di filesDir/monitor_icons); null = ikon vektor bawaan.
    val customIconPath: String? = null,
) {
    val isHttps: Boolean
        get() = type == MonitorType.HTTP && target.startsWith("https://", ignoreCase = true)
}
