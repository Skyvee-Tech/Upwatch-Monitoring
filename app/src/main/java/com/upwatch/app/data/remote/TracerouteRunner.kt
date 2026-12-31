package com.upwatch.app.data.remote

import com.upwatch.app.domain.logic.PingReply
import com.upwatch.app.domain.logic.TracerouteParser
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.suspendCancellableCoroutine

/** Satu hop traceroute untuk ditampilkan di UI. */
data class TracerouteHop(
    val ttl: Int,
    val address: String?,
    val rttMs: Double?,
    val reachedTarget: Boolean,
    val note: String? = null,
) {
    val timedOut: Boolean get() = address == null
}

/** Perangkat/ROM tidak mendukung biner ping yang bisa diparse (PRD §13.2). */
class TracerouteUnsupportedException : Exception("Perangkat ini belum mendukung traceroute")

/** Host tujuan tidak bisa di-resolve / ping menolak target. */
class TracerouteTargetException(message: String) : Exception(message)

/**
 * Traceroute eksperimental tanpa root: jalankan `ping -c 1 -W <detik> -t <ttl> <host>`
 * berurutan TTL 1..30, berhenti saat tujuan membalas. Satu percobaan ulang per hop.
 */
@Singleton
class TracerouteRunner @Inject constructor() {

    fun trace(
        host: String,
        maxHops: Int = MAX_HOPS,
        waitSeconds: Int = 2,
    ): Flow<TracerouteHop> = flow {
        val cleanHost = host.trim().removePrefix("http://").removePrefix("https://").substringBefore('/')
        if (cleanHost.isBlank()) throw TracerouteTargetException("Host tidak valid")
        var targetIp: String? = if (isIpLiteral(cleanHost)) cleanHost else null
        var sawAnyValidOutput = false

        for (ttl in 1..maxHops) {
            currentCoroutineContext().ensureActive()
            var reply: PingReply? = null
            var lastOutput = ""
            var launchFailed = false
            // Maksimal 2 percobaan (1 percobaan ulang) hanya bila hop tidak membalas.
            for (attempt in 0 until 2) {
                currentCoroutineContext().ensureActive()
                val run = runPing(cleanHost, ttl, waitSeconds)
                launchFailed = run.launchFailed
                lastOutput = run.output
                if (run.launchFailed) break
                if (run.output.contains("bad address", ignoreCase = true) ||
                    run.output.contains("unknown host", ignoreCase = true) ||
                    run.output.contains("Name or service not known", ignoreCase = true)
                ) {
                    throw TracerouteTargetException("Host tidak ditemukan")
                }
                val recognized = TracerouteParser.looksLikePingOutput(run.output)
                if (recognized) sawAnyValidOutput = true
                if (targetIp == null) targetIp = TracerouteParser.parseTargetIp(run.output)
                reply = TracerouteParser.parseReply(run.output, targetIp)
                if (reply != null && !reply.timedOut) break
                if (!recognized && ttl == 1) break
            }

            // Hop pertama tidak menghasilkan output ping yang dikenali -> biner tidak didukung.
            if (ttl == 1 && (launchFailed || (!sawAnyValidOutput && reply == null))) {
                throw TracerouteUnsupportedException()
            }

            val hop = if (reply == null || reply.timedOut) {
                TracerouteHop(ttl = ttl, address = null, rttMs = null, reachedTarget = false, note = null)
            } else {
                TracerouteHop(
                    ttl = ttl,
                    address = reply.address,
                    rttMs = reply.rttMs,
                    reachedTarget = reply.reachedTarget,
                    note = reply.note,
                )
            }
            emit(hop)
            if (hop.reachedTarget) break
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun runPing(host: String, ttl: Int, waitSeconds: Int): PingRun =
        suspendCancellableCoroutine { continuation ->
            val process = try {
                ProcessBuilder(
                    "ping", "-c", "1", "-W", waitSeconds.toString(), "-t", ttl.toString(), host,
                ).redirectErrorStream(true).start()
            } catch (_: IOException) {
                continuation.resume(PingRun(launchFailed = true, output = ""))
                return@suspendCancellableCoroutine
            }
            continuation.invokeOnCancellation { runCatching { process.destroyForcibly() } }
            // Watcher terpisah supaya waitFor bisa dibatasi dan proses dimatikan saat cancel.
            val watcher = Thread {
                try {
                    val finished = process.waitFor((waitSeconds + 3).toLong(), TimeUnit.SECONDS)
                    if (!finished) {
                        process.destroyForcibly()
                        if (continuation.isActive) {
                            continuation.resume(PingRun(launchFailed = false, output = ""))
                        }
                        return@Thread
                    }
                    val output = process.inputStream.bufferedReader().use { it.readText() }
                    if (continuation.isActive) {
                        continuation.resume(PingRun(launchFailed = false, output = output))
                    }
                } catch (_: InterruptedException) {
                    runCatching { process.destroyForcibly() }
                } catch (_: IOException) {
                    if (continuation.isActive) {
                        continuation.resume(PingRun(launchFailed = false, output = ""))
                    }
                }
            }
            watcher.isDaemon = true
            watcher.start()
        }

    private fun isIpLiteral(value: String): Boolean =
        Regex("^\\d{1,3}(\\.\\d{1,3}){3}$").matches(value) ||
            (value.contains(':') && Regex("^[0-9A-Fa-f:.]+$").matches(value))

    private data class PingRun(val launchFailed: Boolean, val output: String)

    companion object {
        const val MAX_HOPS = 30
    }
}
