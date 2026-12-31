package com.upwatch.app.data.remote

import com.upwatch.app.core.network.awaitResponse
import com.upwatch.app.domain.logic.MiniJson
import com.upwatch.app.domain.logic.asJsonArray
import com.upwatch.app.domain.logic.asJsonObject
import com.upwatch.app.domain.logic.jsonBoolean
import com.upwatch.app.domain.logic.jsonString
import com.upwatch.app.domain.model.SecurityProvider
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

/** Hasil uji koneksi penyedia keamanan. */
sealed interface SecurityConnectionResult {
    data class Connected(val latencyMs: Long) : SecurityConnectionResult
    data class Failed(val message: String) : SecurityConnectionResult
}

/**
 * Uji koneksi nyata penyedia keamanan (read-only). Saat ini cuma Cloudflare (`GET /zones/{id}`
 * dengan Bearer API token); penyedia lain jujur dilaporkan belum didukung daripada pura-pura.
 */
@Singleton
class SecurityConnectionTester @Inject constructor(baseClient: OkHttpClient) {

    private val client = baseClient.newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun test(provider: SecurityProvider, zoneOrKey: String, token: String): SecurityConnectionResult {
        if (provider != SecurityProvider.CLOUDFLARE) {
            return SecurityConnectionResult.Failed("Uji koneksi otomatis baru tersedia untuk Cloudflare")
        }
        val zone = zoneOrKey.trim()
        val secret = token.trim()
        if (zone.isEmpty()) return SecurityConnectionResult.Failed("Isi Zone ID Cloudflare dulu")
        if (secret.isEmpty()) return SecurityConnectionResult.Failed("Isi API Token Cloudflare dulu")
        val url = try {
            "https://api.cloudflare.com/client/v4/zones".toHttpUrl().newBuilder()
                .addPathSegment(zone)
                .build()
        } catch (_: IllegalArgumentException) {
            return SecurityConnectionResult.Failed("Zone ID Cloudflare tidak valid")
        }
        val started = System.nanoTime()
        return try {
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $secret")
                .header("Accept", "application/json")
                .build()
            client.newCall(request).awaitResponse().use { response ->
                val latencyMs = (System.nanoTime() - started) / 1_000_000L
                when {
                    response.code == 401 || response.code == 403 ->
                        SecurityConnectionResult.Failed("Token ditolak (HTTP ${response.code})")
                    response.code == 404 -> SecurityConnectionResult.Failed("Zone ID tidak ditemukan")
                    !response.isSuccessful -> SecurityConnectionResult.Failed("Cloudflare membalas HTTP ${response.code}")
                    else -> {
                        val json = try {
                            MiniJson.parse(response.body.string()).asJsonObject()
                        } catch (_: MiniJson.ParseException) {
                            null
                        }
                        when {
                            json == null -> SecurityConnectionResult.Failed("Respons Cloudflare tidak valid")
                            json.jsonBoolean("success") == true -> SecurityConnectionResult.Connected(latencyMs)
                            else -> SecurityConnectionResult.Failed(
                                json["errors"].asJsonArray()?.firstOrNull()?.asJsonObject()
                                    ?.jsonString("message")
                                    ?: "Cloudflare menolak permintaan",
                            )
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            SecurityConnectionResult.Failed("Tidak bisa terhubung ke Cloudflare")
        } catch (_: Exception) {
            SecurityConnectionResult.Failed("Uji koneksi gagal")
        }
    }
}
