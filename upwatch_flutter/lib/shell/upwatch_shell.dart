import 'dart:async';
import 'dart:ui' show ImageFilter;

import 'package:material_ui/material_ui.dart';

import '../glass/glass_config.dart';
import '../glass/glass_config_store.dart';
import '../screens/shell_pages.dart';
import '../screens/theme_lab_screen.dart';
import '../theme/upwatch_theme.dart';
import '../widgets/glass_shape.dart';
import 'glass_dock.dart';
import 'shell_backdrop.dart';

/// Shell UpWatch: latar penuh + 4 halaman yang bisa digeser + dock kaca mengambang.
/// Dock bisa diketuk per item maupun digeser (slide) untuk pindah halaman.
class UpWatchShell extends StatefulWidget {
  const UpWatchShell({super.key, required this.initialConfig, required this.store});

  final GlassConfig initialConfig;
  final GlassConfigStore store;

  @override
  State<UpWatchShell> createState() => _UpWatchShellState();
}

class _UpWatchShellState extends State<UpWatchShell> {
  late GlassConfig _config = widget.initialConfig;
  final PageController _pages = PageController();
  int _tab = 0;

  @override
  void dispose() {
    _pages.dispose();
    super.dispose();
  }

  // Slider update tiap tick tanpa menulis disk; simpan saat jari diangkat / pilihan diganti.
  void _apply(GlassConfig next, {bool persist = true}) {
    setState(() => _config = next);
    if (persist) _persist();
  }

  void _persist() => unawaited(widget.store.save(_config));

  void _goTo(int index) {
    if (index == _tab) return;
    setState(() => _tab = index);
    _pages.animateToPage(
      index,
      duration: const Duration(milliseconds: 260),
      curve: Curves.easeOutCubic,
    );
  }

  @override
  Widget build(BuildContext context) {
    final shaderSupported = ImageFilter.isShaderFilterSupported;
    return Scaffold(
      backgroundColor: AppColors.bg,
      body: Stack(
        fit: StackFit.expand,
        children: [
          ShellBackdrop(kind: _config.backdrop),
          // Scrim tipis hanya di atas foto supaya teks tetap terbaca; latar polos tetap datar.
          if (_config.backdrop != PreviewBackdrop.polos)
            const IgnorePointer(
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
            ),
          PageView(
            controller: _pages,
            onPageChanged: (index) => setState(() => _tab = index),
            children: [
              HomePage(config: _config, shaderSupported: shaderSupported),
              GroupsPage(config: _config, shaderSupported: shaderSupported),
              StatsPage(config: _config, shaderSupported: shaderSupported),
              ThemeLabPage(
                config: _config,
                shaderSupported: shaderSupported,
                onChanged: _apply,
                onPersist: _persist,
                onReset: () => _apply(GlassConfig.defaults),
              ),
            ],
          ),
          Positioned.fill(child: _buildDockLayer(shaderSupported)),
        ],
      ),
    );
  }

  Widget _buildDockLayer(bool shaderSupported) {
    return LayoutBuilder(
      builder: (context, constraints) {
        final bottomInset = MediaQuery.paddingOf(context).bottom;
        final dockWidth = constraints.maxWidth;
        return GlassLayer(
          config: _config,
          shaderSupported: shaderSupported,
          role: GlassRole.navbar,
          child: Stack(
            fit: StackFit.expand,
            children: [
              Positioned(
                left: 0,
                bottom: -GlassDock.bleed,
                width: dockWidth,
                child: GlassDock(
                  config: _config,
                  selectedIndex: _tab,
                  onSelect: _goTo,
                  width: dockWidth,
                  shaderSupported: shaderSupported,
                  bottomInset: bottomInset,
                ),
              ),
            ],
          ),
        );
      },
    );
  }
}
