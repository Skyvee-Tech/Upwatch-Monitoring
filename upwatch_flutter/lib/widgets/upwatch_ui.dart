import 'package:material_ui/material_ui.dart';

import '../theme/upwatch_theme.dart';

/// Komponen datar mengikuti template Stitch UpWatch (mode gelap).

/// Wordmark "UpWatch": "Up" terang, "Watch" memakai aksen primer.
class UpWatchWordmark extends StatelessWidget {
  const UpWatchWordmark({super.key, this.size = 20});

  final double size;

  @override
  Widget build(BuildContext context) {
    final style = uiText(size, weight: FontWeight.w700, letterSpacing: -0.3, lineHeightPx: size * 1.3);
    return Text.rich(
      TextSpan(
        children: [
          TextSpan(text: 'Up', style: style),
          TextSpan(text: 'Watch', style: style.copyWith(color: AppColors.primary)),
        ],
      ),
      style: style,
      maxLines: 1,
      semanticsLabel: 'UpWatch',
    );
  }
}

/// Top app bar standar Stitch: wordmark di kiri, tombol tambah & notifikasi di kanan.
class UpWatchTopBar extends StatelessWidget {
  const UpWatchTopBar({super.key, this.notificationBadge, this.showDot = false});

  /// Angka badge notifikasi; null berarti tanpa badge (atau pakai [showDot]).
  final String? notificationBadge;
  final bool showDot;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          const UpWatchWordmark(),
          Row(
            children: [
              StitchIconButton(
                icon: Icons.add_outlined,
                semanticLabel: 'Tambah monitor',
                onTap: () {},
              ),
              const SizedBox(width: 8),
              StitchIconButton(
                icon: Icons.notifications_outlined,
                semanticLabel: notificationBadge == null
                    ? 'Notifikasi'
                    : 'Notifikasi, $notificationBadge belum dibaca',
                onTap: () {},
                // Stitch: badge angka -top-1 -right-1, titik indikator top-2 right-2 (di dalam tombol).
                badgeTop: notificationBadge == null && showDot ? 8 : -4,
                badgeRight: notificationBadge == null && showDot ? 8 : -4,
                badge: notificationBadge != null
                    ? _CountBadge(text: notificationBadge!)
                    : showDot
                    ? const _DotBadge()
                    : null,
              ),
            ],
          ),
        ],
      ),
    );
  }
}

class _CountBadge extends StatelessWidget {
  const _CountBadge({required this.text});

  final String text;

  @override
  Widget build(BuildContext context) {
    return Container(
      constraints: const BoxConstraints(minWidth: 20, minHeight: 20),
      padding: const EdgeInsets.symmetric(horizontal: 4),
      alignment: Alignment.center,
      decoration: const BoxDecoration(color: AppColors.primary, shape: BoxShape.circle),
      child: Text(
        text,
        style: uiText(12, color: AppColors.onPrimary, weight: FontWeight.w600, lineHeightPx: 14),
      ),
    );
  }
}

class _DotBadge extends StatelessWidget {
  const _DotBadge();

  @override
  Widget build(BuildContext context) {
    return Container(
      width: 6,
      height: 6,
      decoration: const BoxDecoration(color: AppColors.primary, shape: BoxShape.circle),
    );
  }
}

/// Tombol ikon kotak 44px radius 12 dengan border hairline (button-icon Stitch).
class StitchIconButton extends StatelessWidget {
  const StitchIconButton({
    super.key,
    required this.icon,
    this.onTap,
    this.semanticLabel,
    this.badge,
    this.badgeTop = -4,
    this.badgeRight = -4,
    this.size = 44,
  });

  final IconData icon;
  final VoidCallback? onTap;
  final String? semanticLabel;
  final Widget? badge;
  final double badgeTop;
  final double badgeRight;
  final double size;

  @override
  Widget build(BuildContext context) {
    final button = Material(
      color: AppColors.surface,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(12),
        side: const BorderSide(color: AppColors.outline),
      ),
      clipBehavior: Clip.antiAlias,
      child: InkWell(
        onTap: onTap,
        child: SizedBox(
          width: size,
          height: size,
          child: Icon(icon, size: 20, color: AppColors.onSurface),
        ),
      ),
    );
    final wrapped = badge == null
        ? button
        : Stack(
            clipBehavior: Clip.none,
            children: [
              button,
              Positioned(top: badgeTop, right: badgeRight, child: IgnorePointer(child: badge!)),
            ],
          );
    if (semanticLabel == null) return wrapped;
    return Semantics(button: true, label: semanticLabel, child: wrapped);
  }
}

/// Tile ikon 44px radius 12 (surface variant + hairline), dipakai di kartu & baris.
class StitchIconTile extends StatelessWidget {
  const StitchIconTile({
    super.key,
    required this.icon,
    this.background = AppColors.surfaceHigh,
    this.borderColor = AppColors.outline,
    this.iconColor = AppColors.muted,
    this.size = 44,
  });

  final IconData icon;
  final Color background;
  final Color borderColor;
  final Color iconColor;
  final double size;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: size,
      height: size,
      decoration: BoxDecoration(
        color: background,
        borderRadius: BorderRadius.circular(12),
        border: Border.all(color: borderColor),
      ),
      child: Icon(icon, size: 20, color: iconColor),
    );
  }
}

/// Kartu datar Stitch: surface-container, border hairline 1px, radius 16-18.
class StitchCard extends StatelessWidget {
  const StitchCard({
    super.key,
    required this.child,
    this.radius = 18,
    this.padding = const EdgeInsets.all(16),
    this.color = AppColors.surface,
    this.borderColor = AppColors.outline,
    this.onTap,
    this.width,
  });

  final Widget child;
  final double radius;
  final EdgeInsetsGeometry padding;
  final Color color;
  final Color borderColor;
  final VoidCallback? onTap;
  final double? width;

  @override
  Widget build(BuildContext context) {
    final content = Padding(padding: padding, child: child);
    if (onTap != null) {
      return SizedBox(
        width: width,
        child: Material(
          color: color,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(radius),
            side: BorderSide(color: borderColor),
          ),
          clipBehavior: Clip.antiAlias,
          child: InkWell(onTap: onTap, child: content),
        ),
      );
    }
    return Container(
      width: width,
      decoration: BoxDecoration(
        color: color,
        borderRadius: BorderRadius.circular(radius),
        border: Border.all(color: borderColor),
      ),
      child: content,
    );
  }
}

/// Kartu bergaris putus-putus (tile "Tambah grup").
class DashedCard extends StatelessWidget {
  const DashedCard({
    super.key,
    required this.child,
    this.radius = 18,
    this.padding = const EdgeInsets.all(16),
    this.onTap,
  });

  final Widget child;
  final double radius;
  final EdgeInsetsGeometry padding;
  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    return Material(
      color: AppColors.surface,
      borderRadius: BorderRadius.circular(radius),
      clipBehavior: Clip.antiAlias,
      child: CustomPaint(
        painter: _DashedRRectPainter(radius: radius, color: AppColors.outline),
        child: InkWell(
          onTap: onTap,
          child: Padding(padding: padding, child: child),
        ),
      ),
    );
  }
}

class _DashedRRectPainter extends CustomPainter {
  const _DashedRRectPainter({required this.radius, required this.color});

  final double radius;
  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final path = Path()
      ..addRRect(
        RRect.fromRectAndRadius(
          Rect.fromLTWH(0.5, 0.5, size.width - 1, size.height - 1),
          Radius.circular(radius),
        ),
      );
    final paint = Paint()
      ..color = color
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1;
    const dash = 6.0;
    const gap = 4.0;
    for (final metric in path.computeMetrics()) {
      var distance = 0.0;
      while (distance < metric.length) {
        final end = (distance + dash).clamp(0.0, metric.length);
        canvas.drawPath(metric.extractPath(distance, end), paint);
        distance += dash + gap;
      }
    }
  }

  @override
  bool shouldRepaint(covariant _DashedRRectPainter oldDelegate) =>
      oldDelegate.radius != radius || oldDelegate.color != color;
}

/// Tombol primer Stitch: isi aksen, teks on-primary.
class StitchPrimaryButton extends StatelessWidget {
  const StitchPrimaryButton({
    super.key,
    required this.label,
    this.icon,
    this.onTap,
    this.expanded = false,
    this.padding = const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
  });

  final String label;
  final IconData? icon;
  final VoidCallback? onTap;
  final bool expanded;
  final EdgeInsetsGeometry padding;

  @override
  Widget build(BuildContext context) {
    final button = Material(
      color: AppColors.primary,
      borderRadius: BorderRadius.circular(12),
      clipBehavior: Clip.antiAlias,
      child: InkWell(
        onTap: onTap,
        child: Padding(
          padding: padding,
          child: Row(
            mainAxisSize: expanded ? MainAxisSize.max : MainAxisSize.min,
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              if (icon != null) ...[
                Icon(icon, size: 18, color: AppColors.onPrimary),
                const SizedBox(width: 8),
              ],
              Text(
                label,
                style: uiText(12.5, color: AppColors.onPrimary, weight: FontWeight.w600, lineHeightPx: 18),
              ),
            ],
          ),
        ),
      ),
    );
    if (!expanded) return button;
    return SizedBox(width: double.infinity, child: button);
  }
}

/// Kontrol segmented Stitch (container surface + item terpilih beraksen).
class StitchSegmented extends StatelessWidget {
  const StitchSegmented({
    super.key,
    required this.labels,
    required this.selected,
    required this.onSelected,
    this.crossAxisCount = 1,
  });

  final List<String> labels;
  final int selected;
  final ValueChanged<int> onSelected;
  final int crossAxisCount;

  @override
  Widget build(BuildContext context) {
    final itemPadding = const EdgeInsets.symmetric(horizontal: 8, vertical: 12);
    Widget item(int index) {
      final active = index == selected;
      return Material(
        color: active ? AppColors.primary : Colors.transparent,
        borderRadius: BorderRadius.circular(12),
        clipBehavior: Clip.antiAlias,
        child: InkWell(
          onTap: () => onSelected(index),
          child: Padding(
            padding: itemPadding,
            child: Center(
              child: Text(
                labels[index],
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                style: uiText(
                  12,
                  color: active ? AppColors.onPrimary : AppColors.muted,
                  weight: FontWeight.w500,
                  lineHeightPx: 16,
                ),
              ),
            ),
          ),
        ),
      );
    }

    final children = <Widget>[];
    if (crossAxisCount <= 1) {
      children.add(
        Row(
          children: [
            for (var i = 0; i < labels.length; i++) Expanded(child: item(i)),
          ],
        ),
      );
    } else {
      final rows = (labels.length / crossAxisCount).ceil();
      for (var r = 0; r < rows; r++) {
        if (r > 0) children.add(const SizedBox(height: 4));
        children.add(
          Row(
            children: [
              for (var c = 0; c < crossAxisCount; c++)
                Expanded(
                  child: r * crossAxisCount + c < labels.length
                      ? item(r * crossAxisCount + c)
                      : const SizedBox.shrink(),
                ),
            ],
          ),
        );
      }
    }

    return Container(
      padding: const EdgeInsets.all(4),
      decoration: BoxDecoration(
        color: AppColors.surface,
        borderRadius: BorderRadius.circular(16),
        border: Border.all(color: AppColors.outline),
      ),
      child: Column(mainAxisSize: MainAxisSize.min, children: children),
    );
  }
}

/// Switch pill Stitch (48x28) dengan area sentuh 48px.
class StitchSwitch extends StatelessWidget {
  const StitchSwitch({
    super.key,
    required this.value,
    required this.onChanged,
    this.label,
  });

  final bool value;
  final ValueChanged<bool> onChanged;
  final String? label;

  @override
  Widget build(BuildContext context) {
    const duration = Duration(milliseconds: 100);
    final track = AnimatedContainer(
      duration: duration,
      curve: Curves.easeOut,
      width: 48,
      height: 28,
      padding: const EdgeInsets.all(4),
      decoration: BoxDecoration(
        color: value ? AppColors.primary : AppColors.surfaceHigh,
        borderRadius: BorderRadius.circular(999),
        border: Border.all(color: value ? AppColors.primary : AppColors.outline),
      ),
      child: AnimatedAlign(
        duration: duration,
        curve: Curves.easeOut,
        alignment: value ? Alignment.centerRight : Alignment.centerLeft,
        child: Container(
          width: 20,
          height: 20,
          decoration: BoxDecoration(
            color: value ? AppColors.onPrimary : AppColors.muted,
            shape: BoxShape.circle,
          ),
        ),
      ),
    );
    return Semantics(
      button: true,
      toggled: value,
      label: label,
      child: InkResponse(
        onTap: () => onChanged(!value),
        radius: 24,
        child: SizedBox(width: 48, height: 48, child: Center(child: track)),
      ),
    );
  }
}
