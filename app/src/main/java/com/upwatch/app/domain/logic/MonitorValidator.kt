package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.MonitorType
import java.net.URI
import java.net.URISyntaxException

/** Field yang bisa gagal validasi di form monitor; UI memetakan tiap nilai ke teks Indonesia. */
enum class MonitorFormError {
    NAME_REQUIRED,
    TARGET_REQUIRED,
    UNSUPPORTED_SCHEME,
    INVALID_HTTP_TARGET,
    INVALID_TCP_TARGET,
    INVALID_TCP_PORT,
    INVALID_TIMEOUT,
    INVALID_STATUS_RANGE,
    INVALID_SLOW_THRESHOLD,
}

/**
 * Hasil validasi form; error per field + peringatan duplikat & batas 50 monitor.
 * `duplicateWarning` sengaja nggak bikin isValid=false karena FR-01 cuma minta peringatan.
 */
data class MonitorFormValidation(
    val nameError: MonitorFormError? = null,
    val targetError: MonitorFormError? = null,
    val timeoutError: MonitorFormError? = null,
    val statusError: MonitorFormError? = null,
    val slowThresholdError: MonitorFormError? = null,
    val limitReached: Boolean = false,
    val duplicateWarning: Boolean = false,
    val normalizedName: String = "",
    val normalizedTarget: String = "",
) {
    val isValid: Boolean
        get() = nameError == null &&
            targetError == null &&
            timeoutError == null &&
            statusError == null &&
            slowThresholdError == null &&
            !limitReached

    // Nama nggak dipakai checker, jadi "Tes sekarang" boleh jalan walau nama masih kosong.
    val canTest: Boolean
        get() = normalizedTarget.isNotBlank() &&
            targetError == null &&
            timeoutError == null &&
            statusError == null &&
            slowThresholdError == null
}

/**
 * Validasi murni form monitor (FR-01): normalisasi skema HTTP, format host:port TCP,
 * batas port, field lanjutan, target duplikat, dan batas 50 monitor.
 */
object MonitorValidator {

    const val MAX_MONITORS = 50
    const val MIN_TIMEOUT_MS = 1_000
    const val MAX_TIMEOUT_MS = 60_000
    const val MIN_SLOW_THRESHOLD_MS = 100
    const val MAX_SLOW_THRESHOLD_MS = 60_000
    const val MIN_STATUS_CODE = 100
    const val MAX_STATUS_CODE = 599
    const val MIN_PORT = 1
    const val MAX_PORT = 65_535

    private val ExplicitScheme = Regex("^[A-Za-z][A-Za-z0-9+.-]*://")

    /** HTTP tanpa skema dianggap https:// (FR-01), skema eksplisit dibiarkan apa adanya. */
    fun normalizeHttpTarget(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || ExplicitScheme.containsMatchIn(trimmed)) return trimmed
        return "https://$trimmed"
    }

    fun normalizeTarget(type: MonitorType, raw: String): String = when (type) {
        MonitorType.HTTP -> normalizeHttpTarget(raw)
        MonitorType.TCP -> raw.trim()
    }

    fun validate(
        name: String,
        type: MonitorType,
        target: String,
        timeoutText: String = "10000",
        statusMinText: String = "200",
        statusMaxText: String = "399",
        slowThresholdText: String = "2000",
        existingTargets: List<Pair<MonitorType, String>> = emptyList(),
        isNew: Boolean = true,
        monitorCount: Int = 0,
    ): MonitorFormValidation {
        val normalizedName = name.trim()
        val nameError = if (normalizedName.isEmpty()) MonitorFormError.NAME_REQUIRED else null

        val normalizedTarget = normalizeTarget(type, target)
        val targetError = when (type) {
            MonitorType.HTTP -> httpTargetError(target)
            MonitorType.TCP -> tcpTargetError(target)
        }

        val timeout = timeoutText.trim().toIntOrNull()
        val timeoutError = if (timeout == null || timeout !in MIN_TIMEOUT_MS..MAX_TIMEOUT_MS) {
            MonitorFormError.INVALID_TIMEOUT
        } else {
            null
        }

        // Rentang status cuma relevan untuk HTTP; TCP selalu sukses kalau koneksi terbentuk.
        val statusError = if (type == MonitorType.HTTP) {
            val min = statusMinText.trim().toIntOrNull()
            val max = statusMaxText.trim().toIntOrNull()
            val invalid = min == null ||
                max == null ||
                min !in MIN_STATUS_CODE..MAX_STATUS_CODE ||
                max !in MIN_STATUS_CODE..MAX_STATUS_CODE ||
                min > max
            if (invalid) MonitorFormError.INVALID_STATUS_RANGE else null
        } else {
            null
        }

        val slowThreshold = slowThresholdText.trim().toIntOrNull()
        val slowThresholdError = if (
            slowThreshold == null || slowThreshold !in MIN_SLOW_THRESHOLD_MS..MAX_SLOW_THRESHOLD_MS
        ) {
            MonitorFormError.INVALID_SLOW_THRESHOLD
        } else {
            null
        }

        val duplicateWarning = targetError == null && normalizedTarget.isNotBlank() &&
            existingTargets.any { (existingType, existingTarget) ->
                existingType == type && comparableTarget(existingType, existingTarget) ==
                    comparableTarget(type, normalizedTarget)
            }

        return MonitorFormValidation(
            nameError = nameError,
            targetError = targetError,
            timeoutError = timeoutError,
            statusError = statusError,
            slowThresholdError = slowThresholdError,
            limitReached = isNew && monitorCount >= MAX_MONITORS,
            duplicateWarning = duplicateWarning,
            normalizedName = normalizedName,
            normalizedTarget = normalizedTarget,
        )
    }

    private fun httpTargetError(raw: String): MonitorFormError? {
        val normalized = normalizeHttpTarget(raw)
        if (normalized.isEmpty()) return MonitorFormError.TARGET_REQUIRED
        val scheme = ExplicitScheme.find(normalized)?.value?.lowercase()
        if (scheme != "http://" && scheme != "https://") return MonitorFormError.UNSUPPORTED_SCHEME
        return try {
            val uri = URI(normalized)
            when {
                uri.host.isNullOrBlank() -> MonitorFormError.INVALID_HTTP_TARGET
                uri.port != -1 && uri.port !in MIN_PORT..MAX_PORT -> MonitorFormError.INVALID_HTTP_TARGET
                else -> null
            }
        } catch (_: URISyntaxException) {
            MonitorFormError.INVALID_HTTP_TARGET
        }
    }

    private fun tcpTargetError(raw: String): MonitorFormError? {
        val target = raw.trim()
        if (target.isEmpty()) return MonitorFormError.TARGET_REQUIRED
        if (target.contains("://")) return MonitorFormError.INVALID_TCP_TARGET

        val host: String
        val portText: String
        if (target.startsWith("[")) {
            // IPv6 ditulis [::1]:5432 supaya titik dua di alamat nggak ketuker pemisah port.
            val closingBracket = target.indexOf(']')
            if (closingBracket <= 1) return MonitorFormError.INVALID_TCP_TARGET
            host = target.substring(1, closingBracket)
            val rest = target.substring(closingBracket + 1)
            if (!rest.startsWith(":")) return MonitorFormError.INVALID_TCP_TARGET
            portText = rest.substring(1)
        } else {
            val colon = target.lastIndexOf(':')
            if (colon <= 0 || target.indexOf(':') != colon) return MonitorFormError.INVALID_TCP_TARGET
            host = target.substring(0, colon)
            portText = target.substring(colon + 1)
        }

        val invalidHost = host.isBlank() || host.any { it.isWhitespace() || it == '/' || it == '?' || it == '#' }
        if (invalidHost) return MonitorFormError.INVALID_TCP_TARGET

        val port = portText.toIntOrNull()
        val invalidPort = portText.isEmpty() ||
            portText.any { !it.isDigit() } ||
            port == null ||
            port !in MIN_PORT..MAX_PORT
        return if (invalidPort) MonitorFormError.INVALID_TCP_PORT else null
    }

    private fun comparableTarget(type: MonitorType, target: String): String = when (type) {
        // Skema & slash akhir nggak mengubah tujuan, jadi "contoh.id" dan "https://contoh.id/" dianggap sama.
        MonitorType.HTTP -> normalizeHttpTarget(target).lowercase().trimEnd('/')
        MonitorType.TCP -> target.trim().lowercase()
    }
}
