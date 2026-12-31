package com.upwatch.app.ui.components

import android.animation.ValueAnimator
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode

/**
 * Cek apakah animasi sistem aktif (animator duration scale != 0, PRD §10.5).
 * Di @Preview selalu false supaya preview nampilin frame akhir, bukan frame 0 animasi.
 * Nilai ikut berubah kalau user mengubah setelan animasi saat app masih hidup.
 */
@Composable
internal fun rememberAnimationsEnabled(): Boolean {
    val inspectionMode = LocalInspectionMode.current
    if (inspectionMode) return false
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(ValueAnimator.areAnimatorsEnabled()) }
    DisposableEffect(context) {
        // URI ditulis literal karena konstanta Settings.Global.ANIMATOR_DURATION_SCALE bersifat @hide.
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                enabled = ValueAnimator.areAnimatorsEnabled()
            }
        }
        context.contentResolver.registerContentObserver(
            Settings.Global.getUriFor("animator_duration_scale"),
            false,
            observer,
        )
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    return enabled
}
