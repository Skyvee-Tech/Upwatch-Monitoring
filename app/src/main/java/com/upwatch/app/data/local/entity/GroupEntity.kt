package com.upwatch.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Tabel grup monitor (PRD §6); monitor merujuk groupId tanpa FK keras supaya hapus grup aman. */
@Entity(tableName = "groups")
data class GroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val iconKey: String = "folder",
    val sortOrder: Int = 0,
    val isDefault: Boolean = false,
)
