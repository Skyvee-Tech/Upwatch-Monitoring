package com.upwatch.app.domain.model

/** Tipe kejadian di feed Notifikasi (PRD §6). */
enum class AlertType { DOWN, RECOVERED, SLOW, BACK_TO_NORMAL, SSL_EXPIRING, SSL_EXPIRED }

/** Satu baris feed peringatan; tetap ada walau monitor dihapus (snapshot nama). */
data class AlertEvent(
    val id: Long = 0L,
    val monitorId: Long? = null,
    val monitorName: String,
    val type: AlertType,
    val title: String,
    val message: String,
    val timestamp: Long,
    val isRead: Boolean = false,
)
