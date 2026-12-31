package com.upwatch.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.upwatch.app.data.local.entity.AlertEventEntity
import kotlinx.coroutines.flow.Flow

/** Query feed Notifikasi (PRD §6 & §9.4). */
@Dao
interface AlertEventDao {

    @Query("SELECT * FROM alert_events ORDER BY timestamp DESC, id DESC")
    fun observeAll(): Flow<List<AlertEventEntity>>

    @Query("SELECT * FROM alert_events ORDER BY timestamp DESC, id DESC LIMIT :limit")
    suspend fun recent(limit: Int): List<AlertEventEntity>

    @Query("SELECT COUNT(*) FROM alert_events WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Insert
    suspend fun insert(entity: AlertEventEntity): Long

    @Insert
    suspend fun insertAll(entities: List<AlertEventEntity>)

    @Query("UPDATE alert_events SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: Long)

    @Query("UPDATE alert_events SET isRead = 1 WHERE isRead = 0")
    suspend fun markAllRead()

    @Query(
        "SELECT COUNT(*) FROM alert_events WHERE monitorId = :monitorId AND type = :type " +
            "AND timestamp >= :sinceMillis",
    )
    suspend fun countByTypeSince(monitorId: Long, type: String, sinceMillis: Long): Int

    @Query("DELETE FROM alert_events WHERE timestamp < :cutoffMillis")
    suspend fun deleteOlderThan(cutoffMillis: Long): Int

    @Query("DELETE FROM alert_events")
    suspend fun deleteAll(): Int

    @Query("DELETE FROM alert_events WHERE monitorId IN (:monitorIds)")
    suspend fun deleteByMonitorIds(monitorIds: List<Long>): Int
}
