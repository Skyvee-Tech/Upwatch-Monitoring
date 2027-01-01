import 'package:material_ui/material_ui.dart';

import '../glass/glass_config.dart';
import '../theme/upwatch_theme.dart';
import '../widgets/glass_shape.dart';

/// Halaman Home di dalam shell: ringkasan status + daftar monitor contoh.
/// Dua tombol kaca bulat di header saling bertumpuk untuk memperlihatkan efek Blend.
class HomePage extends StatelessWidget {
  const HomePage({super.key, required this.config, required this.shaderSupported});

  final GlassConfig config;
  final bool shaderSupported;

  @override
  Widget build(BuildContext context) {
    return GlassLayer(
      config: config,
      shaderSupported: shaderSupported,
      child: SafeArea(
        bottom: false,
        child: Padding(
          padding: const EdgeInsets.fromLTRB(16, 12, 16, 132),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                children: [
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Row(
                          children: [
                            Container(
                              width: 9,
                              height: 9,
                              decoration: const BoxDecoration(
                                color: AppColors.primary,
                                shape: BoxShape.circle,
                              ),
                            ),
                            const SizedBox(width: 7),
                            Text('UpWatch', style: glassTextStyle(20, weight: FontWeight.w700)),
                          ],
                        ),
                        const SizedBox(height: 2),
                        Text(
                          'Data contoh • 6 monitor',
                          style: glassTextStyle(12, color: Colors.white70),
                        ),
                      ],
                    ),
                  ),
                  SizedBox(
                    width: 86,
                    height: 44,
                    child: Stack(
                      children: [
                        Positioned(
                          left: 0,
                          top: 0,
                          child: GlassShape(
                            config: config,
                            shaderSupported: shaderSupported,
                            width: 44,
                            height: 44,
                            radius: 22,
                            child: const Icon(
                              Icons.notifications_rounded,
                              size: 20,
                              color: Colors.white,
                            ),
                          ),
                        ),
                        Positioned(
                          left: 38,
                          top: 4,
                          child: GlassShape(
                            config: config,
                            shaderSupported: shaderSupported,
                            width: 40,
                            height: 40,
                            radius: 20,
                            child: const Icon(Icons.add_rounded, size: 22, color: Colors.white),
                          ),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 18),
              GlassCard(
                config: config,
                shaderSupported: shaderSupported,
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        Container(
                          width: 44,
                          height: 44,
                          decoration: BoxDecoration(
                            color: AppColors.statusNormal.withValues(alpha: 0.16),
                            shape: BoxShape.circle,
                          ),
                          child: const Icon(
                            Icons.check_circle_rounded,
                            color: AppColors.statusNormal,
                            size: 24,
                          ),
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                'Semua normal',
                                style: TextStyle(
                                  fontSize: 16,
                                  fontWeight: FontWeight.w600,
                                  color: Colors.white,
                                ),
                              ),
                              const SizedBox(height: 2),
                              Text(
                                'Terakhir dicek 12 detik lalu',
                                style: TextStyle(fontSize: 11.5, color: Colors.white70),
                              ),
                            ],
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 14),
                    Divider(height: 1, color: Colors.white.withValues(alpha: 0.12)),
                    const SizedBox(height: 12),
                    const Row(
                      children: [
                        Expanded(child: _MiniStat(label: 'Uptime', value: '99,9%')),
                        Expanded(child: _MiniStat(label: 'Respons', value: '182 ms')),
                        Expanded(child: _MiniStat(label: 'Gangguan', value: '0')),
                      ],
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 12),
              GlassCard(
                config: config,
                shaderSupported: shaderSupported,
                padding: const EdgeInsets.fromLTRB(16, 14, 16, 8),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'Monitor',
                      style: TextStyle(fontSize: 12.5, fontWeight: FontWeight.w600, color: Colors.white70),
                    ),
                    const SizedBox(height: 4),
                    const _MonitorRow(
                      icon: Icons.language_rounded,
                      name: 'Website',
                      detail: 'Situs utama',
                      status: 'Normal',
                      color: AppColors.statusNormal,
                    ),
                    const _MonitorRow(
                      icon: Icons.cloud_rounded,
                      name: 'API',
                      detail: 'v1/health',
                      status: 'Normal',
                      color: AppColors.statusNormal,
                    ),
                    const _MonitorRow(
                      icon: Icons.router_rounded,
                      name: 'Router',
                      detail: '192.168.1.1',
                      status: 'Lambat',
                      color: AppColors.statusSlow,
                      last: true,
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

class _MiniStat extends StatelessWidget {
  const _MiniStat({required this.label, required this.value});

  final String label;
  final String value;

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(label, style: TextStyle(fontSize: 11, color: Colors.white70)),
        const SizedBox(height: 2),
        Text(value, style: monoStyle(14, color: Colors.white, weight: FontWeight.w600)),
      ],
    );
  }
}

class _MonitorRow extends StatelessWidget {
  const _MonitorRow({
    required this.icon,
    required this.name,
    required this.detail,
    required this.status,
    required this.color,
    this.last = false,
  });

  final IconData icon;
  final String name;
  final String detail;
  final String status;
  final Color color;
  final bool last;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: EdgeInsets.only(bottom: last ? 4 : 0),
      child: Padding(
        padding: const EdgeInsets.symmetric(vertical: 8),
        child: Row(
          children: [
            Container(
              width: 32,
              height: 32,
              decoration: BoxDecoration(
                color: Colors.white.withValues(alpha: 0.10),
                borderRadius: BorderRadius.circular(10),
              ),
              child: Icon(icon, size: 17, color: Colors.white),
            ),
            const SizedBox(width: 10),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    name,
                    style: const TextStyle(fontSize: 13.5, fontWeight: FontWeight.w600, color: Colors.white),
                  ),
                  Text(detail, style: TextStyle(fontSize: 11, color: Colors.white70)),
                ],
              ),
            ),
            Container(
              width: 7,
              height: 7,
              decoration: BoxDecoration(color: color, shape: BoxShape.circle),
            ),
            const SizedBox(width: 6),
            Text(status, style: TextStyle(fontSize: 11.5, fontWeight: FontWeight.w600, color: color)),
          ],
        ),
      ),
    );
  }
}

/// Halaman Grup: tiga kartu kaca contoh (satu grup per kartu).
class GroupsPage extends StatelessWidget {
  const GroupsPage({super.key, required this.config, required this.shaderSupported});

  final GlassConfig config;
  final bool shaderSupported;

  @override
  Widget build(BuildContext context) {
    return GlassLayer(
      config: config,
      shaderSupported: shaderSupported,
      child: SafeArea(
        bottom: false,
        child: Padding(
          padding: const EdgeInsets.fromLTRB(16, 12, 16, 132),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text('Grup', style: glassTextStyle(20, weight: FontWeight.w700)),
              const SizedBox(height: 4),
              Text('3 grup • 6 monitor', style: glassTextStyle(12, color: Colors.white70)),
              const SizedBox(height: 16),
              _GroupCard(
                config: config,
                shaderSupported: shaderSupported,
                icon: Icons.language_rounded,
                title: 'Website',
                subtitle: '3 monitor • semua normal',
                accent: AppColors.primary,
              ),
              const SizedBox(height: 12),
              _GroupCard(
                config: config,
                shaderSupported: shaderSupported,
                icon: Icons.router_rounded,
                title: 'Jaringan & Router',
                subtitle: '2 monitor • 1 lambat',
                accent: AppColors.statusSlow,
              ),
              const SizedBox(height: 12),
              _GroupCard(
                config: config,
                shaderSupported: shaderSupported,
                icon: Icons.computer_rounded,
                title: 'PC & Laptop Rumah',
                subtitle: '1 monitor • normal',
                accent: AppColors.statusNormal,
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _GroupCard extends StatelessWidget {
  const _GroupCard({
    required this.config,
    required this.shaderSupported,
    required this.icon,
    required this.title,
    required this.subtitle,
    required this.accent,
  });

  final GlassConfig config;
  final bool shaderSupported;
  final IconData icon;
  final String title;
  final String subtitle;
  final Color accent;

  @override
  Widget build(BuildContext context) {
    return GlassCard(
      config: config,
      shaderSupported: shaderSupported,
      radius: 22,
      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 13),
      child: Row(
        children: [
          Container(
            width: 40,
            height: 40,
            decoration: BoxDecoration(
              color: accent.withValues(alpha: 0.18),
              borderRadius: BorderRadius.circular(13),
            ),
            child: Icon(icon, size: 20, color: Colors.white),
          ),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  title,
                  style: const TextStyle(fontSize: 14.5, fontWeight: FontWeight.w600, color: Colors.white),
                ),
                const SizedBox(height: 2),
                Text(subtitle, style: TextStyle(fontSize: 11.5, color: Colors.white70)),
              ],
            ),
          ),
          Icon(Icons.chevron_right_rounded, size: 20, color: Colors.white.withValues(alpha: 0.55)),
        ],
      ),
    );
  }
}

/// Halaman Statistik: kartu grafik uptime + dua kartu ringkasan.
class StatsPage extends StatelessWidget {
  const StatsPage({super.key, required this.config, required this.shaderSupported});

  final GlassConfig config;
  final bool shaderSupported;

  @override
  Widget build(BuildContext context) {
    return GlassLayer(
      config: config,
      shaderSupported: shaderSupported,
      child: SafeArea(
        bottom: false,
        child: Padding(
          padding: const EdgeInsets.fromLTRB(16, 12, 16, 132),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text('Statistik', style: glassTextStyle(20, weight: FontWeight.w700)),
              const SizedBox(height: 4),
              Text('7 hari terakhir • data contoh', style: glassTextStyle(12, color: Colors.white70)),
              const SizedBox(height: 16),
              GlassCard(
                config: config,
                shaderSupported: shaderSupported,
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                'Uptime',
                                style: TextStyle(fontSize: 12, color: Colors.white70),
                              ),
                              const SizedBox(height: 2),
                              Text(
                                '99,9%',
                                style: monoStyle(24, color: Colors.white, weight: FontWeight.w700),
                              ),
                            ],
                          ),
                        ),
                        Container(
                          padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
                          decoration: BoxDecoration(
                            color: AppColors.statusNormal.withValues(alpha: 0.16),
                            borderRadius: BorderRadius.circular(999),
                          ),
                          child: const Text(
                            'Stabil',
                            style: TextStyle(
                              fontSize: 11.5,
                              fontWeight: FontWeight.w600,
                              color: AppColors.statusNormal,
                            ),
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 14),
                    SizedBox(
                      height: 84,
                      width: double.infinity,
                      child: CustomPaint(painter: const _UptimeBarsPainter()),
                    ),
                    const SizedBox(height: 6),
                    Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        for (final day in const ['Sen', 'Rab', 'Jum', 'Min'])
                          Text(day, style: TextStyle(fontSize: 10.5, color: Colors.white54)),
                      ],
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 12),
              Row(
                children: [
                  Expanded(
                    child: GlassCard(
                      config: config,
                      shaderSupported: shaderSupported,
                      radius: 20,
                      padding: const EdgeInsets.all(14),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text('Respons', style: TextStyle(fontSize: 11.5, color: Colors.white70)),
                          const SizedBox(height: 4),
                          Text('182 ms', style: monoStyle(19, color: Colors.white, weight: FontWeight.w600)),
                        ],
                      ),
                    ),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: GlassCard(
                      config: config,
                      shaderSupported: shaderSupported,
                      radius: 20,
                      padding: const EdgeInsets.all(14),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text('Gangguan', style: TextStyle(fontSize: 11.5, color: Colors.white70)),
                          const SizedBox(height: 4),
                          Text('2', style: monoStyle(19, color: Colors.white, weight: FontWeight.w600)),
                        ],
                      ),
                    ),
                  ),
                ],
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _UptimeBarsPainter extends CustomPainter {
  const _UptimeBarsPainter();

  static const List<double> _heights = [
    0.55, 0.72, 0.66, 0.81, 0.77, 0.9, 0.86, 0.7, 0.88, 0.94, 0.83, 0.91, 0.96, 1.0,
  ];

  @override
  void paint(Canvas canvas, Size size) {
    final gap = 4.0;
    final barWidth = (size.width - gap * (_heights.length - 1)) / _heights.length;
    for (var i = 0; i < _heights.length; i++) {
      final h = size.height * _heights[i];
      final rect = RRect.fromRectAndRadius(
        Rect.fromLTWH(i * (barWidth + gap), size.height - h, barWidth, h),
        const Radius.circular(4),
      );
      final color = i == _heights.length - 1
          ? AppColors.primary
          : AppColors.statusNormal.withValues(alpha: 0.55);
      canvas.drawRRect(rect, Paint()..color = color);
    }
  }

  @override
  bool shouldRepaint(covariant _UptimeBarsPainter oldDelegate) => false;
}
