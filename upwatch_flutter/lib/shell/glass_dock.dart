import 'package:material_ui/material_ui.dart';

import '../glass/glass_config.dart';
import '../theme/upwatch_theme.dart';
import '../widgets/glass_shape.dart';

/// Dock kaca selebar layar di tepi bawah (gaya bottom nav Stitch): bisa diketuk
/// per item maupun digeser — tab mengikuti posisi jari.
class GlassDock extends StatelessWidget {
  const GlassDock({
    super.key,
    required this.config,
    required this.selectedIndex,
    required this.onSelect,
    required this.width,
    required this.shaderSupported,
    required this.bottomInset,
    this.height = 64,
  });

  final GlassConfig config;
  final int selectedIndex;
  final ValueChanged<int> onSelect;
  final double width;
  final bool shaderSupported;
  final double bottomInset;
  final double height;

  static const double bleed = 22;
  static const int itemCount = 4;

  static const List<({IconData icon, String label})> items = [
    (icon: Icons.home_outlined, label: 'Home'),
    (icon: Icons.folder_outlined, label: 'Grup'),
    (icon: Icons.bar_chart_outlined, label: 'Statistik'),
    (icon: Icons.settings_outlined, label: 'Pengaturan'),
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
        height: height + bottomInset + bleed,
        radius: bleed,
        shaderSupported: shaderSupported,
        child: Padding(
          padding: EdgeInsets.only(bottom: bottomInset + bleed),
          child: SizedBox(
            height: height,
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
    final color = active ? AppColors.primary : AppColors.muted;
    return Semantics(
      button: true,
      selected: active,
      label: label,
      child: Column(
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          Icon(icon, size: 22, color: color),
          const SizedBox(height: 4),
          Text(
            label,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: uiText(
              12,
              color: color,
              weight: FontWeight.w600,
              lineHeightPx: 14,
              letterSpacing: 0.2,
            ),
          ),
        ],
      ),
    );
  }
}
