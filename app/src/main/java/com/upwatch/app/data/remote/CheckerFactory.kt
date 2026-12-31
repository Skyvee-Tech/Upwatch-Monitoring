package com.upwatch.app.data.remote

import com.upwatch.app.domain.logic.Checker
import com.upwatch.app.domain.model.MonitorType

/** Memilih checker yang tepat berdasarkan tipe monitor (HTTP atau TCP). */
class CheckerFactory(
    private val httpChecker: Checker,
    private val tcpChecker: Checker,
) {
    fun create(type: MonitorType): Checker = when (type) {
        MonitorType.HTTP -> httpChecker
        MonitorType.TCP -> tcpChecker
    }
}
