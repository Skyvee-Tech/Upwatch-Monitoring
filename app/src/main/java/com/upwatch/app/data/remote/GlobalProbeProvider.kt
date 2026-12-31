package com.upwatch.app.data.remote

import com.upwatch.app.core.network.awaitResponse
import com.upwatch.app.domain.logic.GlobalProbe
import com.upwatch.app.domain.logic.MiniJson
import com.upwatch.app.domain.logic.asJsonArray
import com.upwatch.app.domain.logic.asJsonObject
import com.upwatch.app.domain.logic.jsonInt
import com.upwatch.app.domain.logic.jsonString
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.delay
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

/** Abstraksi probe global (PRD §13.3) supaya implementasi layanan bisa diganti tanpa ubah UI. */
interface GlobalProbeProvider {
    val sourceName: String

    /** @param host URL atau host target; @return hasil per lokasi probe (tidak pernah dipalsukan). */
    suspend fun probe(host: String, maxNodes: Int = 8): List<GlobalProbe>
}

/** Layanan probe publik gagal / kena batas / data tidak lengkap. */
class GlobalProbeUnavailableException(message: String) : Exception(message)

/**
 * Implementasi bawaan memakai check-host.net (dokumentasi resmi: GET /check-http?host=&max_nodes=
 * lalu GET /check-result/<request_id> dengan header Accept: application/json).
 * Tanpa kunci API; hasil yang belum selesai di-poll beberapa kali, node yang tetap pending dilewati.
 */
@Singleton
class CheckHostProbeProvider @Inject constructor(baseClient: OkHttpClient) : GlobalProbeProvider {
    override val sourceName: String = "check-host.net"

    private val client = baseClient.newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .build()

    override suspend fun probe(host: String, maxNodes: Int): List<GlobalProbe> {
        val cleanHost = host.trim()
        if (cleanHost.isEmpty()) throw GlobalProbeUnavailableException("Host kosong")
        val startUrl = "$BASE_URL/check-http".toHttpUrl().newBuilder()
            .addQueryParameter("host", cleanHost)
            .addQueryParameter("max_nodes", maxNodes.coerceIn(1, 20).toString())
            .build()
        val start = fetchJson(startUrl.toString())
        if (start.jsonInt("ok") != 1) {
            throw GlobalProbeUnavailableException("check-host.net menolak permintaan")
        }
        val requestId = start.jsonString("request_id")
            ?: throw GlobalProbeUnavailableException("request_id tidak ada")
        val nodes = start["nodes"].asJsonObject()
            ?: throw GlobalProbeUnavailableException("Daftar node tidak ada")

        var results: Map<String, Any?>? = null
        for (attempt in 0 until MAX_POLLS) {
            if (attempt > 0) delay(POLL_INTERVAL_MS)
            results = fetchJson("$BASE_URL/check-result/${requestId.trim('/')}")
            val allCompleted = nodes.keys.all { nodeId -> results[nodeId] != null }
            if (allCompleted) break
        }

        val probes = nodes.mapNotNull { (nodeId, locationValue) ->
            parseNodeProbe(locationValue.asJsonArray(), results?.get(nodeId))
        }
        if (probes.isEmpty()) {
            throw GlobalProbeUnavailableException("Data lokasi belum bisa diambil")
        }
        return probes
    }

    private suspend fun fetchJson(url: String): Map<String, Any?> {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "UpWatch/1.2")
            .build()
        val body = try {
            client.newCall(request).awaitResponse().use { response ->
                val text = response.body.string()
                if (!response.isSuccessful) {
                    throw GlobalProbeUnavailableException("HTTP ${response.code}")
                }
                text
            }
        } catch (e: GlobalProbeUnavailableException) {
            throw e
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            throw GlobalProbeUnavailableException("Tidak bisa terhubung ke check-host.net")
        }
        return try {
            MiniJson.parse(body).asJsonObject() ?: throw GlobalProbeUnavailableException("Respons bukan objek")
        } catch (_: MiniJson.ParseException) {
            throw GlobalProbeUnavailableException("Respons check-host.net tidak valid")
        }
    }

    private fun parseNodeProbe(location: List<Any?>?, result: Any?): GlobalProbe? {
        if (location == null) return null
        val code = (location.getOrNull(0) as? String)?.uppercase().orEmpty().ifEmpty { "??" }
        val country = location.getOrNull(1) as? String ?: ""
        val city = location.getOrNull(2) as? String ?: code
        val payload = (result as? List<*>)?.firstOrNull() ?: return null

        // check-http: [[successFlag, seconds, statusText, statusCode, ip]]
        if (payload is List<*>) {
            val success = (payload.getOrNull(0) as? Number)?.toInt() == 1
            val seconds = (payload.getOrNull(1) as? Number)?.toDouble()
            val statusText = payload.getOrNull(2) as? String
            val statusCode = payload.getOrNull(3)?.toString()
            val label = when {
                success && !statusCode.isNullOrBlank() -> "HTTP $statusCode"
                !statusText.isNullOrBlank() -> statusText
                else -> if (success) "OK" else "Gagal"
            }
            return GlobalProbe(
                nodeCode = code,
                country = country,
                city = city,
                success = success,
                latencyMs = seconds?.let { it * 1_000.0 },
                statusLabel = label,
            )
        }

        // Format objek (mis. check-tcp): { time, address } atau { error }
        val obj = payload.asJsonObject() ?: return null
        val error = obj.jsonString("error")
        val seconds = (obj["time"] as? Number)?.toDouble()
        val success = error == null && seconds != null
        return GlobalProbe(
            nodeCode = code,
            country = country,
            city = city,
            success = success,
            latencyMs = seconds?.let { it * 1_000.0 },
            statusLabel = error ?: "OK",
        )
    }

    private companion object {
        const val BASE_URL = "https://check-host.net"
        const val MAX_POLLS = 9
        const val POLL_INTERVAL_MS = 1_200L
    }
}
