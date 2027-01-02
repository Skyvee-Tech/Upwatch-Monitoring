package com.upwatch.app.data.remote

import com.upwatch.app.BuildConfig
import com.upwatch.app.core.network.awaitResponse
import com.upwatch.app.data.prefs.SettingsStore
import com.upwatch.app.domain.logic.MiniJson
import com.upwatch.app.domain.logic.VersionComparator
import com.upwatch.app.domain.logic.asJsonArray
import com.upwatch.app.domain.logic.asJsonObject
import com.upwatch.app.domain.logic.jsonBoolean
import com.upwatch.app.domain.logic.jsonLong
import com.upwatch.app.domain.logic.jsonString
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import okhttp3.OkHttpClient
import okhttp3.Request

/** Info rilis baru dari GitHub Releases. */
data class UpdateInfo(
    val version: String,
    val releaseNotes: List<String>,
    val downloadUrl: String,
    val sizeBytes: Long?,
    val apkUrl: String? = null,
)

sealed interface UpdateCheckResult {
    data object NotConfigured : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data class Available(val info: UpdateInfo) : UpdateCheckResult
    data class Failed(val message: String) : UpdateCheckResult
}

/**
 * Cek rilis terbaru via GitHub `releases/latest` untuk repo di BuildConfig.UPDATE_REPO (PRD §14.5).
 * Maksimal sekali per hari untuk cek otomatis; cek manual dari Tentang selalu boleh.
 */
@Singleton
class UpdateChecker @Inject constructor(
    baseClient: OkHttpClient,
    private val settingsStore: SettingsStore,
) {
    private val client = baseClient.newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .build()

    val isEnabled: Boolean get() = BuildConfig.UPDATE_REPO.isNotBlank()
    val currentVersion: String get() = BuildConfig.VERSION_NAME

    suspend fun check(manual: Boolean = false): UpdateCheckResult {
        if (!isEnabled) return UpdateCheckResult.NotConfigured
        val now = System.currentTimeMillis()
        val last = runCatching { settingsStore.settings.first().lastUpdateCheckAt }.getOrDefault(0L)
        if (!manual && now - last in 0 until DAY_MS) return UpdateCheckResult.UpToDate

        return try {
            val request = Request.Builder()
                .url("https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "UpWatch/${BuildConfig.VERSION_NAME}")
                .build()
            val result = client.newCall(request).awaitResponse().use { response ->
                when {
                    response.code == 404 -> UpdateCheckResult.Failed("Belum ada rilis yang dipublikasikan")
                    !response.isSuccessful -> UpdateCheckResult.Failed("GitHub membalas HTTP ${response.code}")
                    else -> parseRelease(response.body.string(), BuildConfig.VERSION_NAME)
                }
            }
            runCatching { settingsStore.setLastUpdateCheckAt(now) }
            result
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            UpdateCheckResult.Failed("Tidak bisa memeriksa pembaruan")
        }
    }

    internal fun parseRelease(body: String, currentVersion: String): UpdateCheckResult {
        val json = try {
            MiniJson.parse(body).asJsonObject()
        } catch (_: MiniJson.ParseException) {
            null
        } ?: return UpdateCheckResult.Failed("Respons rilis tidak valid")
        if (json.jsonBoolean("draft") == true) return UpdateCheckResult.UpToDate
        val tag = json.jsonString("tag_name") ?: return UpdateCheckResult.Failed("Tag rilis tidak ada")
        if (!VersionComparator.isNewer(tag, currentVersion)) return UpdateCheckResult.UpToDate

        val htmlUrl = json.jsonString("html_url").orEmpty()
        val apkAsset = json["assets"].asJsonArray().orEmpty()
            .mapNotNull { it.asJsonObject() }
            .firstOrNull { it.jsonString("name")?.endsWith(".apk", ignoreCase = true) == true }
        val apkUrl = apkAsset?.jsonString("browser_download_url")?.takeIf { it.isNotBlank() }
        val downloadUrl = apkUrl ?: htmlUrl
        val notes = (json.jsonString("body") ?: "")
            .lineSequence()
            .map { it.trim().trimStart('-', '*', '•', '#').trim() }
            .filter { it.isNotEmpty() }
            .take(8)
            .toList()
        return UpdateCheckResult.Available(
            UpdateInfo(
                version = VersionComparator.display(tag),
                releaseNotes = notes,
                downloadUrl = downloadUrl,
                sizeBytes = apkAsset?.jsonLong("size"),
                apkUrl = apkUrl,
            ),
        )
    }

    private companion object {
        const val DAY_MS = 24L * 60L * 60L * 1_000L
    }
}
