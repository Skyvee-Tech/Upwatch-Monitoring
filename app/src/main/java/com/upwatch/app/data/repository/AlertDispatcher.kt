package com.upwatch.app.data.repository

import com.upwatch.app.data.prefs.SecretStore
import com.upwatch.app.data.prefs.SettingsStore
import com.upwatch.app.domain.logic.AlertContent
import com.upwatch.app.domain.model.AlertType
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorEvent
import com.upwatch.app.domain.model.displayStatus
import com.upwatch.app.notifications.MonitorNotifier
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import kotlin.coroutines.resume

/** Hasil "Tes kirim" untuk satu saluran. */
data class ChannelTestResult(val success: Boolean, val message: String)

/**
 * Pengiriman event ke Push, Telegram, dan Webhook (PRD §9.4, §14).
 * Tiap saluran dibungkus try/catch + timeout 10 dtk + satu percobaan ulang; kegagalan satu
 * saluran tidak mengganggu saluran lain atau worker.
 */
@Singleton
class AlertDispatcher @Inject constructor(
    private val settingsStore: SettingsStore,
    private val secretStore: SecretStore,
    baseClient: OkHttpClient,
    private val notifier: MonitorNotifier,
) {
    /** Bisa diperkecil di unit test supaya tidak menunggu 10 detik. */
    internal var retryDelayMs: Long = 10_000L

    private val client = baseClient.newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .callTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun dispatch(
        monitor: Monitor,
        result: CheckResult,
        event: MonitorEvent,
        contents: List<AlertContent>,
    ) {
        val settings = try {
            settingsStore.settings.first()
        } catch (_: Exception) {
            return
        }
        // Push memakai aturan notifyOn* yang sudah ada di MonitorNotifier.
        if (event != MonitorEvent.None) {
            runCatching { notifier.notifyCheckOutcome(monitor, result, event) }
        }
        contents.filter { it.type == AlertType.SSL_EXPIRING || it.type == AlertType.SSL_EXPIRED }.forEach {
            if (settings.notifyOnSsl) {
                runCatching { notifier.notifySsl(monitor, it) }
            }
            sendToRemoteChannels(monitor, result, listOf(it), settings.telegramEnabled, settings.telegramChatId, settings.webhookEnabled, settings.webhookUrl, settings.webhookHeaderName)
        }
        val nonSsl = contents.filter { it.type != AlertType.SSL_EXPIRING && it.type != AlertType.SSL_EXPIRED }
        if (nonSsl.isNotEmpty()) {
            sendToRemoteChannels(monitor, result, nonSsl, settings.telegramEnabled, settings.telegramChatId, settings.webhookEnabled, settings.webhookUrl, settings.webhookHeaderName)
        }
    }

    private suspend fun sendToRemoteChannels(
        monitor: Monitor,
        result: CheckResult,
        contents: List<AlertContent>,
        telegramEnabled: Boolean,
        chatId: String,
        webhookEnabled: Boolean,
        webhookUrl: String,
        webhookHeaderName: String,
    ) {
        if (!telegramEnabled && !webhookEnabled) return
        val token = secretStore.get(SecretStore.TELEGRAM_TOKEN).orEmpty()
        val headerValue = secretStore.get(SecretStore.WEBHOOK_HEADER_VALUE).orEmpty()
        for (content in contents) {
            if (telegramEnabled && chatId.isNotBlank() && token.isNotBlank()) {
                val text = "[UpWatch] ${monitor.name}\n${content.title}: ${content.message}"
                withOneRetry { sendTelegram(token, chatId, text) }
            }
            if (webhookEnabled && webhookUrl.isNotBlank()) {
                val payload = webhookPayload(monitor, result, content, result.timestamp)
                withOneRetry { postWebhook(webhookUrl, payload, headerName = webhookHeaderName.takeIf { it.isNotBlank() }, headerValue = headerValue) }
            }
        }
    }

    private suspend fun withOneRetry(block: suspend () -> ChannelTestResult) {
        val first = runCatching { block() }.getOrNull()
        if (first?.success == true) return
        delay(retryDelayMs)
        runCatching { block() }
    }

    suspend fun sendTelegramTest(token: String, chatId: String): ChannelTestResult {
        if (token.isBlank() || chatId.isBlank()) {
            return ChannelTestResult(false, "Token bot dan Chat ID wajib diisi")
        }
        return runCatching { sendTelegram(token.trim(), chatId.trim(), "UpWatch: tes kirim berhasil.") }
            .getOrElse { ChannelTestResult(false, it.message ?: "Gagal mengirim") }
    }

    private suspend fun sendTelegram(token: String, chatId: String, text: String): ChannelTestResult {
        val body = """{"chat_id":${jsonString(chatId)},"text":${jsonString(text)}}"""
            .toRequestBody(JSON_MEDIA)
        val request = Request.Builder()
            .url("https://api.telegram.org/bot$token/sendMessage")
            .post(body)
            .build()
        return client.newCall(request).await().use { response ->
            val textBody = response.body.string()
            val ok = response.isSuccessful && textBody.contains("\"ok\":true")
            if (ok) ChannelTestResult(true, "Terkirim") else ChannelTestResult(
                false,
                parseTelegramError(textBody) ?: "HTTP ${response.code}",
            )
        }
    }

    suspend fun sendWebhookTest(url: String, headerName: String?, headerValue: String?): ChannelTestResult {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) {
            return ChannelTestResult(false, "URL harus diawali https:// atau http://")
        }
        val payload = """{"app":"UpWatch","event":"TEST","monitor":{"name":"Tes Kirim","target":"-","status":"UP"},"cause":"tes","timestamp":${System.currentTimeMillis()}}"""
        return runCatching { postWebhook(trimmed, payload, headerName?.trim(), headerValue) }
            .getOrElse { ChannelTestResult(false, it.message ?: "Gagal mengirim") }
    }

    private suspend fun postWebhook(
        url: String,
        payload: String,
        headerName: String?,
        headerValue: String?,
    ): ChannelTestResult {
        val builder = Request.Builder()
            .url(url)
            .post(payload.toRequestBody(JSON_MEDIA))
            .header("User-Agent", "UpWatch/1.2")
        if (!headerName.isNullOrBlank() && headerName.matches(HEADER_NAME_REGEX)) {
            builder.header(headerName, headerValue.orEmpty())
        }
        return client.newCall(builder.build()).await().use { response ->
            if (response.isSuccessful) ChannelTestResult(true, "Terkirim (HTTP ${response.code})")
            else ChannelTestResult(false, "Server membalas HTTP ${response.code}")
        }
    }

    private fun webhookPayload(monitor: Monitor, result: CheckResult, content: AlertContent, timestamp: Long): String =
        """{"app":"UpWatch","event":"${content.type.name}","monitor":{"name":${jsonString(monitor.name)},"target":${jsonString(monitor.target)},"status":"${monitor.displayStatus().name}"},"cause":${jsonString(content.message)},"timestamp":${result.timestamp.takeIf { it > 0 } ?: timestamp}}"""

    private fun parseTelegramError(body: String): String? {
        val match = Regex("\\\"description\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"").find(body) ?: return null
        return match.groupValues[1]
    }

    private fun jsonString(value: String): String = buildString {
        append('"')
        for (ch in value) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch < ' ') append(" ") else append(ch)
            }
        }
        append('"')
    }

    private suspend fun Call.await(): Response = suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { cancel() }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (continuation.isActive) continuation.resumeWith(Result.failure(e))
            }

            override fun onResponse(call: Call, response: Response) {
                if (continuation.isActive) continuation.resume(response)
            }
        })
    }

    private companion object {
        val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
        val HEADER_NAME_REGEX = Regex("^[A-Za-z0-9-]+$")
    }
}
