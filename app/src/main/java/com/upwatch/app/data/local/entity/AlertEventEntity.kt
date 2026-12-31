package com.upwatch.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Feed peringatan (PRD §6); monitorId tanpa FK keras supaya alert tetap ada setelah monitor dihapus. */
@Entity(
    tableName = "alert_events",
    indices = [Index(value = ["timestamp"])],
)
data class AlertEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val monitorId: Long? = null,
    val monitorName: String,
    val type: String,
    val title: String,
    val message: String,
    val timestamp: Long,
    val isRead: Boolean = false,
)
