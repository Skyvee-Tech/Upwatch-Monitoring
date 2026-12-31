package com.upwatch.app.core

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.upwatch.app.MainActivity
import com.upwatch.app.domain.model.LauncherIconOption

/** Logika murni pemetaan ikon launcher ke komponen activity/alias (bisa diuji di JVM). */
object LauncherIconLogic {
    const val MAIN_ACTIVITY_CLASS = "com.upwatch.app.MainActivity"

    fun componentClass(option: LauncherIconOption): String =
        option.aliasSuffix?.let { "com.upwatch.app$it" } ?: MAIN_ACTIVITY_CLASS

    /** Komponen yang harus aktif untuk pilihan ini. */
    fun enabledTarget(iconId: String): String = componentClass(LauncherIconOption.fromId(iconId))

    /** Semua komponen yang dikelola (activity utama + semua alias). */
    fun managedComponents(): List<String> =
        listOf(MAIN_ACTIVITY_CLASS) + LauncherIconOption.entries.mapNotNull { it.aliasSuffix }.map { "com.upwatch.app$it" }
}

/**
 * Terapkan ikon launcher lewat activity-alias. Alias tujuan diaktifkan lebih dulu,
 * baru komponen lama dinonaktifkan, semua dengan DONT_KILL_APP supaya proses tidak dimatikan.
 */
object LauncherIconManager {

    fun apply(context: Context, iconId: String) {
        val target = LauncherIconOption.fromId(iconId)
        val pm = context.packageManager
        val expected = LauncherIconLogic.enabledTarget(target.id)
        val components = LauncherIconLogic.managedComponents()

        // Rekonsiliasi: kalau state sudah benar, tidak perlu menulis apa pun.
        val alreadyApplied = components.all { cls ->
            val state = pm.getComponentEnabledSetting(ComponentName(context.packageName, cls))
            val enabled = when (state) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
                else -> cls == LauncherIconLogic.MAIN_ACTIVITY_CLASS
            }
            enabled == (cls == expected)
        }
        if (alreadyApplied) return

        // 1) Aktifkan target lebih dulu supaya selalu ada entry launcher.
        setState(context, expected, PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
        // 2) Matikan komponen lain setelahnya.
        components.filter { it != expected }.forEach { cls ->
            setState(context, cls, PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
        }
    }

    private fun setState(context: Context, className: String, state: Int) {
        // MainActivity.class.name dipakai supaya nama activity utama tetap tak terikat nama paket.
        val component = if (className == LauncherIconLogic.MAIN_ACTIVITY_CLASS) {
            ComponentName(context, MainActivity::class.java)
        } else {
            ComponentName(context.packageName, className)
        }
        runCatching {
            context.packageManager.setComponentEnabledSetting(
                component,
                state,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}
