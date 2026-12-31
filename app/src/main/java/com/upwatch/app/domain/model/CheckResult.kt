package com.upwatch.app.domain.model

/** Informasi sertifikat TLS daun yang dibaca dari handshake sukses (PRD §8.6). */
data class SslInfo(
    val notAfterMs: Long,
    val issuer: String,
    val protocol: String?,
)

/**
 * Hasil satu check untuk satu monitor (cermin CheckResultEntity PRD §6).
 * `attempts` = jumlah percobaan dalam satu run CheckRunner (1-3); `responseTimeMs` null kalau gagal sebelum ada respons.
 * `sslInfo` hanya terisi pada HTTP(S) sukses dan tidak disimpan di tabel check_results.
 */
data class CheckResult(
    val timestamp: Long,
    val isSuccess: Boolean,
    val statusCode: Int? = null,
    val responseTimeMs: Int? = null,
    val errorType: CheckErrorType? = null,
    val errorMessage: String? = null,
    val attempts: Int = 1,
    val sslInfo: SslInfo? = null,
)
