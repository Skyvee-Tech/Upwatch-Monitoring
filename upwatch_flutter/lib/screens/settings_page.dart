import 'package:material_ui/material_ui.dart';

import '../theme/upwatch_theme.dart';
import '../widgets/upwatch_ui.dart';

/// Versi slice Flutter; samakan dengan `version` di pubspec.yaml.
const String _appVersion = '2.0.0-flutter.2';

const List<int> _retentionOptions = [7, 14, 30, 90];

/// Halaman Pengaturan mengikuti layar Stitch "Pengaturan": seksi Tampilan,
/// Notifikasi & Pengecekan, Data & Aplikasi, Debug, dan footer.
class SettingsPage extends StatefulWidget {
  const SettingsPage({super.key, required this.onOpenThemeLab});

  final VoidCallback onOpenThemeLab;

  @override
  State<SettingsPage> createState() => _SettingsPageState();
}

class _SettingsPageState extends State<SettingsPage> {
  bool _notifyDown = true;
  bool _notifyRecovery = true;
  bool _notifySlow = true;
  bool _notifySsl = true;
  bool _liveMode = true;
  int _retentionDays = 30;

  void _notYet() {
    ScaffoldMessenger.of(context)
      ..hideCurrentSnackBar()
      ..showSnackBar(
        const SnackBar(
          content: Text('Belum tersedia di slice Flutter ini'),
          duration: Duration(milliseconds: 1400),
        ),
      );
  }

  Future<void> _confirmClearHistory() async {
    final confirmed = await showDialog<bool>(
      context: context,
      barrierColor: const Color(0xBF000000),
      builder: (context) => const _ClearHistoryDialog(),
    );
    if (confirmed == true && mounted) {
      ScaffoldMessenger.of(context)
        ..hideCurrentSnackBar()
        ..showSnackBar(
          const SnackBar(
            content: Text('Semua riwayat dihapus'),
            duration: Duration(milliseconds: 1400),
          ),
        );
    }
  }

  @override
  Widget build(BuildContext context) {
    final bottomInset = MediaQuery.paddingOf(context).bottom;
    return SafeArea(
      bottom: false,
      child: Column(
        children: [
          const UpWatchTopBar(),
          Expanded(
            child: SingleChildScrollView(
              padding: EdgeInsets.fromLTRB(16, 4, 16, 92 + bottomInset),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    'Pengaturan',
                    style: uiText(
                      30,
                      weight: FontWeight.w700,
                      letterSpacing: -0.5,
                      lineHeightPx: 36,
                    ),
                  ),
                  const SizedBox(height: 20),
                  _SettingsGroup(
                    label: 'Tampilan',
                    children: [
                      _SettingsRow(
                        icon: Icons.palette_outlined,
                        title: 'Tema & Warna',
                        subtitle: 'Gelap · Aksen Merah',
                        onTap: widget.onOpenThemeLab,
                        trailing: Row(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            Container(
                              width: 20,
                              height: 20,
                              decoration: BoxDecoration(
                                color: AppColors.primary,
                                borderRadius: BorderRadius.circular(8),
                                border: Border.all(color: AppColors.outline),
                              ),
                            ),
                            const SizedBox(width: 8),
                            const Icon(
                              Icons.chevron_right_outlined,
                              size: 18,
                              color: AppColors.muted,
                            ),
                          ],
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 20),
                  _SettingsGroup(
                    label: 'Notifikasi & Pengecekan',
                    children: [
                      _SettingsRow(
                        icon: Icons.send_outlined,
                        title: 'Saluran Peringatan',
                        subtitle: 'Push, Telegram & Webhook',
                        onTap: _notYet,
                      ),
                      _SettingsRow(
                        icon: Icons.schedule_outlined,
                        title: 'Interval Default',
                        subtitle: '15 menit · minimum 15 menit',
                        onTap: _notYet,
                      ),
                      _toggleGroupCell(),
                      Padding(
                        padding: const EdgeInsets.all(16),
                        child: _ToggleRow(
                          title: 'Live mode',
                          subtitle: 'Cek tiap 15 detik selama aplikasi terbuka',
                          value: _liveMode,
                          onChanged: (v) => setState(() => _liveMode = v),
                        ),
                      ),
                      _batteryCell(),
                    ],
                  ),
                  const SizedBox(height: 20),
                  _SettingsGroup(
                    label: 'Data & Aplikasi',
                    children: [
                      _SettingsRow(
                        icon: Icons.download_outlined,
                        title: 'Ekspor Data',
                        subtitle: 'CSV atau JSON · pilih isi & rentang',
                        onTap: _notYet,
                      ),
                      _retentionCell(),
                      _SettingsRow(
                        icon: Icons.delete_outlined,
                        iconColor: AppColors.statusDown,
                        titleColor: AppColors.statusDown,
                        title: 'Hapus semua riwayat',
                        subtitle: 'Monitor & grup tidak ikut terhapus',
                        onTap: _confirmClearHistory,
                      ),
                      _SettingsRow(
                        icon: Icons.system_update_alt_outlined,
                        title: 'Pembaruan Aplikasi',
                        subtitle: 'Versi $_appVersion · terbaru',
                        onTap: _notYet,
                      ),
                      _SettingsRow(
                        icon: Icons.info_outlined,
                        title: 'Tentang UpWatch',
                        subtitle: 'Versi $_appVersion',
                        onTap: _notYet,
                      ),
                    ],
                  ),
                  const SizedBox(height: 20),
                  _SettingsGroup(
                    label: 'Debug',
                    children: [
                      _SettingsRow(
                        icon: Icons.auto_fix_high_outlined,
                        title: 'Isi data demo',
                        subtitle: '6 monitor contoh, 3 grup, riwayat 7 hari',
                        onTap: _notYet,
                      ),
                      _SettingsRow(
                        icon: Icons.delete_sweep_outlined,
                        title: 'Hapus data demo',
                        subtitle: 'Bersihkan data contoh tanpa menyentuh data asli',
                        onTap: _notYet,
                      ),
                    ],
                  ),
                  const SizedBox(height: 16),
                  Center(
                    child: Text(
                      'Dibuat oleh Skyvee Tech',
                      style: uiText(
                        12,
                        color: AppColors.muted,
                        weight: FontWeight.w500,
                        lineHeightPx: 16,
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _toggleGroupCell() {
    return Padding(
      padding: const EdgeInsets.all(16),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            'Kirim notifikasi push untuk',
            style: uiText(
              12,
              color: AppColors.muted,
              weight: FontWeight.w500,
              lineHeightPx: 16,
            ),
          ),
          const SizedBox(height: 12),
          _ToggleRow(
            title: 'Down',
            subtitle: 'Monitor gagal total',
            value: _notifyDown,
            onChanged: (v) => setState(() => _notifyDown = v),
          ),
          const SizedBox(height: 12),
          _ToggleRow(
            title: 'Pulih',
            subtitle: 'Monitor kembali normal',
            value: _notifyRecovery,
            onChanged: (v) => setState(() => _notifyRecovery = v),
          ),
          const SizedBox(height: 12),
          _ToggleRow(
            title: 'Lambat',
            subtitle: 'Respons melewati batas lambat',
            value: _notifySlow,
            onChanged: (v) => setState(() => _notifySlow = v),
          ),
          const SizedBox(height: 12),
          _ToggleRow(
            title: 'SSL',
            subtitle: 'Sertifikat hampir kedaluwarsa',
            value: _notifySsl,
            onChanged: (v) => setState(() => _notifySsl = v),
          ),
        ],
      ),
    );
  }

  Widget _batteryCell() {
    return Container(
      color: AppColors.surfaceHigh,
      padding: const EdgeInsets.all(16),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const StitchIconTile(
                icon: Icons.battery_alert_outlined,
                background: AppColors.surface,
                iconColor: AppColors.statusSlow,
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'Biar cek tetap jalan',
                      style: uiText(
                        15,
                        weight: FontWeight.w600,
                        letterSpacing: -0.1,
                        lineHeightPx: 20,
                      ),
                    ),
                    const SizedBox(height: 4),
                    Text(
                      'Android membatasi pengecekan di latar belakang: interval minimum 15 menit dan bisa meleset saat Doze. Beberapa merek HP (Xiaomi, Oppo, Vivo, Samsung) bisa menghentikan worker. Izinkan UpWatch berjalan di latar belakang agar notifikasi tidak terlewat.',
                      style: uiText(13, color: AppColors.muted, lineHeightPx: 18),
                    ),
                  ],
                ),
              ),
            ],
          ),
          const SizedBox(height: 12),
          Material(
            color: AppColors.surface,
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(12),
              side: const BorderSide(color: AppColors.outline),
            ),
            clipBehavior: Clip.antiAlias,
            child: InkWell(
              onTap: _notYet,
              child: ConstrainedBox(
                constraints: const BoxConstraints(minHeight: 48),
                child: Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
                  child: Row(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      const Icon(
                        Icons.settings_outlined,
                        size: 18,
                        color: AppColors.onSurface,
                      ),
                      const SizedBox(width: 4),
                      Flexible(
                        child: Text(
                          'Buka pengaturan baterai',
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                          style: uiText(
                            12,
                            weight: FontWeight.w500,
                            lineHeightPx: 16,
                          ),
                        ),
                      ),
                    ],
                  ),
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _retentionCell() {
    return Padding(
      padding: const EdgeInsets.all(16),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Row(
            children: [
              const StitchIconTile(icon: Icons.history_outlined),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'Retensi riwayat',
                      style: uiText(
                        15,
                        weight: FontWeight.w600,
                        letterSpacing: -0.1,
                        lineHeightPx: 20,
                      ),
                    ),
                    const SizedBox(height: 4),
                    Text(
                      'Riwayat lebih lama dihapus otomatis',
                      style: uiText(13, color: AppColors.muted, lineHeightPx: 18),
                    ),
                  ],
                ),
              ),
              const SizedBox(width: 12),
              Text(
                '$_retentionDays hari',
                style: monoStyle(13, color: AppColors.onSurface, weight: FontWeight.w500),
              ),
            ],
          ),
          const SizedBox(height: 12),
          Row(
            children: [
              for (var i = 0; i < _retentionOptions.length; i++) ...[
                if (i > 0) const SizedBox(width: 8),
                Expanded(
                  child: _RetentionChip(
                    days: _retentionOptions[i],
                    selected: _retentionDays == _retentionOptions[i],
                    onTap: () => setState(() => _retentionDays = _retentionOptions[i]),
                  ),
                ),
              ],
            ],
          ),
        ],
      ),
    );
  }
}

class _SettingsGroup extends StatelessWidget {
  const _SettingsGroup({required this.label, required this.children});

  final String label;
  final List<Widget> children;

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(4, 0, 4, 8),
          child: Text(
            label,
            style: uiText(
              12,
              color: AppColors.muted,
              weight: FontWeight.w500,
              lineHeightPx: 16,
            ),
          ),
        ),
        Material(
          color: AppColors.surface,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(18),
            side: const BorderSide(color: AppColors.outline),
          ),
          clipBehavior: Clip.antiAlias,
          child: Column(
            children: [
              for (var i = 0; i < children.length; i++) ...[
                if (i > 0)
                  const Divider(height: 1, thickness: 1, color: AppColors.outline),
                children[i],
              ],
            ],
          ),
        ),
      ],
    );
  }
}

class _SettingsRow extends StatelessWidget {
  const _SettingsRow({
    required this.icon,
    required this.title,
    required this.subtitle,
    required this.onTap,
    this.iconColor = AppColors.muted,
    this.titleColor = AppColors.onSurface,
    this.trailing,
  });

  final IconData icon;
  final String title;
  final String subtitle;
  final VoidCallback onTap;
  final Color iconColor;
  final Color titleColor;
  final Widget? trailing;

  @override
  Widget build(BuildContext context) {
    return InkWell(
      onTap: onTap,
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Row(
          children: [
            StitchIconTile(icon: icon, iconColor: iconColor),
            const SizedBox(width: 12),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    title,
                    style: uiText(
                      15,
                      color: titleColor,
                      weight: FontWeight.w600,
                      letterSpacing: -0.1,
                      lineHeightPx: 20,
                    ),
                  ),
                  const SizedBox(height: 4),
                  Text(
                    subtitle,
                    style: uiText(13, color: AppColors.muted, lineHeightPx: 18),
                  ),
                ],
              ),
            ),
            const SizedBox(width: 12),
            trailing ??
                const Icon(
                  Icons.chevron_right_outlined,
                  size: 18,
                  color: AppColors.muted,
                ),
          ],
        ),
      ),
    );
  }
}

class _ToggleRow extends StatelessWidget {
  const _ToggleRow({
    required this.title,
    required this.subtitle,
    required this.value,
    required this.onChanged,
  });

  final String title;
  final String subtitle;
  final bool value;
  final ValueChanged<bool> onChanged;

  @override
  Widget build(BuildContext context) {
    return ConstrainedBox(
      constraints: const BoxConstraints(minHeight: 48),
      child: Row(
        children: [
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              mainAxisSize: MainAxisSize.min,
              children: [
                Text(
                  title,
                  style: uiText(
                    15,
                    weight: FontWeight.w600,
                    letterSpacing: -0.1,
                    lineHeightPx: 20,
                  ),
                ),
                const SizedBox(height: 2),
                Text(
                  subtitle,
                  style: uiText(
                    12,
                    color: AppColors.muted,
                    weight: FontWeight.w600,
                    letterSpacing: 0.2,
                    lineHeightPx: 14,
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(width: 12),
          StitchSwitch(
            key: ValueKey('settings-switch-$title'),
            value: value,
            onChanged: onChanged,
            label: title,
          ),
        ],
      ),
    );
  }
}

class _RetentionChip extends StatelessWidget {
  const _RetentionChip({
    required this.days,
    required this.selected,
    required this.onTap,
  });

  final int days;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Semantics(
      selected: selected,
      inMutuallyExclusiveGroup: true,
      child: Material(
        color: selected ? AppColors.onSurface : AppColors.surfaceHigh,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(12),
          side: BorderSide(color: selected ? AppColors.onSurface : AppColors.outline),
        ),
        clipBehavior: Clip.antiAlias,
        child: InkWell(
          onTap: onTap,
          child: ConstrainedBox(
            constraints: const BoxConstraints(minHeight: 48),
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 8),
              child: Center(
                child: Text(
                  '$days hari',
                  maxLines: 1,
                  style: uiText(
                    12,
                    color: selected ? AppColors.bg : AppColors.muted,
                    weight: FontWeight.w500,
                    lineHeightPx: 16,
                  ),
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _ClearHistoryDialog extends StatelessWidget {
  const _ClearHistoryDialog();

  @override
  Widget build(BuildContext context) {
    return Dialog(
      backgroundColor: Colors.transparent,
      insetPadding: const EdgeInsets.all(16),
      child: ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: 384),
        child: Container(
          padding: const EdgeInsets.all(16),
          decoration: BoxDecoration(
            color: AppColors.surface,
            borderRadius: BorderRadius.circular(18),
            border: Border.all(color: AppColors.outline),
          ),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const StitchIconTile(
                    icon: Icons.warning_outlined,
                    background: AppColors.errorContainer,
                    borderColor: AppColors.errorBorder,
                    iconColor: AppColors.statusDown,
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          'Hapus semua riwayat?',
                          style: uiText(
                            20,
                            weight: FontWeight.w700,
                            letterSpacing: -0.3,
                            lineHeightPx: 26,
                          ),
                        ),
                        const SizedBox(height: 4),
                        Text(
                          'Semua riwayat pengecekan, insiden, dan statistik akan dihapus permanen. Konfigurasi monitor dan grup tidak ikut terhapus.',
                          style: uiText(13, color: AppColors.muted, lineHeightPx: 18),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 12),
              Padding(
                padding: const EdgeInsets.only(top: 4),
                child: Row(
                  children: [
                    Expanded(
                      child: _DialogButton(
                        label: 'Batal',
                        primary: false,
                        onTap: () => Navigator.of(context).pop(false),
                      ),
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: _DialogButton(
                        label: 'Ya, hapus',
                        primary: true,
                        onTap: () => Navigator.of(context).pop(true),
                      ),
                    ),
                  ],
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _DialogButton extends StatelessWidget {
  const _DialogButton({
    required this.label,
    required this.primary,
    required this.onTap,
  });

  final String label;
  final bool primary;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Material(
      color: primary ? AppColors.statusDown : AppColors.surfaceHigh,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(12),
        side: BorderSide(color: primary ? AppColors.statusDown : AppColors.outline),
      ),
      clipBehavior: Clip.antiAlias,
      child: InkWell(
        onTap: onTap,
        child: ConstrainedBox(
          constraints: const BoxConstraints(minHeight: 48),
          child: Padding(
            padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
            child: Center(
              child: Text(
                label,
                style: uiText(
                  12,
                  color: primary ? AppColors.onPrimary : AppColors.onSurface,
                  weight: FontWeight.w500,
                  lineHeightPx: 16,
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}
