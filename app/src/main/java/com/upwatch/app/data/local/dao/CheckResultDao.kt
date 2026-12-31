package com.upwatch.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.upwatch.app.data.local.entity.CheckResultEntity

/** Query riwayat check; agregasi (uptime, p95, downsample) dihitung di Kotlin dari daftar ini. */
@Dao
interface CheckResultDao {

    @Insert
    suspend fun insert(entity: CheckResultEntity): Long

    @Insert
    suspend fun insertAllChecks(entities: List<CheckResultEntity>)

    @Query(
        "SELECT * FROM check_results WHERE monitorId = :monitorId " +
            "ORDER BY timestamp DESC, id DESC LIMIT :limit",
    )
    suspend fun recent(monitorId: Long, limit: Int): List<CheckResultEntity>

    @Query(
        "SELECT * FROM check_results WHERE monitorId = :monitorId AND timestamp >= :sinceMillis " +
            "ORDER BY timestamp ASC, id ASC",
    )
    suspend fun getSince(monitorId: Long, sinceMillis: Long): List<CheckResultEntity>

    @Query("SELECT * FROM check_results WHERE timestamp >= :sinceMillis ORDER BY timestamp ASC, id ASC")
    suspend fun getAllSince(sinceMillis: Long): List<CheckResultEntity>

    /** Hitung baris dalam rentang untuk perkiraan ukuran ekspor (tanpa memuat datanya). */
    @Query("SELECT COUNT(*) FROM check_results WHERE timestamp >= :fromMillis AND timestamp <= :toMillis")
    suspend fun countBetween(fromMillis: Long, toMillis: Long): Int

    // Retensi FR-13: batas `cutoffMillis` sendiri yang dipertahankan.
    @Query("DELETE FROM check_results WHERE timestamp < :cutoffMillis")
    suspend fun deleteOlderThan(cutoffMillis: Long): Int

    @Query("DELETE FROM check_results")
    suspend fun deleteAllChecks(): Int
}
