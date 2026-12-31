package com.upwatch.app.data.remote

import com.upwatch.app.domain.logic.Checker
import com.upwatch.app.domain.logic.shouldReadSsl
import com.upwatch.app.domain.logic.sslInfoFor
import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.HttpMethod
import com.upwatch.app.domain.model.Monitor
import java.io.IOException
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody
import okio.Buffer
import kotlin.coroutines.resume

/**
 * Checker HTTP(S) sesuai PRD §8.2: GET/HEAD, ikut redirect, User-Agent UpWatch/1.0,
 * ukur waktu pakai System.nanoTime, dan opsional cek keyword maksimal 1 MB.
 */
class HttpChecker(
    private val baseClient: OkHttpClient,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = { System.currentTimeMillis() },
) : Checker {

    override suspend fun check(monitor: Monitor): CheckResult = withContext(ioDispatcher) {
        val timestamp = clock()
        val startNanos = System.nanoTime()
        val call = try {
            clientFor(monitor).newCall(buildRequest(monitor))
        } catch (e: IllegalArgumentException) {
            // URL ngawur atau timeout nggak valid; lebih aman dicatat UNKNOWN daripada crash.
            return@withContext CheckResult(
                timestamp = timestamp,
                isSuccess = false,
                errorType = CheckErrorType.UNKNOWN,
                errorMessage = "Alamat target tidak valid",
            )
        }
        executeCall(call, monitor, timestamp, startNanos)
    }

    private suspend fun executeCall(
        call: Call,
        monitor: Monitor,
        timestamp: Long,
        startNanos: Long,
    ): CheckResult = suspendCancellableCoroutine { continuation ->
        // Kalau coroutine dibatalkan (mis. monitor dihapus saat dicek), call OkHttp-nya ikut dibatalkan.
        continuation.invokeOnCancellation { call.cancel() }

        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (continuation.isCancelled) return
                val info = classifyNetworkError(e, monitor.timeoutMs)
                val result = CheckResult(
                    timestamp = timestamp,
                    isSuccess = false,
                    errorType = info.type,
                    errorMessage = info.message,
                )
                if (continuation.isActive) continuation.resume(result)
            }

            override fun onResponse(call: Call, response: Response) {
                val result = try {
                    // Selalu tutup response supaya koneksi balik ke pool dan nggak bocor.
                    response.use { processResponse(it, monitor, timestamp, startNanos) }
                } catch (e: IOException) {
                    // Body bisa putus di tengah jalan atau call dibatalkan saat body dibaca.
                    if (continuation.isCancelled) return
                    val info = classifyNetworkError(e, monitor.timeoutMs)
                    CheckResult(
                        timestamp = timestamp,
                        isSuccess = false,
                        responseTimeMs = elapsedMs(startNanos),
                        errorType = info.type,
                        errorMessage = info.message,
                    )
                }
                if (continuation.isActive) continuation.resume(result)
            }
        })
    }

    private fun processResponse(
        response: Response,
        monitor: Monitor,
        timestamp: Long,
        startNanos: Long,
    ): CheckResult {
        val code = response.code
        if (code !in monitor.expectedStatusMin..monitor.expectedStatusMax) {
            return CheckResult(
                timestamp = timestamp,
                isSuccess = false,
                statusCode = code,
                responseTimeMs = elapsedMs(startNanos),
                errorType = CheckErrorType.HTTP_STATUS,
                errorMessage = "Status HTTP $code di luar rentang ${monitor.expectedStatusMin}-${monitor.expectedStatusMax}",
            )
        }

        val sslInfo = extractSslInfo(response, monitor)
        val keyword = monitor.keyword?.takeIf { it.isNotEmpty() }
        if (keyword == null) {
            // Tanpa keyword, body nggak perlu dibaca; waktu berhenti pas headers selesai.
            return CheckResult(
                timestamp = timestamp,
                isSuccess = true,
                statusCode = code,
                responseTimeMs = elapsedMs(startNanos),
                sslInfo = sslInfo,
            )
        }

        // Keyword diisi: baca body maks 1 MB dulu, waktu baru dicatat setelah body terbaca.
        val bodyText = response.body.readAtMost(MAX_BODY_BYTES)
        val elapsed = elapsedMs(startNanos)
        return if (bodyText.contains(keyword, ignoreCase = true)) {
            CheckResult(
                timestamp = timestamp,
                isSuccess = true,
                statusCode = code,
                responseTimeMs = elapsed,
                sslInfo = sslInfo,
            )
        } else {
            CheckResult(
                timestamp = timestamp,
                isSuccess = false,
                statusCode = code,
                responseTimeMs = elapsed,
                errorType = CheckErrorType.KEYWORD,
                errorMessage = "Konten tidak mengandung kata kunci \"$keyword\"",
            )
        }
    }

    /** Baca sertifikat daun dari handshake TLS yang sudah berhasil (PRD §8.6). */
    private fun extractSslInfo(response: Response, monitor: Monitor) =
        if (!monitor.shouldReadSsl()) {
            null
        } else {
            val handshake = response.handshake ?: return null
            val certificate = handshake.peerCertificates.firstOrNull() as? X509Certificate ?: return null
            certificate.sslInfoFor(handshake.tlsVersion.javaName)
        }

    private fun buildRequest(monitor: Monitor): Request {
        val builder = Request.Builder()
            .url(monitor.target)
            .header("User-Agent", USER_AGENT)
        when (monitor.httpMethod) {
            HttpMethod.GET -> builder.get()
            HttpMethod.HEAD -> builder.head()
        }
        return builder.build()
    }

    private fun clientFor(monitor: Monitor): OkHttpClient {
        val timeout = monitor.timeoutMs.toLong()
        // newBuilder() cuma bikin salinan; client global yang di-share nggak ikut berubah.
        val builder = baseClient.newBuilder()
            .connectTimeout(timeout, TimeUnit.MILLISECONDS)
            .readTimeout(timeout, TimeUnit.MILLISECONDS)
            .writeTimeout(timeout, TimeUnit.MILLISECONDS)
            .callTimeout(timeout, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
        if (monitor.ignoreSslErrors) {
            return builder.withLooseSsl().build()
        }
        return builder.build()
    }

    private fun OkHttpClient.Builder.withLooseSsl(): OkHttpClient.Builder {
        val trustManager = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        val sslContext = SSLContext.getInstance("TLS")
        sslContext.init(null, arrayOf<TrustManager>(trustManager), null)
        // Trust manager longgar ini cuma nempel di salinan client untuk monitor ignoreSslErrors=true.
        return sslSocketFactory(sslContext.socketFactory, trustManager)
            .hostnameVerifier { _, _ -> true }
    }

    private fun ResponseBody.readAtMost(maxBytes: Long): String {
        val source = source()
        val buffer = Buffer()
        // source.read() bisa balik lebih sedikit dari yang diminta; ulangi sampai EOF atau kena batas.
        while (buffer.size < maxBytes) {
            val read = source.read(buffer, maxBytes - buffer.size)
            if (read == -1L) break
        }
        return buffer.readString(Charsets.UTF_8)
    }

    private fun elapsedMs(startNanos: Long): Int =
        ((System.nanoTime() - startNanos) / 1_000_000L).toInt().coerceAtLeast(0)

    companion object {
        const val USER_AGENT = "UpWatch/1.0"
        const val MAX_BODY_BYTES = 1_048_576L
    }
}
