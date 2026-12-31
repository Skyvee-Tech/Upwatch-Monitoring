package com.upwatch.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.upwatch.app.data.local.entity.MonitorEntity
import kotlinx.coroutines.flow.Flow

/** Query tabel monitor: CRUD + Flow supaya dashboard otomatis update saat data berubah. */
@Dao
interface MonitorDao {

    @Query(
        "SELECT * FROM monitors ORDER BY sortOrder ASC, createdAt ASC, id ASC",
    )
    fun observeAll(): Flow<List<MonitorEntity>>

    /** Reset status runtime tanpa menyentuh konfigurasi monitor (dipakai "Hapus semua riwayat"). */
    @Query(
        "UPDATE monitors SET currentStatus = 'UNKNOWN', consecutiveFailures = 0, " +
            "lastCheckedAt = NULL, lastStatusChangeAt = NULL, lastResponseTimeMs = NULL",
    )
    suspend fun resetRuntimeState()

    @Query("SELECT * FROM monitors WHERE id = :id")
    fun observeById(id: Long): Flow<MonitorEntity?>

    @Query("SELECT * FROM monitors ORDER BY sortOrder ASC, createdAt ASC, id ASC")
    suspend fun getAll(): List<MonitorEntity>

    @Query("SELECT * FROM monitors WHERE id = :id")
    suspend fun getById(id: Long): MonitorEntity?

    @Insert
    suspend fun insert(entity: MonitorEntity): Long

    @Update
    suspend fun update(entity: MonitorEntity)

    @Query("DELETE FROM monitors WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE monitors SET isActive = :isActive WHERE id = :id")
    suspend fun setActive(id: Long, isActive: Boolean)

    /** Grup dihapus: monitor di dalamnya jadi "Tanpa grup", bukan ikut terhapus. */
    @Query("UPDATE monitors SET groupId = NULL WHERE groupId = :groupId")
    suspend fun clearGroup(groupId: Long)

    @Query("UPDATE monitors SET groupId = NULL")
    suspend fun clearAllGroups()
}
