package com.upwatch.app.domain.model

/** Flag notifikasi dari Pengaturan (PRD §8.4); default mengikuti PRD: down & pulih aktif, lambat mati. */
data class NotificationSettings(
    val notifyOnDown: Boolean = true,
    val notifyOnRecovery: Boolean = true,
    val notifyOnSlow: Boolean = false,
)
