package com.upwatch.app.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/** Kontrak pengecek koneksi internet; interface biar CheckRunner gampang dites tanpa Android. */
interface ConnectivityObserver {
    suspend fun isOnline(): Boolean
}

/**
 * Implementasi asli pakai ConnectivityManager: online hanya kalau jaringan aktif
 * punya kapabilitas INTERNET dan sudah tervalidasi sistem (VALIDATED).
 */
class AndroidConnectivityObserver(context: Context) : ConnectivityObserver {
    private val connectivityManager =
        context.applicationContext.getSystemService(ConnectivityManager::class.java)

    override suspend fun isOnline(): Boolean {
        // activeNetwork null = nggak ada jaringan sama sekali (mis. airplane mode atau Wi-Fi mati).
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}
