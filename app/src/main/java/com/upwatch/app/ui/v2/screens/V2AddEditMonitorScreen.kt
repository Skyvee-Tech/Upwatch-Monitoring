package com.upwatch.app.ui.v2.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upwatch.app.domain.logic.MonitorFormError
import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.DeviceKind
import com.upwatch.app.domain.model.HttpMethod
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorType
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.V2AddEditMonitorViewModel
import com.upwatch.app.domain.logic.IntervalOptionsLogic
import com.upwatch.app.ui.v2.V2IntervalOptions
import com.upwatch.app.ui.v2.kit.AccentSegmented
import com.upwatch.app.ui.v2.kit.BackTopBar
import com.upwatch.app.ui.v2.kit.ChoicePill
import com.upwatch.app.ui.v2.kit.Ic
import com.upwatch.app.ui.v2.kit.InfoNote
import com.upwatch.app.ui.v2.kit.PrimaryButton
import com.upwatch.app.ui.v2.kit.IconBoxButton
import com.upwatch.app.ui.v2.kit.MonitorIconTile
import com.upwatch.app.ui.v2.kit.SecondaryButton
import com.upwatch.app.ui.v2.kit.ToggleRow
import com.upwatch.app.ui.v2.kit.V2Card
import com.upwatch.app.ui.v2.kit.V2Divider
import com.upwatch.app.ui.v2.kit.V2DropdownMenu
import com.upwatch.app.ui.v2.kit.V2MenuItem
import com.upwatch.app.ui.v2.kit.V2TextField
import com.upwatch.app.ui.v2.kit.errorLabel
import com.upwatch.app.ui.v2.kit.formatResponseCompact

private fun formErrorText(error: MonitorFormError?): String? = when (error) {
    null -> null
    MonitorFormError.NAME_REQUIRED -> "Nama monitor wajib diisi."
    MonitorFormError.TARGET_REQUIRED -> "Alamat target wajib diisi."
    MonitorFormError.UNSUPPORTED_SCHEME -> "Hanya http:// atau https:// yang didukung."
    MonitorFormError.INVALID_HTTP_TARGET -> "Alamat belum valid. Periksa formatnya."
    MonitorFormError.INVALID_TCP_TARGET -> "Format alamat TCP harus host:port, misalnya 192.168.1.10:22."
    MonitorFormError.INVALID_TCP_PORT -> "Port harus antara 1 dan 65535."
    MonitorFormError.INVALID_TIMEOUT -> "Timeout harus antara 1 dan 60 detik."
    MonitorFormError.INVALID_STATUS_RANGE -> "Rentang status harus 100-599 dan Minimal tidak lebih besar dari Maksimal."
    MonitorFormError.INVALID_SLOW_THRESHOLD -> "Batas lambat harus antara 100 dan 60000 ms."
}

/** Form Tambah/Ubah Monitor: jenis, target, grup, interval, pengaturan lanjutan, tes, dan simpan. */
@Composable
fun V2AddEditMonitorScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: V2AddEditMonitorViewModel = hiltViewModel(),
) {
    val c = MaterialTheme.upWatchColors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val validation = state.validation
    // Error baru tampil setelah pengguna mencoba simpan/tes atau mengetik target tidak valid.
    var attempted by remember { mutableStateOf(false) }
    // ICMP Ping ditampilkan sesuai desain tapi belum didukung; tap menampilkan penjelasan jujur.
    var icmpNotice by remember { mutableStateOf(false) }
    var showCustomInterval by remember { mutableStateOf(false) }
    val iconPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.onIconPicked(uri)
    }

    LaunchedEffect(state.saved) {
        if (state.saved) onSaved()
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            BackTopBar(
                title = if (state.isEditing) "Ubah Monitor" else "Tambah Monitor",
                onBack = onBack,
                backIcon = Ic.Close,
                backContentDescription = "Tutup",
            )
            when {
                state.isLoading -> Box(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = c.primary, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                }
                state.loadFailed -> Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        state.loadError ?: "Gagal memuat monitor.",
                        style = AppText.bodyMd,
                        color = c.statusDown,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    SecondaryButton("Coba lagi", onClick = viewModel::retryLoad)
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                            .padding(top = 8.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            AccentSegmented(
                                options = listOf("HTTP", "TCP", "ICMP Ping"),
                                selectedIndex = if (state.type == MonitorType.HTTP) 0 else 1,
                                onSelect = { index ->
                                    icmpNotice = index == 2
                                    if (index == 0) viewModel.onTypeChange(MonitorType.HTTP)
                                    if (index == 1) viewModel.onTypeChange(MonitorType.TCP)
                                },
                                accentFill = false,
                                leadingIcons = listOf(Ic.Language, Ic.Hub, Ic.Analytics),
                            )
                            Text(
                                text = when {
                                    icmpNotice -> "ICMP Ping belum didukung di build ini. Gunakan HTTP atau TCP."
                                    state.type == MonitorType.HTTP -> "Memantau status kode HTTP, waktu respons, dan masa berlaku SSL."
                                    else -> "Memantau apakah port TCP terbuka pada host, misalnya router atau server lokal."
                                },
                                style = AppText.labelSm,
                                color = if (icmpNotice) c.statusSlow else c.onSurfaceMuted,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }

                        // Kartu 1: identitas, target, dan grup.
                        V2Card(padding = PaddingValues(16.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    MonitorIconTile(
                                        monitor = Monitor(
                                            name = state.name,
                                            type = state.type,
                                            target = state.target,
                                            deviceKind = state.deviceKind,
                                            customIconPath = state.customIconPath,
                                        ),
                                        size = 52.dp,
                                        iconSize = 24.dp,
                                        radius = 14.dp,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("Ikon Monitor", style = AppText.titleMd, color = c.onSurface)
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            when {
                                                state.isIconBusy -> "Memproses gambar..."
                                                state.customIconPath != null -> "Ikon kustom aktif."
                                                else -> "Pilih dari galeri atau file manager."
                                            },
                                            style = AppText.labelSm,
                                            color = c.onSurfaceMuted,
                                        )
                                    }
                                    if (state.customIconPath != null) {
                                        IconBoxButton(
                                            icon = Ic.Close,
                                            contentDescription = "Hapus ikon kustom",
                                            onClick = viewModel::onIconRemoved,
                                            size = 48.dp,
                                        )
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    SecondaryButton(
                                        text = if (state.customIconPath == null) "Pilih" else "Ganti",
                                        onClick = { iconPicker.launch("image/*") },
                                        enabled = !state.isIconBusy,
                                        height = 48.dp,
                                    )
                                }
                                state.iconError?.let { FormError(it) }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    FormLabel("Nama Monitor")
                                    V2TextField(
                                        value = state.name,
                                        onValueChange = viewModel::onNameChange,
                                        placeholder = "Contoh: Website Utama",
                                        isError = attempted && validation.nameError != null,
                                    )
                                    if (attempted) FormError(formErrorText(validation.nameError))
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    FormLabel(if (state.type == MonitorType.HTTP) "Alamat (URL)" else "Alamat (host:port)")
                                    val targetError = if (attempted || state.target.isNotBlank()) validation.targetError else null
                                    V2TextField(
                                        value = state.target,
                                        onValueChange = viewModel::onTargetChange,
                                        placeholder = if (state.type == MonitorType.HTTP) "https://contoh.com" else "192.168.1.10:5432",
                                        mono = true,
                                        isError = targetError != null,
                                        keyboardType = KeyboardType.Uri,
                                    )
                                    val targetErrorText = formErrorText(targetError)
                                    if (targetErrorText != null) {
                                        FormError(targetErrorText)
                                    } else {
                                        Text(
                                            text = if (state.type == MonitorType.HTTP) {
                                                "Sertakan skema http:// atau https://"
                                            } else {
                                                "Contoh: 192.168.1.10:5432 atau router.local:22"
                                            },
                                            style = AppText.labelSm,
                                            color = c.onSurfaceMuted,
                                            modifier = Modifier.padding(horizontal = 4.dp),
                                        )
                                    }
                                }
                                if (validation.duplicateWarning) {
                                    InfoNote(
                                        "Target ini sudah dipantau monitor lain.",
                                        icon = Ic.Warning,
                                        iconTint = c.statusSlow,
                                    )
                                }
                                if (validation.limitReached) {
                                    FormError("Batas 50 monitor tercapai. Hapus monitor lain sebelum menambah yang baru.")
                                }

                                GroupDropdownField(
                                    selectedName = state.selectedGroup?.name,
                                    groups = state.groups.map { it.id to it.name },
                                    onSelect = { id ->
                                        viewModel.onGroupSelect(id)
                                    },
                                    onNewGroup = {
                                        if (!state.addingGroup) viewModel.onToggleAddGroup()
                                    },
                                )
                                if (state.addingGroup) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            "Nama grup baru",
                                            style = AppText.labelSm,
                                            color = c.onSurfaceMuted,
                                            modifier = Modifier.padding(horizontal = 4.dp),
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            V2TextField(
                                                value = state.newGroupName,
                                                onValueChange = viewModel::onNewGroupNameChange,
                                                placeholder = "Mis. Layanan Klien",
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            PrimaryButton(
                                                text = "Tambah",
                                                onClick = viewModel::createGroup,
                                                enabled = state.newGroupName.isNotBlank(),
                                                height = 48.dp,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Kartu 2: interval + pengaturan lanjutan.
                        V2Card(padding = PaddingValues(16.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "Interval Pengecekan",
                                        style = AppText.labelMd,
                                        color = c.onSurfaceMuted,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        IntervalOptionsLogic.shortLabel(state.intervalSeconds),
                                        style = AppText.monoSm,
                                        color = c.onSurface,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    V2IntervalOptions.forEach { minutes ->
                                        val selected = state.intervalSeconds == minutes * 60
                                        val shape = RoundedCornerShape(999.dp)
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(shape)
                                                .background(if (selected) c.onSurface else c.surface)
                                                .border(1.dp, if (selected) Color.Transparent else c.outline, shape)
                                                .clickable { viewModel.onIntervalChangeSeconds(minutes * 60) },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                IntervalOptionsLogic.shortLabel(minutes * 60),
                                                style = AppText.labelMd,
                                                color = if (selected) c.surface else c.onSurfaceMuted,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                                // Pill kustom: buka modal detik/menit/jam; nilai di luar preset tampil terpilih.
                                val isCustom = V2IntervalOptions.none { it * 60 == state.intervalSeconds }
                                val customShape = RoundedCornerShape(999.dp)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clip(customShape)
                                        .background(if (isCustom) c.onSurface else c.surface)
                                        .border(1.dp, if (isCustom) Color.Transparent else c.outline, customShape)
                                        .clickable { showCustomInterval = true },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        if (isCustom) {
                                            "${IntervalOptionsLogic.shortLabel(state.intervalSeconds)} \u00b7 kustom"
                                        } else {
                                            "Kustom (detik/menit/jam)"
                                        },
                                        style = AppText.labelMd,
                                        color = if (isCustom) c.surface else c.onSurfaceMuted,
                                        maxLines = 1,
                                    )
                                }
                                Text(
                                    "Interval di bawah 15 menit dicek tiap detik selama aplikasi terbuka; " +
                                        "cek latar belakang mengikuti batas WorkManager Android (minimum 15 menit).",
                                    style = AppText.labelSm,
                                    color = c.onSurfaceMuted,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )

                                V2Divider()

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = viewModel::onToggleAdvanced)
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "Pengaturan lanjutan",
                                        style = AppText.titleMd,
                                        color = c.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(
                                        imageVector = if (state.advancedExpanded) Ic.ExpandLess else Ic.ExpandMore,
                                        contentDescription = null,
                                        tint = c.onSurfaceMuted,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }

                                if (state.advancedExpanded) {
                                    AdvancedSettings(
                                        state = state,
                                        validation = validation,
                                        viewModel = viewModel,
                                    )
                                }
                            }
                        }

                        // Kartu 3: tes koneksi sebelum simpan.
                        V2Card(padding = PaddingValues(16.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Uji Koneksi", style = AppText.titleMd, color = c.onSurface)
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            "Pastikan target merespons sebelum disimpan",
                                            style = AppText.bodyMd,
                                            color = c.onSurfaceMuted,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    SecondaryButton(
                                        text = if (state.isTesting) "Menguji..." else "Tes",
                                        onClick = {
                                            attempted = true
                                            viewModel.testNow()
                                        },
                                        enabled = !state.isTesting && !state.isSaving,
                                        icon = Ic.PlayArrow,
                                    )
                                }
                                state.testResult?.let { result ->
                                    val ok = result.isSuccess
                                    val mainColor = if (ok) c.statusNormal else c.statusDown
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(c.background)
                                            .border(1.dp, c.outline, RoundedCornerShape(12.dp))
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = if (ok) Ic.CheckCircle else Ic.Warning,
                                            contentDescription = null,
                                            tint = mainColor,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = if (ok) "Normal" else "Gagal",
                                                style = AppText.bodyMd,
                                                color = mainColor,
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "\u00b7 ${formatResponseCompact(result.responseTimeMs)}",
                                                style = AppText.monoSm,
                                                color = c.onSurface,
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "\u00b7 " + when {
                                                    ok && result.statusCode != null -> "HTTP ${result.statusCode}"
                                                    ok -> "Terbuka"
                                                    result.errorType == CheckErrorType.TIMEOUT -> "Timeout"
                                                    else -> errorLabel(result.errorType)
                                                },
                                                style = AppText.monoSm,
                                                color = c.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text("Baru saja", style = AppText.labelSm, color = c.onSurfaceMuted)
                                    }
                                }
                                state.testError?.let { error ->
                                    FormError(error)
                                }
                            }
                        }

                        if (state.saveError != null) {
                            FormError(state.saveError)
                        }
                    }

                    // Footer sticky: Simpan.
                    Column(
                        modifier = Modifier.fillMaxWidth().background(c.surface).navigationBarsPadding(),
                    ) {
                        V2Divider()
                        Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            PrimaryButton(
                                text = when {
                                    state.isSaving -> "Menyimpan..."
                                    state.isEditing -> "Simpan Perubahan"
                                    else -> "Simpan Monitor"
                                },
                                onClick = {
                                    attempted = true
                                    viewModel.save()
                                },
                                enabled = !state.isSaving,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
        if (showCustomInterval) {
            IntervalCustomModal(
                initialSeconds = state.intervalSeconds,
                onDismiss = { showCustomInterval = false },
                onSave = { seconds ->
                    viewModel.onIntervalChangeSeconds(seconds)
                    showCustomInterval = false
                },
            )
        }
    }
}

@Composable
private fun AdvancedSettings(
    state: com.upwatch.app.ui.v2.V2AddEditMonitorUiState,
    validation: com.upwatch.app.domain.logic.MonitorFormValidation,
    viewModel: V2AddEditMonitorViewModel,
) {
    val c = MaterialTheme.upWatchColors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Jenis perangkat memengaruhi template detail monitor; dipindah ke lanjutan agar form utama ringkas.
        FormLabel("Jenis perangkat")
        DeviceKindGrid(
            selected = state.deviceKind,
            onSelect = viewModel::onDeviceKindChange,
        )

        if (state.type == MonitorType.HTTP) {
            FormLabel("Method")
            AccentSegmented(
                options = listOf("GET", "HEAD"),
                selectedIndex = if (state.httpMethod == HttpMethod.GET) 0 else 1,
                onSelect = { index ->
                    viewModel.onMethodChange(if (index == 0) HttpMethod.GET else HttpMethod.HEAD)
                },
                accentFill = false,
            )
        }

        FormLabel("Timeout (dtk)")
        V2TextField(
            value = state.timeoutSecondsText,
            onValueChange = viewModel::onTimeoutChange,
            placeholder = "10",
            mono = true,
            isError = validation.timeoutError != null,
            keyboardType = KeyboardType.Number,
        )
        FormError(formErrorText(validation.timeoutError))

        if (state.type == MonitorType.HTTP) {
            FormLabel("Rentang status OK")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Minimal", style = AppText.labelSm, color = c.onSurfaceMuted)
                    Spacer(Modifier.height(4.dp))
                    V2TextField(
                        value = state.expectedStatusMinText,
                        onValueChange = viewModel::onStatusMinChange,
                        placeholder = "200",
                        mono = true,
                        isError = validation.statusError != null,
                        keyboardType = KeyboardType.Number,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text("Maksimal", style = AppText.labelSm, color = c.onSurfaceMuted)
                    Spacer(Modifier.height(4.dp))
                    V2TextField(
                        value = state.expectedStatusMaxText,
                        onValueChange = viewModel::onStatusMaxChange,
                        placeholder = "399",
                        mono = true,
                        isError = validation.statusError != null,
                        keyboardType = KeyboardType.Number,
                    )
                }
            }
            FormError(formErrorText(validation.statusError))

            FormLabel("Keyword di respons (opsional)")
            V2TextField(
                value = state.keyword,
                onValueChange = viewModel::onKeywordChange,
                placeholder = "mis. Selamat datang",
                mono = true,
            )
        }

        FormLabel("Batas lambat (ms)")
        V2TextField(
            value = state.slowThresholdText,
            onValueChange = viewModel::onSlowThresholdChange,
            placeholder = "2000",
            mono = true,
            isError = validation.slowThresholdError != null,
            keyboardType = KeyboardType.Number,
        )
        FormError(formErrorText(validation.slowThresholdError))

        FormLabel("Ambang gagal (kali)")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..3).forEach { count ->
                ChoicePill(
                    text = "$count kali",
                    selected = state.failureThreshold == count,
                    onClick = { viewModel.onFailureThresholdChange(count) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (state.type == MonitorType.HTTP) {
            val warnDaysOn = (state.sslWarnDaysText.trim().toIntOrNull() ?: 0) > 0
            V2Card(padding = PaddingValues(vertical = 4.dp)) {
                ToggleRow(
                    title = "Cek sertifikat SSL",
                    checked = state.checkSsl,
                    onCheckedChange = viewModel::onCheckSslChange,
                )
                if (state.checkSsl) {
                    V2Divider()
                    ToggleRow(
                        title = "Peringatkan sebelum kedaluwarsa",
                        checked = warnDaysOn,
                        onCheckedChange = { on ->
                            viewModel.onSslWarnDaysChange(if (on) "14" else "0")
                        },
                    )
                    if (warnDaysOn) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                            Text(
                                "Peringatan SSL (hari sebelum kedaluwarsa)",
                                style = AppText.labelMd,
                                color = c.onSurface,
                            )
                            Spacer(Modifier.height(6.dp))
                            V2TextField(
                                value = state.sslWarnDaysText,
                                onValueChange = viewModel::onSslWarnDaysChange,
                                placeholder = "14",
                                mono = true,
                                keyboardType = KeyboardType.Number,
                            )
                        }
                    }
                }
                V2Divider()
                ToggleRow(
                    title = "Abaikan error SSL",
                    checked = state.ignoreSslErrors,
                    onCheckedChange = viewModel::onIgnoreSslChange,
                )
            }
            if (state.ignoreSslErrors) {
                InfoNote(
                    "Peringatan: situs dengan sertifikat tidak valid tetap dianggap Normal. Hanya untuk jaringan lokal tepercaya.",
                    icon = Ic.Warning,
                    iconTint = c.statusSlow,
                )
            }
        }
    }
}

@Composable
private fun GroupDropdownField(
    selectedName: String?,
    groups: List<Pair<Long, String>>,
    onSelect: (Long) -> Unit,
    onNewGroup: () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FormLabel("Grup")
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.background)
                    .border(1.dp, c.outline, RoundedCornerShape(16.dp))
                    .clickable { expanded = true }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selectedName ?: "Pilih grup",
                    style = AppText.bodyMd,
                    color = if (selectedName != null) c.onSurface else c.onSurfaceMuted,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(Ic.ExpandMore, contentDescription = null, tint = c.onSurfaceMuted, modifier = Modifier.size(20.dp))
            }
            V2DropdownMenu(expanded = expanded, onDismiss = { expanded = false }) {
                groups.forEach { (id, name) ->
                    V2MenuItem(text = name, onClick = {
                        expanded = false
                        onSelect(id)
                    })
                }
                V2MenuItem(text = "+ Grup baru\u2026", onClick = {
                    expanded = false
                    onNewGroup()
                })
            }
        }
    }
}

@Composable
private fun FormLabel(text: String) {
    val c = MaterialTheme.upWatchColors
    Text(text, style = AppText.labelMd, color = c.onSurfaceMuted)
}

@Composable
private fun FormError(text: String?) {
    if (text == null) return
    val c = MaterialTheme.upWatchColors
    Row(verticalAlignment = Alignment.Top) {
        Icon(Ic.Warning, contentDescription = null, tint = c.statusDown, modifier = Modifier.size(14.dp).padding(top = 1.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = AppText.labelSm, color = c.statusDown)
    }
}

@Composable
private fun DeviceKindGrid(
    selected: DeviceKind,
    onSelect: (DeviceKind) -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    val options: List<Pair<DeviceKind, ImageVector>> = listOf(
        DeviceKind.WEBSITE_API to Ic.Public,
        DeviceKind.ROUTER_NETWORK to Ic.Router,
        DeviceKind.HOME_DEVICE to Ic.Computer,
        DeviceKind.OTHER to Ic.MoreHoriz,
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(2).forEach { rowOptions ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                rowOptions.forEach { (kind, icon) ->
                    val isSelected = kind == selected
                    val shape = RoundedCornerShape(12.dp)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(shape)
                            .background(if (isSelected) c.surfaceContainerHigh else c.surface)
                            .border(1.dp, if (isSelected) c.onSurface else c.outline, shape)
                            .clickable { onSelect(kind) }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isSelected) c.onSurface else c.onSurfaceMuted,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = kind.label,
                            style = AppText.labelMd,
                            color = if (isSelected) c.onSurface else c.onSurfaceMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
