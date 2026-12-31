package com.upwatch.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.res.stringResource
import com.upwatch.app.R
import com.upwatch.app.core.util.RelativeTime
import com.upwatch.app.core.util.relativeTime
import kotlinx.coroutines.delay

/** Jam yang diperbarui tiap 30 detik supaya label "x menit lalu" nggak basi. */
@Composable
fun rememberNowMillis(): Long {
    val now by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(30_000L)
            value = System.currentTimeMillis()
        }
    }
    return now
}

/** Teks waktu relatif Indonesia dari string resource; null kalau timestamp belum ada. */
@Composable
fun relativeTimeText(timestampMillis: Long?, nowMillis: Long): String? {
    return when (val relative = relativeTime(timestampMillis, nowMillis)) {
        null -> null
        RelativeTime.JustNow -> stringResource(R.string.relative_just_now)
        is RelativeTime.Seconds -> stringResource(R.string.relative_seconds_ago, relative.value)
        is RelativeTime.Minutes -> stringResource(R.string.relative_minutes_ago, relative.value)
        is RelativeTime.Hours -> stringResource(R.string.relative_hours_ago, relative.value)
        is RelativeTime.Days -> stringResource(R.string.relative_days_ago, relative.value)
    }
}
