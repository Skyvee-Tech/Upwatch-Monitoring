package com.upwatch.app.domain.model

/** Jenis perangkat monitor (PRD §6); menentukan ikon dan template halaman detail. */
enum class DeviceKind(val label: String) {
    WEBSITE_API("Website / API"),
    ROUTER_NETWORK("Router / Jaringan"),
    HOME_DEVICE("PC / Perangkat rumah"),
    OTHER("Lainnya"),
}
