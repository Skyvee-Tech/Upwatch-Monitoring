import 'package:material_ui/material_ui.dart';

import '../glass/glass_config.dart';
import '../theme/upwatch_theme.dart';
import '../widgets/glass_shape.dart';
import '../widgets/upwatch_ui.dart';

// ─────────────────────────────────────────────────────────────────────────────
// Data contoh (sama dengan layar Stitch UpWatch)
// ─────────────────────────────────────────────────────────────────────────────

enum _MonitorStatus { normal, slow, down, paused }

class _MonitorDemo {
  const _MonitorDemo({
    required this.icon,
    required this.name,
    required this.status,
    required this.statusLabel,
    required this.detail,
    required this.uptime,
    required this.bars,
    this.monoDetail = false,
  });

  final IconData icon;
  final String name;
  final _MonitorStatus status;
  final String statusLabel;
  final String detail;
  final String uptime;
  final List<Color> bars;
  final bool monoDetail;
}

const List<Color> _g = [AppColors.statusNormal];
const List<Color> _barBlog = [
  AppColors.statusNormal,
  AppColors.statusNormal,
  AppColors.statusNormal,
  AppColors.statusNormal,
  AppColors.statusSlow,
  AppColors.primary,
  AppColors.primary,
];
const List<Color> _barShop = [
  AppColors.statusNormal,
  AppColors.statusNormal,
  AppColors.statusNormal,
  AppColors.statusSlow,
  AppColors.statusNormal,
  AppColors.statusSlow,
  AppColors.statusSlow,
];
const List<Color> _barPaused = [
  AppColors.outline,
  AppColors.outline,
  AppColors.outline,
  AppColors.outline,
  AppColors.outline,
  AppColors.outline,
  AppColors.outline,
];

final List<_MonitorDemo> _monitors = [
  const _MonitorDemo(
    icon: Icons.dns_rounded,
    name: 'blog.example.org',
    status: _MonitorStatus.down,
    statusLabel: 'Down',
    detail: 'Timeout · sejak 14.32',
    uptime: '94,6%',
    bars: _barBlog,
  ),
  const _MonitorDemo(
    icon: Icons.language_rounded,
    name: 'shop.example.com',
    status: _MonitorStatus.slow,
    statusLabel: 'Lambat',
    detail: '2,4 s',
    uptime: '98,2%',
    bars: _barShop,
    monoDetail: true,
  ),
  const _MonitorDemo(
    icon: Icons.language_rounded,
    name: 'api.example.com',
    status: _MonitorStatus.normal,
    statusLabel: 'Normal',
    detail: '142 ms',
    uptime: '99,9%',
    bars: [..._g, ..._g, ..._g, ..._g, ..._g, ..._g, ..._g],
    monoDetail: true,
  ),
  const _MonitorDemo(
    icon: Icons.storage_rounded,
    name: 'db-server:5432',
    status: _MonitorStatus.normal,
    statusLabel: 'Normal',
    detail: '34 ms',
    uptime: '100%',
    bars: [..._g, ..._g, ..._g, ..._g, ..._g, ..._g, ..._g],
    monoDetail: true,
  ),
  const _MonitorDemo(
    icon: Icons.desktop_windows_rounded,
    name: 'PC Kerja — Rumah',
    status: _MonitorStatus.normal,
    statusLabel: 'Normal',
    detail: '4 ms LAN',
    uptime: '99,8%',
    bars: [..._g, ..._g, ..._g, ..._g, ..._g, ..._g, ..._g],
    monoDetail: true,
  ),
  const _MonitorDemo(
    icon: Icons.storage_rounded,
    name: 'backup.example.com',
    status: _MonitorStatus.paused,
    statusLabel: 'Dijeda',
    detail: 'Tidak dicek',
    uptime: '99,2%',
    bars: _barPaused,
  ),
];

const List<({String label, _MonitorStatus? status})> _filters = [
  (label: 'Semua', status: null),
  (label: 'Down', status: _MonitorStatus.down),
  (label: 'Lambat', status: _MonitorStatus.slow),
  (label: 'Normal', status: _MonitorStatus.normal),
  (label: 'Dijeda', status: _MonitorStatus.paused),
];

// ─────────────────────────────────────────────────────────────────────────────
// Home — Semua Monitor
// ─────────────────────────────────────────────────────────────────────────────

/// Halaman Home mengikuti layar Stitch "Semua Monitor".
class HomePage extends StatefulWidget {
  const HomePage({super.key, required this.config, required this.shaderSupported});

  final GlassConfig config;
  final bool shaderSupported;

  @override
  State<HomePage> createState() => _HomePageState();
}

class _HomePageState extends State<HomePage> {
  int _filterIndex = 0;

  @override
  Widget build(BuildContext context) {
    final config = widget.config;
    final shaderSupported = widget.shaderSupported;
    final filter = _filters[_filterIndex];
    final visible = filter.status == null
        ? _monitors
        : _monitors.where((m) => m.status == filter.status).toList();
    final bottomInset = MediaQuery.paddingOf(context).bottom;

    return GlassLayer(
      config: config,
      shaderSupported: shaderSupported,
      child: SafeArea(
        bottom: false,
        child: Column(
          children: [
            const UpWatchTopBar(notificationBadge: '3'),
            Expanded(
              child: SingleChildScrollView(
                padding: EdgeInsets.fromLTRB(16, 4, 16, 88 + bottomInset),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      crossAxisAlignment: CrossAxisAlignment.end,
                      children: [
                        Expanded(
                          child: Text(
                            'Semua Monitor',
                            style: uiText(
                              30,
                              weight: FontWeight.w700,
                              letterSpacing: -0.5,
                              lineHeightPx: 36,
                            ),
                          ),
                        ),
                        Padding(
                          padding: const EdgeInsets.only(bottom: 4),
                          child: Text(
                            'Diperbarui 09.41',
                            style: uiText(
                              12,
                              color: AppColors.muted,
                              weight: FontWeight.w600,
                              lineHeightPx: 14,
                            ),
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 20),
                    // Banner status global (nuansa merah karena ada layanan Down).
                    Container(
                      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
                      decoration: BoxDecoration(
                        color: AppColors.errorContainer,
                        borderRadius: BorderRadius.circular(16),
                        border: Border.all(color: AppColors.errorBorder),
                      ),
                      child: Row(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          const Icon(Icons.warning_amber_rounded, size: 20, color: AppColors.statusDown),
                          const SizedBox(width: 12),
                          Expanded(
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text(
                                  '1 layanan bermasalah',
                                  style: uiText(15, weight: FontWeight.w600, lineHeightPx: 20),
                                ),
                                const SizedBox(height: 4),
                                Text(
                                  'blog.example.org timeout · Terakhir dicek 2 menit lalu',
                                  style: uiText(13, color: AppColors.muted, lineHeightPx: 18),
                                ),
                              ],
                            ),
                          ),
                        ],
                      ),
                    ),
                    const SizedBox(height: 20),
                    // Grid 2x2 StatCard — empat permukaan kaca utama halaman Home.
                    Row(
                      children: [
                        Expanded(
                          child: _GlassStatCard(
                            config: config,
                            shaderSupported: shaderSupported,
                            label: 'Total',
                            value: '6',
                          ),
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: _GlassStatCard(
                            config: config,
                            shaderSupported: shaderSupported,
                            label: 'Normal',
                            value: '3',
                            valueColor: AppColors.statusNormal,
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 12),
                    Row(
                      children: [
                        Expanded(
                          child: _GlassStatCard(
                            config: config,
                            shaderSupported: shaderSupported,
                            label: 'Bermasalah',
                            value: '2',
                            valueColor: AppColors.statusDown,
                          ),
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: _GlassStatCard(
                            config: config,
                            shaderSupported: shaderSupported,
                            label: 'Rata-rata',
                            value: '121 ms',
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 20),
                    // Filter chip + daftar monitor.
                    SingleChildScrollView(
                      scrollDirection: Axis.horizontal,
                      clipBehavior: Clip.none,
                      child: Row(
                        children: [
                          for (var i = 0; i < _filters.length; i++) ...[
                            if (i > 0) const SizedBox(width: 8),
                            _FilterChip(
                              label: _filters[i].label,
                              count: _filters[i].status == null
                                  ? _monitors.length
                                  : _monitors.where((m) => m.status == _filters[i].status).length,
                              selected: i == _filterIndex,
                              onTap: () => setState(() => _filterIndex = i),
                            ),
                          ],
                        ],
                      ),
                    ),
                    const SizedBox(height: 12),
                    for (var i = 0; i < visible.length; i++) ...[
                      if (i > 0) const SizedBox(height: 12),
                      _MonitorRowCard(monitor: visible[i]),
                    ],
                    const SizedBox(height: 20),
                    _HomeActionBanner(
                      onCheck: () {
                        ScaffoldMessenger.of(context)
                          ..hideCurrentSnackBar()
                          ..showSnackBar(
                            const SnackBar(
                              content: Text('Pengecekan semua monitor selesai'),
                              duration: Duration(milliseconds: 1600),
                            ),
                          );
                      },
                    ),
                  ],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _GlassStatCard extends StatelessWidget {
  const _GlassStatCard({
    required this.config,
    required this.shaderSupported,
    required this.label,
    required this.value,
    this.valueColor = AppColors.onSurface,
    this.fontSize = 26,
  });

  final GlassConfig config;
  final bool shaderSupported;
  final String label;
  final String value;
  final Color valueColor;
  final double fontSize;

  @override
  Widget build(BuildContext context) {
    return GlassCard(
      config: config,
      shaderSupported: shaderSupported,
      radius: 18,
      padding: const EdgeInsets.all(16),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(label, style: uiText(12, color: AppColors.muted, weight: FontWeight.w500, lineHeightPx: 16)),
          const SizedBox(height: 4),
          Text(
            value,
            style: monoStyle(
              fontSize,
              color: valueColor,
              weight: fontSize >= 24 ? FontWeight.w700 : FontWeight.w500,
            ),
          ),
        ],
      ),
    );
  }
}

class _FilterChip extends StatelessWidget {
  const _FilterChip({
    required this.label,
    required this.count,
    required this.selected,
    required this.onTap,
  });

  final String label;
  final int count;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final card = Material(
      color: selected ? AppColors.onSurface : AppColors.surface,
      shape: StadiumBorder(
        side: BorderSide(color: selected ? AppColors.onSurface : AppColors.outline),
      ),
      clipBehavior: Clip.antiAlias,
      child: InkWell(
        onTap: onTap,
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 7),
          child: Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(
                label,
                style: uiText(
                  12,
                  color: selected ? AppColors.bg : AppColors.muted,
                  weight: FontWeight.w500,
                  lineHeightPx: 16,
                ),
              ),
              const SizedBox(width: 4),
              Text(
                '$count',
                style: monoStyle(13, color: selected ? AppColors.bg : AppColors.muted, weight: FontWeight.w500),
              ),
            ],
          ),
        ),
      ),
    );
    return Semantics(button: true, selected: selected, child: card);
  }
}

class _MonitorRowCard extends StatelessWidget {
  const _MonitorRowCard({required this.monitor});

  final _MonitorDemo monitor;

  @override
  Widget build(BuildContext context) {
    final down = monitor.status == _MonitorStatus.down;
    final paused = monitor.status == _MonitorStatus.paused;
    final statusColor = switch (monitor.status) {
      _MonitorStatus.normal => AppColors.statusNormal,
      _MonitorStatus.slow => AppColors.statusSlow,
      _MonitorStatus.down => AppColors.statusDown,
      _MonitorStatus.paused => AppColors.statusPaused,
    };
    final statusIcon = switch (monitor.status) {
      _MonitorStatus.normal => Icons.check_circle_rounded,
      _MonitorStatus.slow => Icons.schedule_rounded,
      _MonitorStatus.down => Icons.warning_amber_rounded,
      _MonitorStatus.paused => Icons.pause_circle_rounded,
    };
    final detailColor = down ? AppColors.muted : statusColor;
    final detailStyle = uiText(13, weight: FontWeight.w400, lineHeightPx: 18);
    final statusText = TextSpan(
      style: uiText(13, color: statusColor, weight: FontWeight.w500, lineHeightPx: 18),
      children: [
        TextSpan(text: '${monitor.statusLabel} · '),
        TextSpan(
          text: monitor.detail,
          style: detailStyle.copyWith(
            color: detailColor,
            fontFamily: monitor.monoDetail ? 'JetBrainsMono' : null,
          ),
        ),
      ],
    );

    final statusLine = Text.rich(statusText, maxLines: 1, overflow: TextOverflow.ellipsis);

    return StitchCard(
      borderColor: down ? AppColors.errorBorder : AppColors.outline,
      padding: const EdgeInsets.all(16),
      child: Row(
        children: [
          Expanded(
            child: Row(
              children: [
                StitchIconTile(
                  icon: monitor.icon,
                  background: down ? AppColors.errorContainer : AppColors.surfaceHigh,
                  borderColor: down ? AppColors.errorBorder : AppColors.outline,
                  iconColor: down ? AppColors.statusDown : AppColors.muted,
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        monitor.name,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: monoStyle(
                          14,
                          color: paused ? AppColors.muted : AppColors.onSurface,
                          weight: FontWeight.w700,
                        ),
                      ),
                      const SizedBox(height: 4),
                      Row(
                        children: [
                          Icon(statusIcon, size: 14, color: statusColor),
                          const SizedBox(width: 4),
                          Flexible(
                            child: down
                                ? Row(
                                    children: [
                                      Text(
                                        monitor.statusLabel,
                                        style: uiText(
                                          13,
                                          color: statusColor,
                                          weight: FontWeight.w500,
                                          lineHeightPx: 18,
                                        ),
                                      ),
                                      const SizedBox(width: 8),
                                      Expanded(
                                        child: Text(
                                          monitor.detail,
                                          maxLines: 1,
                                          overflow: TextOverflow.ellipsis,
                                          style: detailStyle.copyWith(color: AppColors.muted),
                                        ),
                                      ),
                                    ],
                                  )
                                : statusLine,
                          ),
                        ],
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(width: 8),
          Column(
            crossAxisAlignment: CrossAxisAlignment.end,
            children: [
              Text(
                monitor.uptime,
                style: monoStyle(
                  13,
                  color: paused ? AppColors.muted : AppColors.onSurface,
                  weight: FontWeight.w500,
                ),
              ),
              const SizedBox(height: 4),
              Row(
                crossAxisAlignment: CrossAxisAlignment.end,
                children: [
                  for (var i = 0; i < monitor.bars.length; i++) ...[
                    if (i > 0) const SizedBox(width: 3),
                    Container(
                      width: 3,
                      height: 10,
                      decoration: BoxDecoration(
                        color: monitor.bars[i],
                        borderRadius: BorderRadius.circular(2),
                      ),
                    ),
                  ],
                ],
              ),
            ],
          ),
          const SizedBox(width: 4),
          const Icon(Icons.chevron_right_rounded, size: 18, color: AppColors.muted),
        ],
      ),
    );
  }
}

class _HomeActionBanner extends StatelessWidget {
  const _HomeActionBanner({required this.onCheck});

  final VoidCallback onCheck;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(12),
      decoration: BoxDecoration(
        color: AppColors.errorContainer,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: AppColors.errorBorder),
      ),
      child: Row(
        children: [
          const StitchIconTile(
            icon: Icons.troubleshoot_rounded,
            background: AppColors.surface,
            borderColor: AppColors.errorBorder,
            iconColor: AppColors.primary,
            size: 40,
          ),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'Ada yang terasa bermasalah?',
                  style: uiText(15, weight: FontWeight.w600, lineHeightPx: 20),
                ),
                const SizedBox(height: 4),
                Text(
                  'Cek semua monitor sekarang',
                  style: uiText(13, color: AppColors.muted, lineHeightPx: 18),
                ),
              ],
            ),
          ),
          const SizedBox(width: 8),
          StitchPrimaryButton(
            label: 'Cek Sekarang',
            padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
            onTap: onCheck,
          ),
        ],
      ),
    );
  }
}

// ─────────────────────────────────────────────────────────────────────────────
// Grup
// ─────────────────────────────────────────────────────────────────────────────

/// Halaman Grup mengikuti layar Stitch "Grup".
class GroupsPage extends StatelessWidget {
  const GroupsPage({super.key, required this.config, required this.shaderSupported});

  final GlassConfig config;
  final bool shaderSupported;

  @override
  Widget build(BuildContext context) {
    final bottomInset = MediaQuery.paddingOf(context).bottom;
    return GlassLayer(
      config: config,
      shaderSupported: shaderSupported,
      child: SafeArea(
        bottom: false,
        child: Column(
          children: [
            const UpWatchTopBar(showDot: true),
            Expanded(
              child: SingleChildScrollView(
                padding: EdgeInsets.fromLTRB(16, 4, 16, 88 + bottomInset),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'Grup',
                      style: uiText(30, weight: FontWeight.w700, letterSpacing: -0.5, lineHeightPx: 36),
                    ),
                    const SizedBox(height: 4),
                    Text(
                      '6 monitor dalam 3 grup',
                      style: uiText(13, color: AppColors.muted, lineHeightPx: 18),
                    ),
                    const SizedBox(height: 16),
                    IntrinsicHeight(
                      child: Row(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          Expanded(
                            child: _GroupGridCard(
                              config: config,
                              shaderSupported: shaderSupported,
                              icon: Icons.language_rounded,
                              title: 'Website',
                              monitorText: '3 Monitor',
                              statusText: '2 bermasalah',
                              statusColor: AppColors.statusDown,
                            ),
                          ),
                          const SizedBox(width: 12),
                          Expanded(
                            child: _GroupGridCard(
                              config: config,
                              shaderSupported: shaderSupported,
                              icon: Icons.lan_rounded,
                              title: 'Jaringan & Router',
                              monitorText: '2 Monitor',
                              statusText: '1 dijeda',
                              statusColor: AppColors.muted,
                            ),
                          ),
                        ],
                      ),
                    ),
                    const SizedBox(height: 16),
                    GlassCard(
                      config: config,
                      shaderSupported: shaderSupported,
                      radius: 18,
                      padding: const EdgeInsets.all(12),
                      child: Row(
                        children: [
                          const StitchIconTile(icon: Icons.computer_rounded),
                          const SizedBox(width: 12),
                          Expanded(
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text(
                                  'PC & Laptop Rumah',
                                  maxLines: 1,
                                  overflow: TextOverflow.ellipsis,
                                  style: uiText(15, weight: FontWeight.w600, lineHeightPx: 20),
                                ),
                                const SizedBox(height: 2),
                                Text(
                                  '1 Monitor',
                                  style: uiText(12, color: AppColors.muted, weight: FontWeight.w500, lineHeightPx: 16),
                                ),
                                const SizedBox(height: 2),
                                Text(
                                  'Semua normal',
                                  style: uiText(12, color: AppColors.statusNormal, weight: FontWeight.w600, lineHeightPx: 14),
                                ),
                              ],
                            ),
                          ),
                          const SizedBox(width: 8),
                          const _GroupCheckIcon(),
                          const SizedBox(width: 4),
                          const Icon(Icons.chevron_right_rounded, size: 18, color: AppColors.muted),
                        ],
                      ),
                    ),
                    const SizedBox(height: 16),
                    DashedCard(
                      radius: 18,
                      padding: const EdgeInsets.all(12),
                      onTap: () {},
                      child: Row(
                        children: [
                          const StitchIconTile(icon: Icons.create_new_folder_rounded),
                          const SizedBox(width: 12),
                          Expanded(
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text(
                                  'Tambah grup',
                                  style: uiText(15, weight: FontWeight.w600, lineHeightPx: 20),
                                ),
                                const SizedBox(height: 2),
                                Text(
                                  'Kelompokkan monitor sejenis',
                                  style: uiText(12, color: AppColors.muted, weight: FontWeight.w500, lineHeightPx: 16),
                                ),
                              ],
                            ),
                          ),
                          const SizedBox(width: 8),
                          const Icon(Icons.chevron_right_rounded, size: 18, color: AppColors.muted),
                        ],
                      ),
                    ),
                    const SizedBox(height: 16),
                    StitchCard(
                      radius: 18,
                      padding: const EdgeInsets.all(12),
                      color: AppColors.errorContainer,
                      borderColor: AppColors.errorBorder,
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Row(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              const StitchIconTile(
                                icon: Icons.troubleshoot_rounded,
                                background: AppColors.surface,
                                borderColor: AppColors.errorBorder,
                                iconColor: AppColors.statusDown,
                              ),
                              const SizedBox(width: 12),
                              Expanded(
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: [
                                    Text(
                                      'Ada yang terasa bermasalah?',
                                      style: uiText(15, weight: FontWeight.w600, lineHeightPx: 20),
                                    ),
                                    const SizedBox(height: 4),
                                    Text(
                                      '2 monitor bermasalah. Jalankan pengecekan ke semua monitor sekarang.',
                                      style: uiText(13, color: AppColors.muted, lineHeightPx: 18),
                                    ),
                                  ],
                                ),
                              ),
                            ],
                          ),
                          const SizedBox(height: 12),
                          StitchPrimaryButton(
                            label: 'Cek Sekarang',
                            icon: Icons.sync_rounded,
                            expanded: true,
                            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
                            onTap: () {},
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _GroupGridCard extends StatelessWidget {
  const _GroupGridCard({
    required this.config,
    required this.shaderSupported,
    required this.icon,
    required this.title,
    required this.monitorText,
    required this.statusText,
    required this.statusColor,
  });

  final GlassConfig config;
  final bool shaderSupported;
  final IconData icon;
  final String title;
  final String monitorText;
  final String statusText;
  final Color statusColor;

  @override
  Widget build(BuildContext context) {
    return GlassCard(
      config: config,
      shaderSupported: shaderSupported,
      radius: 18,
      padding: const EdgeInsets.all(12),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              StitchIconTile(icon: icon),
              const _GroupCheckIcon(),
            ],
          ),
          const SizedBox(height: 8),
          Text(
            title,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: uiText(15, weight: FontWeight.w600, lineHeightPx: 20),
          ),
          const SizedBox(height: 2),
          Text(
            monitorText,
            style: uiText(12, color: AppColors.muted, weight: FontWeight.w500, lineHeightPx: 16),
          ),
          const Spacer(),
          const SizedBox(height: 8),
          Row(
            children: [
              Expanded(
                child: Text(
                  statusText,
                  style: uiText(12, color: statusColor, weight: FontWeight.w600, lineHeightPx: 14),
                ),
              ),
              const Icon(Icons.chevron_right_rounded, size: 18, color: AppColors.muted),
            ],
          ),
        ],
      ),
    );
  }
}

class _GroupCheckIcon extends StatelessWidget {
  const _GroupCheckIcon();

  @override
  Widget build(BuildContext context) {
    return const SizedBox(
      width: 48,
      height: 48,
      child: Icon(Icons.refresh_rounded, size: 20, color: AppColors.muted),
    );
  }
}

// ─────────────────────────────────────────────────────────────────────────────
// Statistik
// ─────────────────────────────────────────────────────────────────────────────

/// Halaman Statistik mengikuti layar Stitch "Statistik".
class StatsPage extends StatefulWidget {
  const StatsPage({super.key, required this.config, required this.shaderSupported});

  final GlassConfig config;
  final bool shaderSupported;

  @override
  State<StatsPage> createState() => _StatsPageState();
}

class _StatsPageState extends State<StatsPage> {
  int _rangeIndex = 1; // 7H

  @override
  Widget build(BuildContext context) {
    final config = widget.config;
    final shaderSupported = widget.shaderSupported;
    final bottomInset = MediaQuery.paddingOf(context).bottom;

    return GlassLayer(
      config: config,
      shaderSupported: shaderSupported,
      child: SafeArea(
        bottom: false,
        child: Column(
          children: [
            const UpWatchTopBar(),
            Expanded(
              child: SingleChildScrollView(
                padding: EdgeInsets.fromLTRB(16, 4, 16, 88 + bottomInset),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'Statistik',
                      style: uiText(30, weight: FontWeight.w700, letterSpacing: -0.5, lineHeightPx: 36),
                    ),
                    const SizedBox(height: 20),
                    StitchSegmented(
                      labels: const ['24J', '7H', '30H'],
                      selected: _rangeIndex,
                      onSelected: (i) => setState(() => _rangeIndex = i),
                    ),
                    const SizedBox(height: 20),
                    Row(
                      children: [
                        Expanded(
                          child: _GlassStatCard(
                            config: config,
                            shaderSupported: shaderSupported,
                            label: 'Uptime keseluruhan',
                            value: '99,4%',
                            fontSize: 20,
                          ),
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: _GlassStatCard(
                            config: config,
                            shaderSupported: shaderSupported,
                            label: 'Total insiden',
                            value: '6',
                            fontSize: 20,
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 12),
                    Row(
                      children: [
                        Expanded(
                          child: _GlassStatCard(
                            config: config,
                            shaderSupported: shaderSupported,
                            label: 'Rata-rata respons',
                            value: '121 ms',
                            fontSize: 20,
                          ),
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: GlassCard(
                            config: config,
                            shaderSupported: shaderSupported,
                            radius: 18,
                            padding: const EdgeInsets.all(16),
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text(
                                  'Downtime terlama',
                                  style: uiText(12, color: AppColors.muted, weight: FontWeight.w500, lineHeightPx: 16),
                                ),
                                const SizedBox(height: 4),
                                Text(
                                  '38 menit',
                                  style: uiText(20, weight: FontWeight.w700, lineHeightPx: 26),
                                ),
                              ],
                            ),
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 20),
                    const _StatusDistributionCard(),
                    const SizedBox(height: 20),
                    const _UptimePerMonitorCard(),
                    const SizedBox(height: 20),
                    const _FailureHeatmapCard(),
                    const SizedBox(height: 20),
                    const _SlowestCard(),
                    const SizedBox(height: 20),
                    const _MostDownCard(),
                  ],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _StatusDistributionCard extends StatelessWidget {
  const _StatusDistributionCard();

  @override
  Widget build(BuildContext context) {
    const legend = [
      ('Normal', 3, AppColors.statusNormal),
      ('Lambat', 2, AppColors.statusSlow),
      ('Down', 1, AppColors.statusDown),
      ('Dijeda', 1, AppColors.statusPaused),
    ];
    return StitchCard(
      radius: 18,
      padding: const EdgeInsets.all(16),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text('Distribusi Status', style: uiText(15, weight: FontWeight.w600, lineHeightPx: 20)),
          const SizedBox(height: 16),
          Row(
            children: [
              SizedBox(
                width: 112,
                height: 112,
                child: Stack(
                  alignment: Alignment.center,
                  children: [
                    const CustomPaint(
                      size: Size(112, 112),
                      painter: _DonutPainter(
                        segments: [
                          (3, AppColors.statusNormal),
                          (2, AppColors.statusSlow),
                          (1, AppColors.statusDown),
                          (1, AppColors.statusPaused),
                        ],
                      ),
                    ),
                    Column(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Text('6', style: monoStyle(26, color: AppColors.onSurface, weight: FontWeight.w700)),
                        Text(
                          'Total',
                          style: uiText(12, color: AppColors.muted, weight: FontWeight.w600, lineHeightPx: 14),
                        ),
                      ],
                    ),
                  ],
                ),
              ),
              const SizedBox(width: 16),
              Expanded(
                child: Column(
                  children: [
                    for (var i = 0; i < legend.length; i++) ...[
                      if (i > 0) const SizedBox(height: 8),
                      Row(
                        children: [
                          Container(
                            width: 10,
                            height: 10,
                            decoration: BoxDecoration(
                              color: legend[i].$3,
                              borderRadius: BorderRadius.circular(2),
                            ),
                          ),
                          const SizedBox(width: 8),
                          Expanded(
                            child: Text(
                              legend[i].$1,
                              style: uiText(13, color: AppColors.muted, lineHeightPx: 18),
                            ),
                          ),
                          Text(
                            '${legend[i].$2}',
                            style: monoStyle(13, color: AppColors.onSurface, weight: FontWeight.w500),
                          ),
                        ],
                      ),
                    ],
                  ],
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

class _DonutPainter extends CustomPainter {
  const _DonutPainter({required this.segments});

  final List<(int, Color)> segments;

  @override
  void paint(Canvas canvas, Size size) {
    final stroke = size.width * 0.10;
    final radius = size.width * 0.40;
    final rect = Rect.fromCircle(center: size.center(Offset.zero), radius: radius);
    final total = segments.fold<int>(0, (sum, s) => sum + s.$1);
    final paint = Paint()
      ..style = PaintingStyle.stroke
      ..strokeWidth = stroke;
    var start = -1.5707963267948966;
    for (final (count, color) in segments) {
      final sweep = (count / total) * 6.283185307179586;
      paint.color = color;
      canvas.drawArc(rect, start, sweep, false, paint);
      start += sweep;
    }
  }

  @override
  bool shouldRepaint(covariant _DonutPainter oldDelegate) => oldDelegate.segments != segments;
}

class _UptimePerMonitorCard extends StatelessWidget {
  const _UptimePerMonitorCard();

  @override
  Widget build(BuildContext context) {
    const rows = [
      ('blog.example.org', 94.6, '94,6%', AppColors.statusDown, AppColors.onSurface),
      ('shop.example.com', 98.2, '98,2%', AppColors.statusSlow, AppColors.statusSlow),
      ('backup.example.com', 99.2, '99,2%', AppColors.statusPaused, AppColors.muted),
      ('PC Kerja — Rumah', 99.8, '99,8%', AppColors.statusNormal, AppColors.onSurface),
      ('api.example.com', 99.9, '99,9%', AppColors.statusNormal, AppColors.statusNormal),
      ('db-server:5432', 100.0, '100%', AppColors.statusNormal, AppColors.statusNormal),
    ];
    return StitchCard(
      radius: 18,
      padding: const EdgeInsets.all(16),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Expanded(
                child: Text('Uptime per Monitor', style: uiText(15, weight: FontWeight.w600, lineHeightPx: 20)),
              ),
              Text(
                'Terendah dulu',
                style: uiText(12, color: AppColors.muted, weight: FontWeight.w600, lineHeightPx: 14),
              ),
            ],
          ),
          const SizedBox(height: 16),
          for (var i = 0; i < rows.length; i++) ...[
            if (i > 0) const SizedBox(height: 12),
            Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Expanded(
                      child: Text(
                        rows[i].$1,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: monoStyle(13, color: AppColors.onSurface, weight: FontWeight.w500),
                      ),
                    ),
                    const SizedBox(width: 8),
                    Text(
                      rows[i].$3,
                      style: monoStyle(13, color: rows[i].$5, weight: FontWeight.w500),
                    ),
                  ],
                ),
                const SizedBox(height: 4),
                ClipRRect(
                  borderRadius: BorderRadius.circular(999),
                  child: Container(
                    height: 8,
                    color: AppColors.surfaceHigh,
                    alignment: Alignment.centerLeft,
                    child: FractionallySizedBox(
                      widthFactor: rows[i].$2 / 100,
                      heightFactor: 1,
                      child: DecoratedBox(
                        decoration: BoxDecoration(
                          color: rows[i].$4,
                          borderRadius: BorderRadius.circular(999),
                        ),
                      ),
                    ),
                  ),
                ),
              ],
            ),
          ],
        ],
      ),
    );
  }
}

class _FailureHeatmapCard extends StatelessWidget {
  const _FailureHeatmapCard();

  @override
  Widget build(BuildContext context) {
    return StitchCard(
      radius: 18,
      padding: const EdgeInsets.all(16),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Expanded(
                child: Text('Pola Kegagalan (7×24)', style: uiText(15, weight: FontWeight.w600, lineHeightPx: 20)),
              ),
              Text(
                '7 hari',
                style: uiText(12, color: AppColors.muted, weight: FontWeight.w600, lineHeightPx: 14),
              ),
            ],
          ),
          const SizedBox(height: 12),
          const _FailureHeatmap(),
        ],
      ),
    );
  }
}

class _FailureHeatmap extends StatelessWidget {
  const _FailureHeatmap();

  static const _days = ['Sen', 'Sel', 'Rab', 'Kam', 'Jum', 'Sab', 'Min'];
  static const _matrix = [
    [0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 2, 1, 0, 0, 0, 0, 0, 0, 0, 0],
    [0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0],
    [0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0],
    [0, 0, 1, 2, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0],
    [0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 3, 2, 0, 0, 0, 0, 0, 0, 0, 0],
    [0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0],
    [0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0],
  ];
  static const _hourMarks = [('00', 0), ('06', 6), ('12', 12), ('18', 18), ('23', 23)];

  @override
  Widget build(BuildContext context) {
    const dayWidth = 28.0;
    const gap = 2.3;
    const cellHeight = 10.0;
    return LayoutBuilder(
      builder: (context, constraints) {
        final cellWidth = (constraints.maxWidth - dayWidth - gap * 23) / 24;
        return Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            for (var r = 0; r < _days.length; r++)
              Padding(
                padding: const EdgeInsets.only(bottom: gap),
                child: Row(
                  children: [
                    SizedBox(
                      width: dayWidth,
                      child: Text(
                        _days[r],
                        style: uiText(9.5, color: AppColors.muted, lineHeightPx: 12),
                      ),
                    ),
                    for (var c = 0; c < 24; c++)
                      Container(
                        width: cellWidth,
                        height: cellHeight,
                        margin: EdgeInsets.only(right: c == 23 ? 0 : gap),
                        decoration: BoxDecoration(
                          color: _cellColor(_matrix[r][c]),
                          borderRadius: BorderRadius.circular(2),
                        ),
                      ),
                  ],
                ),
              ),
            const SizedBox(height: 6),
            SizedBox(
              height: 12,
              child: Stack(
                clipBehavior: Clip.none,
                children: [
                  for (final (label, col) in _hourMarks)
                    Positioned(
                      left: dayWidth + col * (cellWidth + gap),
                      child: Text(
                        label,
                        style: monoStyle(9.5, color: AppColors.muted, weight: FontWeight.w500),
                      ),
                    ),
                ],
              ),
            ),
          ],
        );
      },
    );
  }

  static Color _cellColor(int level) => switch (level) {
    0 => AppColors.surfaceHigh,
    1 => AppColors.statusDown.withValues(alpha: 0.35),
    2 => AppColors.statusDown.withValues(alpha: 0.65),
    _ => AppColors.statusDown,
  };
}

class _SlowestCard extends StatelessWidget {
  const _SlowestCard();

  @override
  Widget build(BuildContext context) {
    const rows = [
      ('shop.example.com', '2,4 s', AppColors.statusSlow),
      ('api.example.com', '142 ms', AppColors.onSurface),
      ('db-server:5432', '34 ms', AppColors.onSurface),
    ];
    return StitchCard(
      radius: 18,
      padding: const EdgeInsets.all(16),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Expanded(
                child: Text('3 Paling Lambat', style: uiText(15, weight: FontWeight.w600, lineHeightPx: 20)),
              ),
              Text(
                'Rata-rata respons',
                style: uiText(12, color: AppColors.muted, weight: FontWeight.w600, lineHeightPx: 14),
              ),
            ],
          ),
          const SizedBox(height: 8),
          for (var i = 0; i < rows.length; i++) _StatListRow(
            index: i + 1,
            name: rows[i].$1,
            value: rows[i].$2,
            valueColor: rows[i].$3,
            showDivider: i < rows.length - 1,
          ),
        ],
      ),
    );
  }
}

class _MostDownCard extends StatelessWidget {
  const _MostDownCard();

  @override
  Widget build(BuildContext context) {
    const rows = [
      ('blog.example.org', '3× · 38 mnt', AppColors.statusDown),
      ('shop.example.com', '2× · 12 mnt', AppColors.onSurface),
      ('api.example.com', '1× · 4 mnt', AppColors.onSurface),
    ];
    return StitchCard(
      radius: 18,
      padding: const EdgeInsets.all(16),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Expanded(
                child: Text('3 Paling Sering Down', style: uiText(15, weight: FontWeight.w600, lineHeightPx: 20)),
              ),
              Text(
                '7 hari',
                style: uiText(12, color: AppColors.muted, weight: FontWeight.w600, lineHeightPx: 14),
              ),
            ],
          ),
          const SizedBox(height: 8),
          for (var i = 0; i < rows.length; i++) _StatListRow(
            index: i + 1,
            name: rows[i].$1,
            value: rows[i].$2,
            valueColor: rows[i].$3,
            valueMonoSize: 13,
            showDivider: i < rows.length - 1,
          ),
        ],
      ),
    );
  }
}

class _StatListRow extends StatelessWidget {
  const _StatListRow({
    required this.index,
    required this.name,
    required this.value,
    required this.valueColor,
    required this.showDivider,
    this.valueMonoSize = 14,
  });

  final int index;
  final String name;
  final String value;
  final Color valueColor;
  final bool showDivider;
  final double valueMonoSize;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(vertical: 8),
      decoration: showDivider
          ? const BoxDecoration(
              border: Border(bottom: BorderSide(color: AppColors.outline)),
            )
          : null,
      child: Row(
        children: [
          SizedBox(
            width: 16,
            child: Text(
              '$index',
              style: monoStyle(13, color: AppColors.muted, weight: FontWeight.w500),
            ),
          ),
          const SizedBox(width: 12),
          Expanded(
            child: Text(
              name,
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: monoStyle(13, color: AppColors.onSurface, weight: FontWeight.w500),
            ),
          ),
          const SizedBox(width: 12),
          Text(
            value,
            style: monoStyle(valueMonoSize, color: valueColor, weight: FontWeight.w700),
          ),
        ],
      ),
    );
  }
}
