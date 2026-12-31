package com.upwatch.app.domain.model

/**
 * Model domain satu insiden (cermin IncidentEntity PRD §6).
 * `endedAt == null` artinya insiden masih berlangsung; `reason` = errorType pemicu.
 */
data class Incident(
    val id: Long = 0L,
    val monitorId: Long,
    val startedAt: Long,
    val endedAt: Long? = null,
    val reason: String,
)
