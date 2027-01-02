package com.upwatch.app.ui.v2.kit

import android.app.Dialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CellTower
import androidx.compose.material.icons.outlined.Api
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.GppBad
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lan
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SettingsEthernet
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Troubleshoot
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Upgrade
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.Webhook
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.upwatch.app.core.util.RelativeTime
import com.upwatch.app.core.util.relativeTime
import com.upwatch.app.domain.model.SeriesBucket
import com.upwatch.app.domain.logic.SslEvaluator
import com.upwatch.app.domain.logic.SslHealth
import com.upwatch.app.domain.model.AlertEvent
import com.upwatch.app.domain.model.AlertType
import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.DeviceKind
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorDisplayStatus
import com.upwatch.app.domain.model.MonitorType
import com.upwatch.app.domain.model.displayStatus
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.upWatchColors
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/** Ikon Material Symbols yang dipakai desain v2 (dipetakan ke outlined icons Compose). */
object Ic {
    val Home = Icons.Outlined.Home
    val Folder = Icons.Outlined.Folder
    val BarChart = Icons.Outlined.BarChart
    val Settings = Icons.Outlined.Settings
    val Add = Icons.Outlined.Add
    val Notifications = Icons.Outlined.Notifications
    val NotificationsActive = Icons.Outlined.NotificationsActive
    val ArrowBack = Icons.Outlined.ArrowBack
    val ChevronRight = Icons.Outlined.ChevronRight
    val ChevronDown = Icons.Outlined.KeyboardArrowDown
    val MoreVert = Icons.Outlined.MoreVert
    val MoreHoriz = Icons.Outlined.MoreHoriz
    val Close = Icons.Outlined.Close
    val CheckCircle = Icons.Outlined.CheckCircle
    val Warning = Icons.Outlined.Warning
    val Schedule = Icons.Outlined.Schedule
    val PauseCircle = Icons.Outlined.PauseCircle
    val Language = Icons.Outlined.Language
    val Dns = Icons.Outlined.Dns
    val Lan = Icons.Outlined.Lan
    val Computer = Icons.Outlined.Computer
    val DesktopWindows = Icons.Outlined.DesktopWindows
    val Storage = Icons.Outlined.Storage
    val Public = Icons.Outlined.Public
    val Router = Icons.Outlined.CellTower
    val Lock = Icons.Outlined.Lock
    val VerifiedUser = Icons.Outlined.VerifiedUser
    val GppBad = Icons.Outlined.GppBad
    val Palette = Icons.Outlined.Palette
    val Tune = Icons.Outlined.Tune
    val Troubleshoot = Icons.Outlined.Troubleshoot
    val Download = Icons.Outlined.Download
    val History = Icons.Outlined.History
    val Delete = Icons.Outlined.Delete
    val DeleteSweep = Icons.Outlined.DeleteSweep
    val Info = Icons.Outlined.Info
    val SystemUpdate = Icons.Outlined.SystemUpdateAlt
    val Send = Icons.Outlined.Send
    val Webhook = Icons.Outlined.Webhook
    val Forum = Icons.Outlined.Forum
    val BatteryAlert = Icons.Outlined.BatteryAlert
    val AutoFixHigh = Icons.Outlined.AutoFixHigh
    val CreateNewFolder = Icons.Outlined.CreateNewFolder
    val Edit = Icons.Outlined.Edit
    val PlayArrow = Icons.Outlined.PlayArrow
    val ExpandMore = Icons.Outlined.ExpandMore
    val ExpandLess = Icons.Outlined.ExpandLess
    val Refresh = Icons.Outlined.Refresh
    val Sync = Icons.Outlined.Sync
    val OpenInNew = Icons.Outlined.OpenInNew
    val Event = Icons.Outlined.Event
    val DoneAll = Icons.Outlined.DoneAll
    val Smartphone = Icons.Outlined.Smartphone
    val Route = Icons.Outlined.Route
    val WifiOff = Icons.Outlined.CellTower
    val Ethernet = Icons.Outlined.SettingsEthernet
    val Hub = Icons.Outlined.Hub
    val CloudOff = Icons.Outlined.CloudOff
    val Shield = Icons.Outlined.Shield
    val MonitorHeart = Icons.Outlined.MonitorHeart
    val Block = Icons.Outlined.Block
    val Psychology = Icons.Outlined.Psychology
    val SmartToy = Icons.Outlined.SmartToy
    val Person = Icons.Outlined.Person
    val Search = Icons.Outlined.Search
    val Analytics = Icons.Outlined.Analytics
    val RadioButtonUnchecked = Icons.Outlined.RadioButtonUnchecked
    val Security = Icons.Outlined.Security
    val Article = Icons.Outlined.Article
    val Bolt = Icons.Outlined.Bolt
    val Check = Icons.Outlined.Check
    val SupportAgent = Icons.Outlined.SupportAgent
    val Translate = Icons.Outlined.Translate
    val Upgrade = Icons.Outlined.Upgrade
    val Code = Icons.Outlined.Code
    val Devices = Icons.Outlined.Devices
    val Email = Icons.Outlined.MailOutline
    val Api = Icons.Outlined.Api
    val Wifi = Icons.Outlined.Wifi

    // Logo WhatsApp tidak ada di Material Icons; path SVG resmi (simple-icons) di-parse jadi ImageVector.
    val WhatsApp: ImageVector by lazy {
        ImageVector.Builder(
            name = "WhatsApp",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = addPathNodes(
                "M17.472 14.382c-.297-.149-1.758-.867-2.03-.967-.273-.099-.471-.148-.67.15-.197.297-.767.966-.94 " +
                    "1.164-.173.199-.347.223-.644.075-.297-.15-1.255-.463-2.39-1.475-.883-.788-1.48-1.761-1.653-2.059-.173-.297-.018-.458.13-.606.134-.133.298-.347.446-.52.149-.174.198-.298.298-.497.099-.198.05-.371-.025-.52-.075-.149-.669-1.612-.916-2.207-.242-.579-.487-.5-.669-.51-.173-.008-.371-.01-.57-.01-.198 0-.52.074-.792.372-.272.297-1.04 1.016-1.04 2.479 0 1.462 1.065 2.875 1.213 3.074.149.198 2.096 3.2 5.077 4.487.709.306 1.262.489 1.694.625.712.227 1.36.195 1.872.118.571-.085 1.758-.719 2.006-1.413.248-.694.248-1.289.173-1.413-.074-.124-.272-.198-.57-.347m-5.421 7.403h-.004a9.87 9.87 0 01-5.031-1.378l-.361-.214-3.741.982.998-3.648-.235-.374a9.86 9.86 0 01-1.51-5.26c.001-5.45 4.436-9.884 9.888-9.884 2.64 0 5.122 1.03 6.988 2.898a9.825 9.825 0 012.893 6.994c-.003 5.45-4.437 9.884-9.885 9.884m8.413-18.297A11.815 11.815 0 0012.05 0C5.495 0 .16 5.335.157 11.892c0 2.096.547 4.142 1.588 5.945L.057 24l6.305-1.654a11.882 11.882 0 005.683 1.448h.005c6.554 0 11.89-5.335 11.893-11.893a11.821 11.821 0 00-3.48-8.413z",
            ),
            fill = SolidColor(Color.Black),
        ).build()
    }
}

/** Ikon monitor mengikuti jenis perangkat + kebiasaan target (selaras data contoh desain). */
fun monitorIcon(monitor: Monitor): ImageVector {
    val name = monitor.name.lowercase()
    return when {
        name.contains("backup") -> Ic.Storage
        name.contains("db") || name.contains("database") -> Ic.Storage
        name.contains("blog") -> Ic.Dns
        monitor.deviceKind == DeviceKind.HOME_DEVICE -> Ic.DesktopWindows
        monitor.deviceKind == DeviceKind.ROUTER_NETWORK -> if (monitor.type == MonitorType.TCP) Ic.Lan else Ic.Storage
        monitor.deviceKind == DeviceKind.OTHER -> Ic.MoreHoriz
        else -> Ic.Language
    }
}

/** Tile ikon monitor: bitmap kustom dari galeri bila ada, fallback ke ikon vektor. */
@Composable
fun MonitorIconTile(
    monitor: Monitor,
    modifier: Modifier = Modifier,
    icon: ImageVector = monitorIcon(monitor),
    tint: Color? = null,
    background: Color? = null,
    border: Color? = null,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    radius: Dp = 12.dp,
) {
    val c = MaterialTheme.upWatchColors
    val bitmap = rememberMonitorIcon(monitor.customIconPath)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(background ?: c.surfaceContainerHigh)
            .border(1.dp, border ?: c.outline, RoundedCornerShape(radius)),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            Icon(icon, contentDescription = null, tint = tint ?: c.onSurfaceMuted, modifier = Modifier.size(iconSize))
        }
    }
}

/** Gambar ikon monitor (bitmap kustom atau ikon vektor) untuk dipakai di dalam container sendiri. */
@Composable
fun MonitorIconImage(
    monitor: Monitor,
    modifier: Modifier = Modifier,
    tint: Color? = null,
) {
    val c = MaterialTheme.upWatchColors
    val bitmap = rememberMonitorIcon(monitor.customIconPath)
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Icon(monitorIcon(monitor), contentDescription = null, tint = tint ?: c.onSurfaceMuted, modifier = modifier)
    }
}

@Composable
private fun rememberMonitorIcon(path: String?): androidx.compose.ui.graphics.ImageBitmap? =
    remember(path) {
        path?.let { runCatching { BitmapFactory.decodeFile(it)?.asImageBitmap() }.getOrNull() }
    }

/** Ikon dari nama monitor saja (untuk feed alert yang tidak selalu punya monitor hidup). */
fun monitorIconForName(name: String): ImageVector {
    val lower = name.lowercase()
    return when {
        lower.contains("backup") -> Ic.Storage
        lower.contains("db") -> Ic.Storage
        lower.contains("blog") -> Ic.Dns
        lower.contains("pc") || lower.contains("laptop") -> Ic.DesktopWindows
        lower.contains("router") -> Ic.Lan
        else -> Ic.Language
    }
}

fun groupIcon(iconKey: String): ImageVector = when (iconKey) {
    "language", "globe" -> Ic.Language
    "lan", "router" -> Ic.Lan
    "computer", "desktop" -> Ic.Computer
    "dns" -> Ic.Dns
    "storage", "database" -> Ic.Storage
    "public" -> Ic.Public
    "smartphone" -> Ic.Smartphone
    "code" -> Ic.Code
    "devices" -> Ic.Devices
    "person" -> Ic.Person
    "api" -> Ic.Api
    else -> Ic.Folder
}

// ---------------------------------------------------------------------------
// Format angka & waktu gaya Indonesia (desain v2)
// ---------------------------------------------------------------------------

private val IdLocale: Locale = Locale.forLanguageTag("id-ID")
private val ClockFmt = java.time.format.DateTimeFormatter.ofPattern("HH.mm", IdLocale)
private val DateFmt = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", IdLocale)
private val ShortDayFmt = java.time.format.DateTimeFormatter.ofPattern("d MMM", IdLocale)

/** Persen satu desimal ringkas: "94,6%", "100%" (desain kartu monitor). */
fun formatUptimeShort(value: Double?): String {
    if (value == null) return "-"
    val rounded = Math.round(value * 10.0) / 10.0
    if (rounded >= 100.0) return "100%"
    val text = String.format(IdLocale, "%.1f", rounded)
    return "${text.replace('.', ',')}%"
}

/** Persen dua desimal: "99,87%". */
fun formatPercentId(value: Double?): String {
    if (value == null) return "-"
    return String.format(IdLocale, "%.2f", value).replace('.', ',') + "%"
}

/** Persen satu desimal untuk angka besar (mis. "98,4%"). */
fun formatPercent1(value: Double?): String {
    if (value == null) return "-"
    return String.format(IdLocale, "%.1f", value).replace('.', ',') + "%"
}

/** Respons ringkas: "142 ms" atau "2,4 s" (>= 1000 ms). */
fun formatResponseCompact(ms: Int?): String {
    if (ms == null) return "-"
    return if (ms >= 1000) {
        String.format(IdLocale, "%.1f", ms / 1000.0).replace('.', ',') + " s"
    } else {
        "$ms ms"
    }
}

fun formatResponseCompact(ms: Double?): String = ms?.let { formatResponseCompact(it.toInt()) } ?: "-"

/** Rata-rata respons besar: "121 ms" (mono). */
fun formatMsRounded(value: Double?): String {
    if (value == null) return "-"
    val rounded = Math.round(value)
    return "$rounded ms"
}

fun formatClock(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(millis).atZone(zone).format(ClockFmt)

fun formatDateId(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(millis).atZone(zone).format(DateFmt)

fun formatShortDateId(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(millis).atZone(zone).format(ShortDayFmt)

/** Waktu relatif ringkas: "baru saja", "30 dtk lalu", "2 menit lalu", "3 jam lalu", "2 hari lalu". */
fun relativeText(timestampMillis: Long?, nowMillis: Long): String = when (val rel = relativeTime(timestampMillis, nowMillis)) {
    null -> "-"
    RelativeTime.JustNow -> "baru saja"
    is RelativeTime.Seconds -> "${rel.value} dtk lalu"
    is RelativeTime.Minutes -> "${rel.value} menit lalu"
    is RelativeTime.Hours -> "${rel.value} jam lalu"
    is RelativeTime.Days -> "${rel.value} hari lalu"
}

/** Durasi ringkas untuk insiden: "4 mnt", "1j 5m", "2h 10m", "<1 mnt". */
fun formatDurationCompact(durationMs: Long): String {
    if (durationMs < 60_000L) return "<1 mnt"
    val totalMinutes = durationMs / 60_000L
    if (totalMinutes < 60L) return "$totalMinutes mnt"
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return if (totalMinutes < 24 * 60) {
        if (minutes == 0L) "${hours}j" else "${hours}j ${minutes}m"
    } else {
        val days = totalMinutes / (24 * 60)
        val remHours = (totalMinutes % (24 * 60)) / 60
        if (remHours == 0L) "$days h" else "$days h $remHours j"
    }
}

/** "2 j 18 m" untuk durasi online 24 jam. */
fun formatOnlineDuration(durationMs: Long): String {
    val totalMinutes = durationMs / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return "$hours j $minutes m"
}

fun errorLabel(type: CheckErrorType?): String = when (type) {
    CheckErrorType.TIMEOUT -> "Timeout"
    CheckErrorType.DNS -> "DNS gagal"
    CheckErrorType.CONNECTION -> "Koneksi ditolak"
    CheckErrorType.SSL -> "Error SSL"
    CheckErrorType.HTTP_STATUS -> "Status HTTP"
    CheckErrorType.KEYWORD -> "Keyword tidak ada"
    CheckErrorType.UNKNOWN -> "Gagal"
    null -> "Gagal"
}

fun errorLabel(raw: String?): String {
    if (raw == null) return "Gagal"
    val type = CheckErrorType.entries.firstOrNull { it.name == raw }
    return errorLabel(type)
}

/** Label protokol ringkas: "TLSv1.3" -> "TLS 1.3". */
fun protocolLabel(raw: String?): String {
    if (raw.isNullOrBlank()) return "-"
    return raw.replace("TLSv", "TLS ").replace("TLSV", "TLS ")
}

fun monitorDisplayLabel(status: MonitorDisplayStatus): String = when (status) {
    MonitorDisplayStatus.UP -> "Normal"
    MonitorDisplayStatus.DEGRADED -> "Lambat"
    MonitorDisplayStatus.DOWN -> "Down"
    MonitorDisplayStatus.PAUSED -> "Dijeda"
    MonitorDisplayStatus.UNKNOWN -> "Belum dicek"
}

fun statusIcon(status: MonitorDisplayStatus): ImageVector = when (status) {
    MonitorDisplayStatus.UP -> Ic.CheckCircle
    MonitorDisplayStatus.DEGRADED -> Ic.Schedule
    MonitorDisplayStatus.DOWN -> Ic.Warning
    MonitorDisplayStatus.PAUSED -> Ic.PauseCircle
    MonitorDisplayStatus.UNKNOWN -> Ic.Schedule
}

@Composable
fun statusColor(status: MonitorDisplayStatus): Color {
    val c = MaterialTheme.upWatchColors
    return when (status) {
        MonitorDisplayStatus.UP -> c.statusNormal
        MonitorDisplayStatus.DEGRADED -> c.statusSlow
        MonitorDisplayStatus.DOWN -> c.statusDown
        MonitorDisplayStatus.PAUSED, MonitorDisplayStatus.UNKNOWN -> c.statusPaused
    }
}

fun lastCheckSummary(monitor: Monitor, lastErrorName: String? = null): String {
    val status = monitor.displayStatus()
    return when (status) {
        MonitorDisplayStatus.UP -> {
            val suffix = if (monitor.deviceKind == DeviceKind.HOME_DEVICE) " LAN" else ""
            "Normal \u00b7 ${formatResponseCompact(monitor.lastResponseTimeMs)}$suffix"
        }
        MonitorDisplayStatus.DEGRADED -> "Lambat \u00b7 ${formatResponseCompact(monitor.lastResponseTimeMs)}"
        MonitorDisplayStatus.DOWN -> "${errorLabel(lastErrorName)} sejak ${monitor.lastStatusChangeAt?.let { formatClock(it) } ?: "-"}"
        MonitorDisplayStatus.PAUSED -> "Dijeda \u00b7 Tidak dicek"
        MonitorDisplayStatus.UNKNOWN -> "Belum dicek"
    }
}


// ---------------------------------------------------------------------------
// Komponen dasar
// ---------------------------------------------------------------------------

@Composable
fun BrandWordmark(modifier: Modifier = Modifier, style: TextStyle = AppText.titleLg) {
    val c = MaterialTheme.upWatchColors
    Row(modifier = modifier, verticalAlignment = Alignment.Bottom) {
        Text("Up", style = style, color = c.onSurface)
        Text("Watch", style = style, color = c.primary)
    }
}

@Composable
fun IconBoxButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    containerColor: Color? = null,
    borderColor: Color? = null,
    tint: Color? = null,
    size: Dp = 40.dp,
) {
    val c = MaterialTheme.upWatchColors
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        val shape = RoundedCornerShape(12.dp)
        val surface = if (containerColor != null || borderColor != null) {
            Modifier.glassSurface(GlassLevel.Solid, shape = shape, tint = containerColor, border = borderColor)
        } else {
            Modifier.glassSurface(GlassLevel.Glass, shape = shape)
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .then(surface)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = contentDescription, tint = tint ?: c.onSurface, modifier = Modifier.size(20.dp))
        }
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 1.dp)
                    .heightIn(min = 17.dp)
                    .widthIn(min = 17.dp)
                    .clip(CircleShape)
                    .background(c.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    style = AppText.labelSm.copy(fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold),
                    color = c.onPrimary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}

/** Top bar layar utama (tab): wordmark + tombol tambah + lonceng notifikasi. */
@Composable
fun RootTopBar(
    unreadCount: Int,
    onAdd: () -> Unit,
    onNotifications: () -> Unit,
    modifier: Modifier = Modifier,
    addContentDescription: String = "Tambah monitor",
    notifContentDescription: String = "Notifikasi",
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .scrollEdgeEffect(ScrollEdge.Top)
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BrandWordmark()
        Spacer(Modifier.weight(1f))
        IconBoxButton(Ic.Add, addContentDescription, onAdd)
        Spacer(Modifier.width(8.dp))
        IconBoxButton(Ic.Notifications, notifContentDescription, onNotifications, badgeCount = unreadCount)
    }
}

@Composable
fun ScreenTitle(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
) {
    val c = MaterialTheme.upWatchColors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(title, style = AppText.headlineLg, color = c.onSurface, modifier = Modifier.weight(1f))
        if (trailing != null) {
            Text(
                trailing,
                style = AppText.labelSmNum,
                color = c.onSurfaceMuted,
                modifier = Modifier.padding(bottom = 4.dp, start = 12.dp),
            )
        }
    }
}

/** Top bar dengan tombol kembali (40dp) + judul (+ subjudul) + aksi kanan. */
@Composable
fun BackTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleStyle: TextStyle = AppText.titleLg,
    subtitleStyle: TextStyle = AppText.labelSmNum,
    subtitleColor: Color? = null,
    backIcon: ImageVector = Ic.ArrowBack,
    backContentDescription: String? = "Kembali",
    actions: @Composable RowScope.() -> Unit = {},
) {
    val c = MaterialTheme.upWatchColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .scrollEdgeEffect(ScrollEdge.Top)
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBoxButton(backIcon, backContentDescription, onBack)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = titleStyle, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = subtitleStyle,
                    color = subtitleColor ?: c.onSurfaceMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        actions()
    }
}

@Composable
fun IconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    background: Color? = null,
    border: Color? = null,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    radius: Dp = 12.dp,
) {
    val c = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(radius)
    val surface = Modifier.glassSurface(
        level = GlassLevel.Solid,
        shape = shape,
        tint = background ?: c.surfaceContainerHigh,
        border = border,
    )
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .then(surface),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint ?: c.onSurfaceMuted, modifier = Modifier.size(iconSize))
    }
}

@Composable
fun V2Card(
    modifier: Modifier = Modifier,
    background: Color? = null,
    border: Color? = null,
    radius: Dp = 18.dp,
    padding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    val base = modifier.glassSurface(GlassLevel.Solid, shape = shape, tint = background, border = border)
    Column(
        modifier = (if (onClick != null) base.clickable(onClick = onClick) else base).padding(padding),
        content = content,
    )
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    height: Dp = 48.dp,
) {
    val c = MaterialTheme.upWatchColors
    val bg = if (enabled) c.primary else c.primary.copy(alpha = 0.35f)
    val fg = if (enabled) c.onPrimary else c.onPrimary.copy(alpha = 0.75f)
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .heightIn(min = height)
            .clip(shape)
            .background(bg)
            .border(1.dp, c.onPrimary.copy(alpha = if (enabled) 0.20f else 0.08f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = AppText.labelLg, color = fg, textAlign = TextAlign.Center)
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    height: Dp = 48.dp,
) {
    val c = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .heightIn(min = height)
            .glassSurface(GlassLevel.Glass, shape = shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (enabled) c.onSurface else c.onSurfaceMuted, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = AppText.labelLg, color = if (enabled) c.onSurface else c.onSurfaceMuted, textAlign = TextAlign.Center)
    }
}

/** Tombol ikon 40dp dengan latar transparan (mis. refresh di kartu grup). */
@Composable
fun GhostIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    size: Dp = 36.dp,
) {
    val c = MaterialTheme.upWatchColors
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint ?: c.onSurfaceMuted, modifier = Modifier.size(18.dp))
    }
}

@Composable
fun V2Divider(modifier: Modifier = Modifier, color: Color? = null) {
    val c = MaterialTheme.upWatchColors
    Box(modifier.fillMaxWidth().height(1.dp).background(color ?: c.outline))
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val c = MaterialTheme.upWatchColors
    // Label bagian tampil langsung di atas latar (bisa foto), jadi pakai tinta penuh agar terbaca di mode terang.
    Text(text, style = AppText.labelMd, color = c.onSurface, modifier = modifier)
}

/** Chip filter dengan angka (Semua 6, Down 1, ...). */
@Composable
fun FilterPill(
    label: String,
    count: Int? = null,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(999.dp)
    val surface = if (selected) {
        Modifier.background(c.onSurface).border(1.dp, c.onSurface, shape)
    } else {
        Modifier.glassSurface(GlassLevel.Glass, shape = shape)
    }
    Row(
        modifier = modifier
            .height(36.dp)
            .clip(shape)
            .then(surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = AppText.labelMd, color = if (selected) c.surface else c.onSurfaceMuted)
        if (count != null) {
            Spacer(Modifier.width(4.dp))
            Text(
                count.toString(),
                style = AppText.monoXs,
                color = if (selected) c.surface.copy(alpha = 0.8f) else c.onSurfaceMuted,
            )
        }
    }
}

/** Chip pilihan (tipe record DNS, interval, dll) tanpa angka; tinggi 36dp. */
@Composable
fun ChoicePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 36.dp,
    horizontalPadding: Dp = 12.dp,
) {
    val c = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(999.dp)
    val surface = if (selected) {
        Modifier.background(c.onSurface).border(1.dp, c.onSurface, shape)
    } else {
        Modifier.glassSurface(GlassLevel.Glass, shape = shape)
    }
    Box(
        modifier = modifier
            .heightIn(min = height)
            .clip(shape)
            .then(surface)
            .clickable(onClick = onClick)
            .padding(horizontal = horizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = AppText.labelMd, color = if (selected) c.surface else c.onSurfaceMuted)
    }
}

/** Segmented control rentang waktu (1J/24J/7H/30H); pilihan aktif pill terang. */
@Composable
fun RangeTabs(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.upWatchColors
    val container = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(GlassLevel.Glass, shape = container)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) c.onSurface else Color.Transparent)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = AppText.monoSm,
                    color = if (selected) c.surface else c.onSurfaceMuted,
                )
            }
        }
    }
}

/** Segmented control dengan pill aksen (mode tema, HTTP/TCP). */
@Composable
fun AccentSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    accentFill: Boolean = true,
    leadingIcons: List<ImageVector?>? = null,
) {
    val c = MaterialTheme.upWatchColors
    val container = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(GlassLevel.Glass, shape = container)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val pillBg = if (!selected) Color.Transparent else if (accentFill) c.primary else c.onSurface
            val fg = when {
                !selected -> c.onSurfaceMuted
                accentFill -> c.onPrimary
                else -> c.surface
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(pillBg)
                    .clickable { onSelect(index) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val icon = leadingIcons?.getOrNull(index)
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(label, style = AppText.labelMd, color = fg)
            }
        }
    }
}

/** Switch visual 44x24 dengan area tekan 48dp. */
@Composable
fun V2Switch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = MaterialTheme.upWatchColors
    val trackColor = when {
        !enabled -> c.surfaceContainerHigh.copy(alpha = 0.6f)
        checked -> c.primary
        else -> c.surfaceContainerHigh
    }
    val thumbColor = when {
        !enabled -> c.onSurfaceMuted.copy(alpha = 0.5f)
        checked -> c.onPrimary
        else -> c.onSurfaceMuted
    }
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(width = 48.dp, height = 48.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = { onCheckedChange(!checked) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 24.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(trackColor)
                .then(if (!checked && enabled) Modifier.border(1.dp, c.outline, RoundedCornerShape(999.dp)) else Modifier),
        ) {
            Box(
                modifier = Modifier
                    .padding(start = if (checked) 23.dp else 3.dp, top = 3.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(thumbColor),
            )
        }
    }
}

/** Badge outline pill: ikon + label (Normal, SSL Valid, Eksperimental, Baru). */
@Composable
fun OutlineBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .border(1.dp, color.copy(alpha = 0.55f), shape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(3.dp))
        }
        Text(text, style = AppText.labelSm, color = color)
    }
}

/** Badge status pada header detail: pill outline berikon. */
@Composable
fun StatusBadge(status: MonitorDisplayStatus, modifier: Modifier = Modifier) {
    val color = statusColor(status)
    OutlineBadge(text = monitorDisplayLabel(status), color = color, icon = statusIcon(status), modifier = modifier)
}

/** Label status inline: ikon + teks berwarna. */
@Composable
fun InlineStatus(
    status: MonitorDisplayStatus,
    modifier: Modifier = Modifier,
    iconSize: Dp = 14.dp,
) {
    val color = statusColor(status)
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(statusIcon(status), contentDescription = null, tint = color, modifier = Modifier.size(iconSize))
        Spacer(Modifier.width(4.dp))
        Text(monitorDisplayLabel(status), style = AppText.bodyMd.copy(fontWeight = FontWeight.Medium), color = color)
    }
}

/**
 * Baris status kartu monitor: "Normal · 737 ms" / "Lambat · 2,4 s" berwarna penuh,
 * sedangkan Down memisahkan label merah + ringkasan error abu-abu.
 */
@Composable
fun MonitorStatusLine(
    status: MonitorDisplayStatus,
    summary: String,
    modifier: Modifier = Modifier,
    iconSize: Dp = 14.dp,
) {
    val c = MaterialTheme.upWatchColors
    val color = statusColor(status)
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(statusIcon(status), contentDescription = null, tint = color, modifier = Modifier.size(iconSize))
        Spacer(Modifier.width(4.dp))
        if (status == MonitorDisplayStatus.DOWN) {
            Text(
                text = monitorDisplayLabel(status),
                style = AppText.bodyMd.copy(fontWeight = FontWeight.Medium),
                color = color,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = summary,
                style = AppText.bodyMd,
                color = c.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            Text(
                text = summary,
                style = AppText.bodyMd.copy(fontWeight = FontWeight.Medium),
                color = if (status == MonitorDisplayStatus.UP || status == MonitorDisplayStatus.DEGRADED) color else c.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun V2TextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    mono: Boolean = false,
    isError: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    minHeight: Dp = 48.dp,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val c = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(16.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = singleLine,
        textStyle = (if (mono) AppText.monoSm else AppText.bodyMd).copy(color = if (enabled) c.onSurface else c.onSurfaceMuted),
        cursorBrush = SolidColor(c.primary),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = visualTransformation,
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeight)
                    .clip(shape)
                    .background(c.background)
                    .border(1.dp, if (isError) c.statusDown else c.outline, shape)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (leadingIcon != null) {
                        Icon(leadingIcon, contentDescription = null, tint = c.onSurfaceMuted, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty() && placeholder.isNotEmpty()) {
                            Text(
                                placeholder,
                                style = if (mono) AppText.monoSm else AppText.bodyMd,
                                color = c.onSurfaceMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        inner()
                    }
                }
            }
        },
    )
}

/** Masking rahasia: hanya 4 karakter terakhir yang terlihat, sisanya tanda titik (panjang tetap). */
class PartialMaskVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val transformed = when {
            raw.isEmpty() -> ""
            raw.length <= TAIL -> "\u2022".repeat(raw.length)
            else -> "\u2022".repeat(raw.length - TAIL) + raw.takeLast(TAIL)
        }
        return TransformedText(AnnotatedString(transformed), OffsetMapping.Identity)
    }

    private companion object {
        const val TAIL = 4
    }
}

/** Baris pengaturan: ikon tile + judul + subjudul + trailing (chevron / toggle / nilai). */
@Composable
fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    titleColor: Color? = null,
    iconTint: Color? = null,
    iconBackground: Color? = null,
    iconBorder: Color? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = { Chevron() },
) {
    val c = MaterialTheme.upWatchColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, tint = iconTint, background = iconBackground, border = iconBorder)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = AppText.titleMd, color = titleColor ?: c.onSurface)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = AppText.labelMd, color = c.onSurfaceMuted)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
    }
}

@Composable
fun Chevron(tint: Color? = null) {
    val c = MaterialTheme.upWatchColors
    Icon(Ic.ChevronRight, contentDescription = null, tint = tint ?: c.onSurfaceMuted, modifier = Modifier.size(18.dp))
}

@Composable
fun ToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    titleColor: Color? = null,
) {
    val c = MaterialTheme.upWatchColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = AppText.titleMd, color = titleColor ?: if (enabled) c.onSurface else c.onSurfaceMuted)
            if (subtitle != null) {
                Text(subtitle, style = AppText.labelMd, color = c.onSurfaceMuted)
            }
        }
        V2Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

/** Kartu statistik 2x2: label muted + angka besar mono. */
@Composable
fun StatCard(
    label: String,
    value: String,
    valueColor: Color? = null,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.upWatchColors
    V2Card(modifier = modifier, padding = PaddingValues(16.dp)) {
        Text(label, style = AppText.labelMd, color = c.onSurfaceMuted)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            if (value.endsWith(" ms")) {
                Text(
                    value.removeSuffix(" ms"),
                    style = AppText.headlineMd,
                    color = valueColor ?: c.onSurface,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    "ms",
                    style = AppText.headlineMd,
                    color = valueColor ?: c.onSurface,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            } else {
                Text(value, style = AppText.headlineMd, color = valueColor ?: c.onSurface)
            }
        }
    }
}

/** Kotak info abu (catatan) dengan ikon info. */
@Composable
fun InfoNote(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Ic.Info,
    iconTint: Color? = null,
    background: Color? = null,
) {
    val c = MaterialTheme.upWatchColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(
                GlassLevel.Solid,
                shape = RoundedCornerShape(12.dp),
                tint = background ?: c.surfaceContainerHigh,
            )
            .padding(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(icon, contentDescription = null, tint = iconTint ?: c.onSurfaceMuted, modifier = Modifier.size(16.dp).padding(top = 1.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = AppText.labelMd, color = c.onSurfaceMuted, modifier = Modifier.weight(1f))
    }
}

// ---------------------------------------------------------------------------
// Modal "flying card"
// ---------------------------------------------------------------------------

@Composable
fun V2Modal(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val c = MaterialTheme.upWatchColors
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window
            window?.setDimAmount(0f)
        }
        val shape = RoundedCornerShape(20.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (c.dark) c.surfaceContainer.copy(alpha = 0.72f)
                    else c.onSurface.copy(alpha = 0.42f),
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest,
                ),
            contentAlignment = Alignment.Center,
        ) {
            GlassSurface(
                level = GlassLevel.Glass,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .shadow(
                        elevation = 24.dp,
                        shape = shape,
                        ambientColor = c.onSurface.copy(alpha = 0.35f),
                        spotColor = c.onSurface.copy(alpha = 0.35f),
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                shape = shape,
                tint = c.surfaceContainer,
                border = c.outline,
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp), content = content)
            }
        }
    }
}

@Composable
fun ModalHeader(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClose: (() -> Unit)? = null,
    titleColor: Color? = null,
    iconTint: Color? = null,
) {
    val c = MaterialTheme.upWatchColors
    Row(verticalAlignment = Alignment.Top) {
        IconTile(icon, tint = iconTint ?: c.onSurfaceMuted)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).padding(top = 4.dp)) {
            Text(title, style = AppText.titleLg, color = titleColor ?: c.onSurface)
            if (subtitle != null) {
                Text(subtitle, style = AppText.bodyMd, color = c.onSurfaceMuted)
            }
        }
        if (onClose != null) {
            IconBoxButton(
                Ic.Close,
                "Tutup",
                onClose,
                containerColor = c.surfaceContainerHigh,
                borderColor = Color.Transparent,
                tint = c.onSurfaceMuted,
            )
        }
    }
}

/** Dialog konfirmasi (hapus riwayat, hapus grup, hapus monitor). */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    dismissText: String = "Batal",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = true,
) {
    val c = MaterialTheme.upWatchColors
    V2Modal(onDismissRequest = onDismiss) {
        Row(verticalAlignment = Alignment.Top) {
            IconTile(
                Ic.Warning,
                tint = if (destructive) c.statusDown else c.onSurfaceMuted,
                background = if (destructive) c.errorContainer else c.surfaceContainerHigh,
                border = if (destructive) c.errorBorder else c.outline,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = AppText.titleLg, color = c.onSurface, modifier = Modifier.padding(top = 6.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(message, style = AppText.bodyMd, color = c.onSurfaceMuted)
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton(dismissText, onClick = onDismiss, modifier = Modifier.weight(1f))
            PrimaryButton(confirmText, onClick = onConfirm, modifier = Modifier.weight(1f))
        }
    }
}

/** Menu dropdown kecil (more_vert) dengan item teks + ikon. */
@Composable
fun V2DropdownMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(c.surfaceContainer),
    ) {
        content()
    }
}

@Composable
fun V2MenuItem(
    text: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    tint: Color? = null,
) {
    val c = MaterialTheme.upWatchColors
    DropdownMenuItem(
        text = { Text(text, style = AppText.bodyMd, color = tint ?: c.onSurface) },
        leadingIcon = icon?.let {
            { Icon(it, contentDescription = null, tint = tint ?: c.onSurfaceMuted, modifier = Modifier.size(18.dp)) }
        },
        onClick = onClick,
    )
}

/** Ringkasan status check terakhir untuk header detail / hasil tes. */
fun sslStatus(monitor: Monitor, nowMillis: Long): Triple<SslHealth, Int, String>? {
    val notAfter = monitor.sslNotAfter ?: return null
    val daysLeft = SslEvaluator.daysLeft(notAfter, nowMillis)
    val health = SslEvaluator.health(daysLeft, monitor.sslWarnDays)
    val title = when (health) {
        SslHealth.VALID -> "Valid \u00b7 $daysLeft hari lagi"
        SslHealth.EXPIRING -> "Akan berakhir \u00b7 $daysLeft hari lagi"
        SslHealth.EXPIRED -> "Kedaluwarsa"
    }
    return Triple(health, daysLeft, title)
}

/** Deskripsi teks grafik untuk aksesibilitas. */
fun seriesDescription(series: List<SeriesBucket>): String {
    val values = series.mapNotNull { it.averageResponseMs }
    val failed = series.count { it.status == com.upwatch.app.domain.model.BucketStatus.DOWN }
    return if (values.isEmpty()) "Belum ada data grafik" else
        "Grafik respons, ${values.size} titik, rata-rata ${formatMsRounded(values.average())}, $failed titik gagal"
}

/** Judul status alert untuk feed Notifikasi. */
fun alertStatusLabel(type: AlertType): String = when (type) {
    AlertType.DOWN -> "Down"
    AlertType.RECOVERED -> "Pulih"
    AlertType.SLOW -> "Lambat"
    AlertType.BACK_TO_NORMAL -> "Normal kembali"
    AlertType.SSL_EXPIRING -> "SSL akan kedaluwarsa"
    AlertType.SSL_EXPIRED -> "SSL kedaluwarsa"
}

@Composable
fun alertColor(type: AlertType): Color {
    val c = MaterialTheme.upWatchColors
    return when (type) {
        AlertType.DOWN, AlertType.SSL_EXPIRED -> c.statusDown
        AlertType.RECOVERED, AlertType.BACK_TO_NORMAL -> c.statusNormal
        AlertType.SLOW, AlertType.SSL_EXPIRING -> c.statusSlow
    }
}

/** Jam singkat sebuah alert di feed (hari ini -> "14.32", sebelumnya -> "Kemarin"/"26 Des"). */
fun alertTimeLabel(alert: AlertEvent, nowMillis: Long, today: Boolean): String =
    if (today) formatClock(alert.timestamp) else com.upwatch.app.domain.logic.AlertGrouping.dateLabel(alert.timestamp, nowMillis)

fun checkSuccessSummary(result: CheckResult, monitorType: MonitorType): String {
    val ms = formatResponseCompact(result.responseTimeMs)
    return when {
        !result.isSuccess -> errorLabel(result.errorType)
        monitorType == MonitorType.HTTP && result.statusCode != null -> "$ms \u00b7 HTTP ${result.statusCode}"
        else -> "$ms \u00b7 Terbuka"
    }
}

fun checkFailedSummary(result: CheckResult): String = errorLabel(result.errorType)

/** Tanggal lahir "6 Mar 2027" untuk SSL. */
fun formatSslDate(millis: Long): String = formatDateId(millis)
