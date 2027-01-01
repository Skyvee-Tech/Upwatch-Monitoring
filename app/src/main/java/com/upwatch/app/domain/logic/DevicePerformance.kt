package com.upwatch.app.domain.logic

/**
 * Deteksi kasar perangkat berspesifikasi rendah untuk memberi peringatan performa
 * efek kaca cair/animasi. Ambang sengaja konservatif dan hanya untuk hint UI.
 */
object DevicePerformance {
    private const val LOW_RAM_THRESHOLD_BYTES = 3L * 1024 * 1024 * 1024 // 3 GB

    fun isLowSpec(totalRamBytes: Long, cpuCores: Int, isLowRamDevice: Boolean): Boolean =
        isLowRamDevice ||
            (totalRamBytes in 1 until LOW_RAM_THRESHOLD_BYTES) ||
            (cpuCores in 1..4)
}
