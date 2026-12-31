package com.upwatch.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Tabel riwayat check (PRD §6): hapus monitor -> riwayat ikut terhapus (CASCADE). */
@Entity(
    tableName = "check_results",
    foreignKeys = [
        ForeignKey(
            entity = MonitorEntity::class,
            parentColumns = ["id"],
            childColumns = ["monitorId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["monitorId", "timestamp"])],
)
data class CheckResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val monitorId: Long,
    val timestamp: Long,
    val isSuccess: Boolean,
    val statusCode: Int? = null,
    val responseTimeMs: Int? = null,
    val errorType: String? = null,
    val errorMessage: String? = null,
    val attempts: Int = 1,
)
