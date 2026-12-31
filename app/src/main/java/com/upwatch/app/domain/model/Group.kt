package com.upwatch.app.domain.model

/** Grup monitor (PRD §6); default install: Website, Jaringan & Router, PC & Laptop Rumah. */
data class Group(
    val id: Long = 0L,
    val name: String,
    val iconKey: String = "folder",
    val sortOrder: Int = 0,
    val isDefault: Boolean = false,
)
