package com.upwatch.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.upwatch.app.data.local.entity.IncidentEntity

/** Query insiden: buka saat DOWN, tutup saat pulih, baca per monitor atau semua sejak waktu tertentu. */
@Dao
interface IncidentDao {

    @Insert
    suspend fun insert(entity: IncidentEntity): Long

    @Insert
    suspend fun insertAllIncidents(entities: List<IncidentEntity>)

    @Query("UPDATE incidents SET endedAt = :endedAt WHERE monitorId = :monitorId AND endedAt IS NULL")
    suspend fun closeOpen(monitorId: Long, endedAt: Long): Int

    @Query("SELECT * FROM incidents WHERE monitorId = :monitorId ORDER BY startedAt DESC, id DESC")
    suspend fun getForMonitor(monitorId: Long): List<IncidentEntity>

    @Query("SELECT * FROM incidents WHERE startedAt >= :sinceMillis ORDER BY startedAt DESC, id DESC")
    suspend fun getSince(sinceMillis: Long): List<IncidentEntity>

    // Retensi FR-13: cuma insiden yang sudah selesai; insiden masih berjalan tidak pernah dihapus.
    @Query("DELETE FROM incidents WHERE endedAt IS NOT NULL AND endedAt < :cutoffMillis")
    suspend fun deleteCompletedOlderThan(cutoffMillis: Long): Int

    @Query("DELETE FROM incidents")
    suspend fun deleteAllIncidents(): Int
}
