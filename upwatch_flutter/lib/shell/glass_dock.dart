import 'package:material_ui/material_ui.dart';

import '../glass/glass_config.dart';
import '../theme/upwatch_theme.dart';
import '../widgets/glass_shape.dart';

/// Dock kaca mengambang: bisa diketuk per item maupun digeser — tab mengikuti posisi jari.
class GlassDock extends StatelessWidget {
  const GlassDock({
    super.key,
    required this.config,
    required this.selectedIndex,
    required this.onSelect,
    required this.width,
    required this.shaderSupported,
    this.height = 64,
  });

  final GlassConfig config;
  final int selectedIndex;
  final ValueChanged<int> onSelect;
  final double width;
  final bool shaderSupported;
  final double height;

  static const int itemCount = 4;

  static const List<({IconData icon, String label})> items = [
    (icon: Icons.home_rounded, label: 'Home'),
    (icon: Icons.folder_rounded, label: 'Grup'),
    (icon: Icons.bar_chart_rounded, label: 'Statistik'),
    (icon: Icons.palette_rounded, label: 'Tema'),
  ];

  @override
  Widget build(BuildContext context) {
    final itemWidth = width / itemCount;
    void pick(double localX) {
      final next = (localX / itemWidth).floor().clamp(0, itemCount - 1);
      if (next != selectedIndex) onSelect(next);
    }

    return GestureDetector(
      key: const Key('glass-dock'),
      behavior: HitTestBehavior.opaque,
      onTapUp: (details) => pick(details.localPosition.dx),
      onHorizontalDragStart: (details) => pick(details.localPosition.dx),
      onHorizontalDragUpdate: (details) => pick(details.localPosition.dx),
      child: GlassShape(
        config: config,
        width: width,
        height: height,
        radius: height / 2,
        shaderSupported: shaderSupported,
        child: Stack(
          children: [
            AnimatedPositioned(
              duration: const Duration(milliseconds: 220),
              curve: Curves.easeOutCubic,
              left: selectedIndex * itemWidth + (itemWidth - 40) / 2,
              top: 13,
              width: 40,
              height: 24,
              child: DecoratedBox(
                decoration: BoxDecoration(
                  color: AppColors.primary,
                  borderRadius: BorderRadius.circular(12),
                ),
              ),
            ),
            Positioned.fill(
              child: Row(
                children: [
                  for (var i = 0; i < itemCount; i++)
                    Expanded(
                      child: _DockItem(
                        icon: items[i].icon,
                        label: items[i].label,
                        active: i == selectedIndex,
                      ),
                    ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _DockItem extends StatelessWidget {
  const _DockItem({required this.icon, required this.label, required this.active});

  final IconData icon;
  final String label;
  final bool active;

  @override
  Widget build(BuildContext context) {
    return Column(
      mainAxisAlignment: MainAxisAlignment.center,
      children: [
        SizedBox(
          height: 24,
          child: Icon(icon, size: 19, color: Colors.white),
        ),
        const SizedBox(height: 2),
        Text(
          label,
          maxLines: 1,
          overflow: TextOverflow.ellipsis,
          style: glassTextStyle(9.5, weight: active ? FontWeight.w600 : FontWeight.w500),
        ),
      ],
    );
  }
}
