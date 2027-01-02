package com.upwatch.app.ui.v2

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.upwatch.app.BuildConfig
import com.upwatch.app.core.network.awaitResponse
import com.upwatch.app.data.remote.UpdateCheckResult
import com.upwatch.app.data.remote.UpdateChecker
import com.upwatch.app.data.remote.UpdateInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data object UpToDate : UpdateUiState
    data class Available(val info: UpdateInfo) : UpdateUiState
    data class Failed(val message: String) : UpdateUiState
    data object NotConfigured : UpdateUiState
}

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState

    data class Downloading(val downloadedBytes: Long, val totalBytes: Long?) : UpdateDownloadState {
        val fraction: Float?
            get() = totalBytes?.takeIf { it > 0L }?.let { (downloadedBytes.toFloat() / it).coerceIn(0f, 1f) }
    }

    data class Done(val apkFile: File) : UpdateDownloadState
    data class Failed(val message: String) : UpdateDownloadState
}

enum class InstallOutcome { Started, NeedPermission, Failed }

/**
 * Status pembaruan global: cek rilis saat aplikasi dibuka, popup untuk semua layar,
 * dan unduhan APK in-app dengan progres (bukan redirect browser).
 */
@Singleton
class UpdateManager @Inject constructor(
    private val checker: UpdateChecker,
    baseClient: OkHttpClient,
    @ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = baseClient.newBuilder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private val _downloadState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
    val downloadState: StateFlow<UpdateDownloadState> = _downloadState.asStateFlow()

    private val _promptVisible = MutableStateFlow(false)
    val promptVisible: StateFlow<Boolean> = _promptVisible.asStateFlow()

    private var downloadJob: Job? = null

    /** Cek tanpa batas harian supaya popup tetap muncul tiap aplikasi dibuka ulang. */
    fun check() {
        if (_state.value == UpdateUiState.Checking) return
        val previous = _state.value
        _state.value = UpdateUiState.Checking
        scope.launch {
            val result = try {
                checker.check(manual = true)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                UpdateCheckResult.Failed("Tidak bisa memeriksa pembaruan")
            }
            val next = when (result) {
                UpdateCheckResult.NotConfigured -> UpdateUiState.NotConfigured
                UpdateCheckResult.UpToDate -> UpdateUiState.UpToDate
                is UpdateCheckResult.Available -> UpdateUiState.Available(result.info)
                is UpdateCheckResult.Failed -> UpdateUiState.Failed(result.message)
            }
            _state.value = next
            if (next is UpdateUiState.Available) {
                val sameVersion = (previous as? UpdateUiState.Available)?.info?.version == next.info.version
                if (!sameVersion && _downloadState.value !is UpdateDownloadState.Downloading) {
                    _downloadState.value = UpdateDownloadState.Idle
                }
                _promptVisible.value = true
            }
        }
    }

    fun showPrompt() {
        if (_state.value is UpdateUiState.Available) _promptVisible.value = true
    }

    fun dismissPrompt() {
        if (_downloadState.value is UpdateDownloadState.Downloading) return
        _promptVisible.value = false
        if (_downloadState.value is UpdateDownloadState.Failed) {
            _downloadState.value = UpdateDownloadState.Idle
        }
    }

    fun startDownload() {
        val info = (_state.value as? UpdateUiState.Available)?.info ?: return
        if (_downloadState.value is UpdateDownloadState.Downloading) return
        val url = info.apkUrl
        if (url.isNullOrBlank()) {
            _downloadState.value = UpdateDownloadState.Failed("Rilis ini tidak menyertakan file APK")
            return
        }
        downloadJob?.cancel()
        _downloadState.value = UpdateDownloadState.Downloading(0L, info.sizeBytes)
        downloadJob = scope.launch {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val target = File(dir, "upwatch-${info.version}.apk")
            dir.listFiles()?.filter { it.name != target.name }?.forEach { it.delete() }
            try {
                downloadApkFile(
                    client = client,
                    url = url,
                    target = target,
                    userAgent = "UpWatch/${BuildConfig.VERSION_NAME}",
                    onProgress = { downloaded, total ->
                        _downloadState.value =
                            UpdateDownloadState.Downloading(downloaded, total ?: info.sizeBytes)
                    },
                )
                _downloadState.value = UpdateDownloadState.Done(target)
            } catch (e: CancellationException) {
                _downloadState.value = UpdateDownloadState.Idle
                throw e
            } catch (_: Exception) {
                _downloadState.value = UpdateDownloadState.Failed("Gagal mengunduh pembaruan")
            }
        }
    }

    fun cancelDownload() {
        if (_downloadState.value !is UpdateDownloadState.Downloading) return
        downloadJob?.cancel()
        _downloadState.value = UpdateDownloadState.Idle
    }

    fun install(context: Context): InstallOutcome {
        val file = (_downloadState.value as? UpdateDownloadState.Done)?.apkFile ?: return InstallOutcome.Failed
        if (!file.exists()) return InstallOutcome.Failed
        return try {
            if (!context.packageManager.canRequestPackageInstalls()) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                )
                if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                InstallOutcome.NeedPermission
            } else {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                InstallOutcome.Started
            }
        } catch (_: Exception) {
            InstallOutcome.Failed
        }
    }
}

private const val PROGRESS_INTERVAL_MS = 100L

/** Unduh file ke [target] lewat file sementara; progres dilaporkan maksimal tiap 100 ms + saat selesai. */
internal suspend fun downloadApkFile(
    client: OkHttpClient,
    url: String,
    target: File,
    userAgent: String,
    onProgress: (downloaded: Long, total: Long?) -> Unit,
) {
    val part = File(target.parentFile, target.name + ".part")
    val request = Request.Builder()
        .url(url)
        .header("User-Agent", userAgent)
        .build()
    try {
        client.newCall(request).awaitResponse().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val body = response.body
            val total = body.contentLength().takeIf { it > 0L }
            var downloaded = 0L
            var lastEmit = 0L
            body.byteStream().use { input ->
                FileOutputStream(part).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastEmit >= PROGRESS_INTERVAL_MS) {
                            lastEmit = now
                            onProgress(downloaded, total)
                        }
                        currentCoroutineContext().ensureActive()
                    }
                }
            }
            onProgress(downloaded, total)
        }
        if (target.exists()) target.delete()
        if (!part.renameTo(target)) {
            part.copyTo(target, overwrite = true)
            part.delete()
        }
    } catch (t: Throwable) {
        runCatching { part.delete() }
        throw t
    }
}
