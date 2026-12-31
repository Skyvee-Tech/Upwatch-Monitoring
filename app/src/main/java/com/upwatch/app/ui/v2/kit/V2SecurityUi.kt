package com.upwatch.app.ui.v2.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.upwatch.app.domain.model.AttackLogIcon
import com.upwatch.app.domain.model.SecurityTone
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.UpWatchColors
import com.upwatch.app.ui.theme.upWatchColors

/** Gaya mono untuk angka besar (headline-lg) di layar keamanan. */
internal val MonoHeadlineLg: TextStyle = AppText.monoMd.copy(
    fontSize = 30.sp,
    lineHeight = 36.sp,
    letterSpacing = (-0.5).sp,
)

/** Gaya mono untuk angka title-lg. */
internal val MonoTitleLg: TextStyle = AppText.monoMd.copy(
    fontSize = 20.sp,
    lineHeight = 26.sp,
    letterSpacing = (-0.3).sp,
)

/** Gaya mono untuk angka title-md (15sp). */
internal val MonoTitleMd: TextStyle = AppText.monoMd.copy(
    fontSize = 15.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.sp,
)

/** Pengganti `font-mono text-label-sm` Stitch (12sp). */
internal val MonoLabel: TextStyle = AppText.monoSm.copy(fontSize = 12.sp, lineHeight = 16.sp)

/** Label mikro 10sp untuk telemetri / status kecil. */
internal val MicroLabel: TextStyle = AppText.labelSm.copy(fontSize = 10.sp, lineHeight = 12.sp)

internal fun toneColor(tone: SecurityTone, c: UpWatchColors): Color = when (tone) {
    SecurityTone.NEUTRAL -> c.onSurfaceMuted
    SecurityTone.NORMAL -> c.statusNormal
    SecurityTone.SLOW -> c.statusSlow
    SecurityTone.DOWN -> c.statusDown
}

internal fun attackLogIcon(icon: AttackLogIcon): ImageVector = when (icon) {
    AttackLogIcon.PSYCHOLOGY -> Ic.Psychology
    AttackLogIcon.WARNING -> Ic.Warning
    AttackLogIcon.SCHEDULE -> Ic.Schedule
    AttackLogIcon.SMART_TOY -> Ic.SmartToy
    AttackLogIcon.SECURITY -> Ic.Security
    AttackLogIcon.LOCK -> Ic.Lock
    AttackLogIcon.CHECK_CIRCLE -> Ic.CheckCircle
    AttackLogIcon.PERSON -> Ic.Person
}

/** Judul bagian uppercase (label-sm muted) dengan aksi opsional di kanan (target sentuh 48dp). */
@Composable
internal fun SecuritySectionRow(
    text: String,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val c = MaterialTheme.upWatchColors
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text.uppercase(),
            style = AppText.labelSm,
            color = c.onSurfaceMuted,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

/** Tautan teks kecil (mis. "Lihat Semua") dengan area tekan 48dp. */
@Composable
internal fun SecurityTextLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color? = null,
) {
    val c = MaterialTheme.upWatchColors
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = AppText.labelSm, color = color ?: c.onSurfaceMuted, maxLines = 1)
    }
}

/** Tombol kecil outline (Uji Koneksi, Tambah, CSV/JSON, Uji) dengan target sentuh 48dp. */
@Composable
internal fun SecuritySmallButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    mono: Boolean = false,
) {
    val c = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(c.surfaceContainerHigh)
            .border(1.dp, c.outline, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = if (mono) AppText.monoSm.copy(fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold) else AppText.labelMd,
            color = if (enabled) c.onSurface else c.onSurfaceMuted,
            maxLines = 1,
        )
    }
}
