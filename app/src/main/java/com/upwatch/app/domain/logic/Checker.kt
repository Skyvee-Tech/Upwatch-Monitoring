package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.Monitor

/** Kontrak satu pengecek target; HttpChecker dan TcpChecker sama-sama implement ini. */
interface Checker {
    suspend fun check(monitor: Monitor): CheckResult
}
