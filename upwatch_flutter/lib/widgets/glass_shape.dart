import 'dart:ui' show ImageFilter;

import 'package:material_ui/material_ui.dart';
import 'package:oc_liquid_glass/oc_liquid_glass.dart';

import '../glass/glass_config.dart';

/// Lapisan kaca untuk satu tree (satu halaman / dock). Harus selebar layar supaya
/// koordinat shader cocok dengan backdrop; maksimal 4 bentuk kaca per lapisan.
///
/// Tanpa dukungan shader (bukan Impeller), lapisan ini hanya meneruskan child dan
/// tiap [GlassShape] memakai fallback blur biasa.
class GlassLayer extends StatelessWidget {
  const GlassLayer({
    super.key,
    required this.config,
    required this.shaderSupported,
    required this.child,
  });

  final GlassConfig config;
  final bool shaderSupported;
  final Widget child;

  @override
  Widget build(BuildContext context) {
    if (!shaderSupported) return child;
    return OCLiquidGlassGroup(settings: config.toSettings(), child: child);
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
