package com.upwatch.app.data.remote

import com.upwatch.app.core.network.awaitResponse
import com.upwatch.app.domain.logic.DnsResolverConfig
import com.upwatch.app.domain.logic.DohParser
import com.upwatch.app.domain.logic.DohResponse
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

/** Hasil satu resolver DoH untuk ditampilkan di layar Cek DNS. */
data class DnsResolverResult(
    val resolverName: String,
    val resolverAddress: String,
    val response: DohResponse?,
    val elapsedMs: Long,
    val error: String?,
) {
    val success: Boolean get() = response != null
}

/**
 * Klien DNS-over-HTTPS (JSON API `application/dns-json`) untuk resolver yang dipilih pengguna:
 * preset seperti Cloudflare/Google/Quad9/AdGuard/DNS0/Mullvad atau endpoint manual.
 */
@Singleton
class DohClient @Inject constructor(baseClient: OkHttpClient) {
    private val client = baseClient.newBuilder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .callTimeout(8, TimeUnit.SECONDS)
        .build()

    suspend fun query(
        resolvers: List<DnsResolverConfig>,
        host: String,
        type: String,
    ): List<DnsResolverResult> = coroutineScope {
        resolvers.map { resolver -> async { queryResolver(resolver, host, type) } }.awaitAll()
    }

    /** Uji satu resolver manual sebelum disimpan. */
    suspend fun test(resolver: DnsResolverConfig): DnsResolverResult =
        queryResolver(resolver, "example.com", "A")

    private suspend fun queryResolver(
        resolver: DnsResolverConfig,
        host: String,
        type: String,
    ): DnsResolverResult {
        val started = System.nanoTime()
        return try {
            val url = resolver.endpoint.toHttpUrl().newBuilder()
                .addQueryParameter("name", host)
                .addQueryParameter("type", type)
                .build()
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/dns-json")
                .build()
            client.newCall(request).awaitResponse().use { response ->
                val body = response.body.string()
                if (!response.isSuccessful) {
                    DnsResolverResult(
                        resolverName = resolver.name,
                        resolverAddress = resolver.address,
                        response = null,
                        elapsedMs = elapsedMs(started),
                        error = "HTTP ${response.code}",
                    )
                } else {
                    DnsResolverResult(
                        resolverName = resolver.name,
                        resolverAddress = resolver.address,
                        response = DohParser.parse(body),
                        elapsedMs = elapsedMs(started),
                        error = null,
                    )
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            DnsResolverResult(
                resolverName = resolver.name,
                resolverAddress = resolver.address,
                response = null,
                elapsedMs = elapsedMs(started),
                error = friendlyError(e),
            )
        }
    }

    private fun elapsedMs(startNanos: Long): Long =
        TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos).coerceAtLeast(0L)

    private fun friendlyError(e: Exception): String = when (e) {
        is SocketTimeoutException -> "Timeout"
        is IOException -> "Tidak bisa terhubung"
        else -> "Respons tidak valid"
    }
}
