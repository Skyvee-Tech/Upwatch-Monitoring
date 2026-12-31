package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.CheckResult

/** Penghitung uptime murni (PRD §6 & §11): sukses / total check × 100, null kalau belum ada data. */
object UptimeCalculator {
    fun uptimePercent(results: List<CheckResult>): Double? {
        if (results.isEmpty()) return null
        val successCount = results.count { it.isSuccess }
        return successCount * 100.0 / results.size
    }
}
