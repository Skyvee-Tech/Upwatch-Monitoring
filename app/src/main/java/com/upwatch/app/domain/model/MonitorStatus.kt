package com.upwatch.app.domain.model

/**
 * Status hasil evaluasi check (PRD §8.4).
 * PAUSED sengaja nggak ada di sini karena dihitung saat tampil dari `isActive == false` (§8.5).
 */
enum class MonitorStatus { UNKNOWN, UP, DEGRADED, DOWN }
