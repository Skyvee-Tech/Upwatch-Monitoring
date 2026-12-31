package com.upwatch.app.domain.model

/** Statistik waktu respons check sukses dalam satu jendela waktu (PRD §6). */
data class ResponseStats(
    val averageMs: Double,
    val minMs: Int,
    val maxMs: Int,
    val p95Ms: Int,
)
