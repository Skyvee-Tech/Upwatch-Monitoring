package com.upwatch.app.ui.components

import android.content.res.Resources
import com.upwatch.app.R
import com.upwatch.app.domain.logic.DurationParts

/** Teks durasi Indonesia ringkas (hari+jam, jam+mnt, mnt, atau dtk); dipakai timeline & kartu Statistik. */
internal fun durationText(parts: DurationParts, resources: Resources): String {
    val days = resources.getString(R.string.detail_duration_days, parts.days)
    val hours = resources.getString(R.string.detail_duration_hours, parts.hours)
    val minutes = resources.getString(R.string.detail_duration_minutes, parts.minutes)
    val seconds = resources.getString(R.string.detail_duration_seconds, parts.seconds)
    return when {
        parts.days > 0 -> "$days $hours"
        parts.hours > 0 -> "$hours $minutes"
        parts.minutes > 0 -> minutes
        else -> seconds
    }
}
