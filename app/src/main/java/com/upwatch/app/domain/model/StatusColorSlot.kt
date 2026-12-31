package com.upwatch.app.domain.model

/** Slot warna status yang bisa di-override user di Tema & Warna (PRD §11.6). */
enum class StatusColorSlot(val label: String) {
    NORMAL("Normal"),
    SLOW("Lambat"),
    DOWN("DOWN"),
    PAUSED("Dijeda"),
}
