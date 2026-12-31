package com.upwatch.app.data.remote

import com.upwatch.app.domain.model.CheckErrorType
import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/** Jenis error + pesan ramah buat user hasil klasifikasi exception jaringan. */
data class ErrorInfo(
    val type: CheckErrorType,
    val message: String,
)

/**
 * Klasifikasi error jaringan sesuai PRD §8.2/§8.3.
 * InterruptedIOException ikut dianggap TIMEOUT karena callTimeout OkHttp melempar itu.
 */
internal fun classifyNetworkError(error: IOException, timeoutMs: Int): ErrorInfo = when (error) {
    is SocketTimeoutException, is InterruptedIOException -> ErrorInfo(
        type = CheckErrorType.TIMEOUT,
        message = "Server tidak merespons dalam batas $timeoutMs ms",
    )
    is UnknownHostException -> ErrorInfo(
        type = CheckErrorType.DNS,
        message = "Domain tidak ditemukan",
    )
    is SSLException -> ErrorInfo(
        type = CheckErrorType.SSL,
        message = "Sertifikat SSL tidak valid",
    )
    else -> ErrorInfo(
        type = CheckErrorType.CONNECTION,
        message = "Gagal terhubung ke server",
    )
}
