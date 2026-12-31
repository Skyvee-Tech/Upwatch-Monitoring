package com.upwatch.app.data.remote

import com.upwatch.app.domain.logic.Checker
import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.Monitor
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Checker TCP port sesuai PRD §8.3: connect dengan timeout monitor, ukur waktu connect, lalu tutup socket. */
class TcpChecker(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = { System.currentTimeMillis() },
) : Checker {

    override suspend fun check(monitor: Monitor): CheckResult = withContext(ioDispatcher) {
        val timestamp = clock()
        val address = parseTarget(monitor.target)
            ?: return@withContext CheckResult(
                timestamp = timestamp,
                isSuccess = false,
                errorType = CheckErrorType.UNKNOWN,
                errorMessage = "Format target TCP harus host:port",
            )

        val startNanos = System.nanoTime()
        try {
            // Socket.use() memastikan socket ketutup baik saat sukses maupun error.
            Socket().use { socket ->
                socket.connect(address, monitor.timeoutMs.coerceAtLeast(1))
            }
            val elapsed = ((System.nanoTime() - startNanos) / 1_000_000L).toInt().coerceAtLeast(0)
            CheckResult(
                timestamp = timestamp,
                isSuccess = true,
                responseTimeMs = elapsed,
            )
        } catch (e: IOException) {
            val info = classifyNetworkError(e, monitor.timeoutMs)
            CheckResult(
                timestamp = timestamp,
                isSuccess = false,
                errorType = info.type,
                errorMessage = info.message,
            )
        }
    }

    // Pisah host dan port dari belakang supaya IPv6 seperti [::1]:8080 tetap kebaca.
    private fun parseTarget(target: String): InetSocketAddress? {
        val separator = target.lastIndexOf(':')
        if (separator <= 0 || separator == target.lastIndex) return null
        val rawHost = target.substring(0, separator)
        val host = rawHost.removePrefix("[").removeSuffix("]")
        val port = target.substring(separator + 1).toIntOrNull() ?: return null
        if (host.isBlank() || port !in 1..65535) return null
        return try {
            InetSocketAddress(host, port)
        } catch (e: IllegalArgumentException) {
            null
        }
    }
}
