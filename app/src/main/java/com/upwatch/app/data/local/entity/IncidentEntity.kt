package com.upwatch.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Tabel insiden (PRD §6); `endedAt == null` berarti outage masih berlangsung. */
@Entity(
    tableName = "incidents",
    foreignKeys = [
        ForeignKey(
            entity = MonitorEntity::class,
            parentColumns = ["id"],
            childColumns = ["monitorId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["monitorId"])],
)
data class IncidentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val monitorId: Long,
    val startedAt: Long,
    val endedAt: Long? = null,
    val reason: String,
)
