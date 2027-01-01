import 'package:material_ui/material_ui.dart';

import '../glass/glass_config.dart';
import '../theme/upwatch_theme.dart';

/// Latar shell di belakang semua halaman dan permukaan kaca.
class ShellBackdrop extends StatelessWidget {
  const ShellBackdrop({super.key, required this.kind});

  final PreviewBackdrop kind;

  @override
  Widget build(BuildContext context) {
    return switch (kind) {
      PreviewBackdrop.taman => Image.asset(
        'assets/backgrounds/taman.jpg',
        fit: BoxFit.cover,
        gaplessPlayback: true,
      ),
      PreviewBackdrop.aurora => const CustomPaint(painter: _AuroraPainter()),
      PreviewBackdrop.polos => const ColoredBox(color: AppColors.bg),
    };
  }
}

/// Scrim tipis di atas latar non-Polos supaya teks tetap terbaca; latar Polos tetap datar.
class ShellScrim extends StatelessWidget {
  const ShellScrim({super.key});

  @override
  Widget build(BuildContext context) {
    return const IgnorePointer(
      child: DecoratedBox(
        decoration: BoxDecoration(
          gradient: LinearGradient(
            begin: Alignment.topCenter,
            end: Alignment.bottomCenter,
            colors: [Color(0x99000000), Color(0x1A000000), Color(0x99000000)],
            stops: [0.0, 0.42, 1.0],
          ),
        ),
      ),
    );
  }
}

/// Aurora UpWatch: tiga bola aksen statis di atas latar gelap.
class _AuroraPainter extends CustomPainter {
  const _AuroraPainter();

  @override
  void paint(Canvas canvas, Size size) {
    canvas.drawRect(Offset.zero & size, Paint()..color = AppColors.bg);
    void ball(double fx, double fy, double radiusFactor, double alpha) {
      final center = Offset(size.width * fx, size.height * fy);
      final radius = size.shortestSide * radiusFactor;
      final paint = Paint()
        ..shader = RadialGradient(
          colors: [
            AppColors.primary.withValues(alpha: alpha),
            AppColors.primary.withValues(alpha: 0),
          ],
        ).createShader(Rect.fromCircle(center: center, radius: radius));
      canvas.drawCircle(center, radius, paint);
    }

    ball(0.18, 0.30, 0.72, 0.55);
    ball(0.86, 0.18, 0.60, 0.36);
    ball(0.58, 0.88, 0.75, 0.30);
  }

  @override
  bool shouldRepaint(covariant _AuroraPainter oldDelegate) => false;
}
