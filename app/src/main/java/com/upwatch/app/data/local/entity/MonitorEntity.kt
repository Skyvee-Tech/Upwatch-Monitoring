package com.upwatch.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Tabel monitor sesuai PRD §6; enum disimpan sebagai String supaya schema DB stabil. */
@Entity(tableName = "monitors")
data class MonitorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val type: String,
    val target: String,
    val httpMethod: String = "GET",
    val intervalMinutes: Int = 15,
    val intervalSeconds: Int = intervalMinutes * 60,
    val timeoutMs: Int = 10_000,
    val expectedStatusMin: Int = 200,
    val expectedStatusMax: Int = 399,
    val keyword: String? = null,
    val slowThresholdMs: Int = 2_000,
    val failureThreshold: Int = 1,
    val ignoreSslErrors: Boolean = false,
    val isActive: Boolean = true,
    val currentStatus: String = "UNKNOWN",
    val consecutiveFailures: Int = 0,
    val lastCheckedAt: Long? = null,
    val lastStatusChangeAt: Long? = null,
    val lastResponseTimeMs: Int? = null,
    val sortOrder: Int = 0,
    val createdAt: Long = 0L,
    // Kolom v2 (PRD §6).
    val deviceKind: String = "WEBSITE_API",
    val groupId: Long? = null,
    val checkSsl: Boolean = true,
    val sslWarnDays: Int = 14,
    val sslNotAfter: Long? = null,
    val sslIssuer: String? = null,
    val sslCheckedAt: Long? = null,
    val sslProtocol: String? = null,
    val customIconPath: String? = null,
)
