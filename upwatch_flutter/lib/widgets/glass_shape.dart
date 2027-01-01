import 'dart:ui' show ImageFilter;

import 'package:material_ui/material_ui.dart';
import 'package:oc_liquid_glass/oc_liquid_glass.dart';

import '../glass/glass_config.dart';
import '../theme/upwatch_theme.dart';

/// Peran tree kaca: isi halaman (kartu/tombol) atau lapisan dock/navbar.
enum GlassRole { konten, navbar }

class _GlassRoleScope extends InheritedWidget {
  const _GlassRoleScope({required this.role, required super.child});

  final GlassRole role;

  static GlassRole of(BuildContext context) =>
      context.dependOnInheritedWidgetOfExactType<_GlassRoleScope>()?.role ?? GlassRole.konten;

  @override
  bool updateShouldNotify(_GlassRoleScope oldWidget) => role != oldWidget.role;
}

bool _glassEnabled(GlassConfig config, GlassRole role) => switch (role) {
  GlassRole.konten => config.scope.forKonten,
  GlassRole.navbar => config.scope.forNavbar,
};

/// Lapisan kaca untuk satu tree (satu halaman / dock). Harus selebar layar supaya
/// koordinat shader cocok dengan backdrop; maksimal 4 bentuk kaca per lapisan.
///
/// Tanpa dukungan shader (bukan Impeller), lapisan ini hanya meneruskan child dan
/// tiap [GlassShape] memakai fallback blur biasa. Bila cakupan [GlassConfig.scope]
/// mengecualikan [role] ini, kaca dimatikan dan [GlassShape] memakai permukaan padat.
class GlassLayer extends StatelessWidget {
  const GlassLayer({
    super.key,
    required this.config,
    required this.shaderSupported,
    required this.child,
    this.role = GlassRole.konten,
  });

  final GlassConfig config;
  final bool shaderSupported;
  final Widget child;
  final GlassRole role;

  @override
  Widget build(BuildContext context) {
    final scoped = _GlassRoleScope(role: role, child: child);
    if (!shaderSupported || !_glassEnabled(config, role)) return scoped;
    return OCLiquidGlassGroup(settings: config.toSettings(), child: scoped);
  }
}

/// Satu permukaan kaca yang mengikuti [GlassConfig]: shader oc_liquid_glass (Impeller)
/// atau fallback blur backdrop biasa tanpa refraksi.
class GlassShape extends StatelessWidget {
  const GlassShape({
    super.key,
    required this.config,
    required this.shaderSupported,
    required this.radius,
    required this.child,
    this.width,
    this.height,
  });

  final GlassConfig config;
  final bool shaderSupported;
  final double radius;
  final Widget child;
  final double? width;
  final double? height;

  @override
  Widget build(BuildContext context) {
    // Material transparan di dalam bentuk kaca supaya ripple/tap tetap tergambar di atas kaca.
    final content = Material(type: MaterialType.transparency, child: child);
    if (!_glassEnabled(config, _GlassRoleScope.of(context))) {
      // Tanpa kaca: kartu datar Stitch (surface-container + hairline outline).
      return Container(
        width: width,
        height: height,
        clipBehavior: Clip.antiAlias,
        decoration: BoxDecoration(
          color: AppColors.surface,
          borderRadius: BorderRadius.circular(radius),
          border: Border.all(color: AppColors.outline),
        ),
        child: content,
      );
    }
    if (shaderSupported) {
      return OCLiquidGlass(
        width: width,
        height: height,
        borderRadius: radius,
        color: config.tint,
        child: content,
      );
    }
    // Fallback jujur tanpa shader: blur backdrop biasa + tint, tanpa refraksi.
    final sigma = config.blurRadiusPx <= 0.01 ? 0.01 : config.blurRadiusPx.clamp(0.01, 20.0);
    return ClipRRect(
      borderRadius: BorderRadius.circular(radius),
      child: BackdropFilter(
        filter: ImageFilter.blur(sigmaX: sigma, sigmaY: sigma),
        child: Container(
          width: width,
          height: height,
          decoration: BoxDecoration(
            color: config.tint,
            borderRadius: BorderRadius.circular(radius),
            border: Border.all(color: Colors.white.withValues(alpha: 0.22)),
          ),
          child: content,
        ),
      ),
    );
  }
}

/// Kartu kaca seragam untuk isi halaman shell.
class GlassCard extends StatelessWidget {
  const GlassCard({
    super.key,
    required this.config,
    required this.shaderSupported,
    required this.child,
    this.radius = 24,
    this.padding = const EdgeInsets.all(16),
  });

  final GlassConfig config;
  final bool shaderSupported;
  final Widget child;
  final double radius;
  final EdgeInsetsGeometry padding;

  @override
  Widget build(BuildContext context) {
    return GlassShape(
      config: config,
      shaderSupported: shaderSupported,
      width: double.infinity,
      radius: radius,
      child: Padding(padding: padding, child: child),
    );
  }
}
