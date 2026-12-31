package com.upwatch.app.data.repository

import kotlinx.coroutines.flow.Flow

/** Kontrak aksi data demo FR-14; implementasi asli cuma ada di build debug. */
interface DemoDataController {
    /** True selama data demo aktif; dipakai layar keamanan untuk menampilkan dataset contoh. */
    val securityDemoActive: Flow<Boolean>

    suspend fun seedDemoData(nowMillis: Long): List<Long>
    suspend fun deleteDemoData(): Int
}
