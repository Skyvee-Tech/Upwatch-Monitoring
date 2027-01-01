import 'dart:ui' show Color;

import 'package:oc_liquid_glass/oc_liquid_glass.dart';

/// Latar pratinjau di layar Tema: foto taman, Aurora prosedural, atau polos.
enum PreviewBackdrop { taman, aurora, polos }

/// Permukaan mana yang mendapat efek kaca.
enum GlassScope {
  semua('Seluruh aplikasi'),
  navbar('Navbar saja'),
  kartu('Kartu saja'),
  tanpa('Tanpa kaca');

  const GlassScope(this.label);

  final String label;

  bool get forNavbar => this == semua || this == navbar;
  bool get forKonten => this == semua || this == kartu;
}

/// Rentang tiap parameter kaca; satu sumber untuk slider dan validasi JSON.
abstract final class GlassRanges {
  static const ({double min, double max}) refract = (min: -0.20, max: 0.0);
  static const ({double min, double max}) blur = (min: 0.0, max: 10.0);
  static const ({double min, double max}) specStrength = (min: 0.0, max: 30.0);
  static const ({double min, double max}) blend = (min: 0.0, max: 30.0);
  static const ({double min, double max}) distortFalloff = (min: 5.0, max: 80.0);
  static const ({double min, double max}) distortExponent = (min: 1.0, max: 10.0);
  static const ({double min, double max}) specPower = (min: 1.0, max: 100.0);
  static const ({double min, double max}) specWidth = (min: 0.5, max: 8.0);
  static const ({double min, double max}) specAngle = (min: 0.0, max: 6.2832);
  static const ({double min, double max}) lightbandStrength = (min: 0.0, max: 1.5);
  static const ({double min, double max}) lightbandWidth = (min: 0.0, max: 60.0);
  static const ({double min, double max}) lightbandOffset = (min: 0.0, max: 30.0);
  static const ({double min, double max}) tintOpacity = (min: 0.0, max: 0.8);
}

/// Pilihan warna tint dan light band; disimpan sebagai ARGB di JSON.
const List<({String label, Color color})> kTintChoices = [
  (label: 'Netral', color: Color(0xFFFFFFFF)),
  (label: 'Gelap', color: Color(0xFF171717)),
  (label: 'Merah', color: Color(0xFFE5333A)),
  (label: 'Sian', color: Color(0xFF22D3EE)),
  (label: 'Emas', color: Color(0xFFF59E0B)),
  (label: 'Hijau', color: Color(0xFF22C55E)),
  (label: 'Ungu', color: Color(0xFF8B5CF6)),
];

const List<({String label, Color color})> kLightbandChoices = [
  (label: 'Putih', color: Color(0xFFFFFFFF)),
  (label: 'Sian', color: Color(0xFF7DE3F4)),
  (label: 'Emas', color: Color(0xFFFFD166)),
  (label: 'Merah muda', color: Color(0xFFFF8FB1)),
  (label: 'Merah', color: Color(0xFFE5333A)),
];

/// Semua nilai yang bisa diatur user untuk efek kaca; immutable, aman dari JSON rusak.
class GlassConfig {
  const GlassConfig({
    this.refractStrength = -0.06,
    this.blurRadiusPx = 2.0,
    this.specStrength = 4.0,
    this.blendPx = 16.0,
    this.distortFalloffPx = 35.0,
    this.distortExponent = 4.0,
    this.specPower = 4.0,
    this.specWidth = 1.5,
    this.specAngle = 0.8,
    this.lightbandStrength = 0.35,
    this.lightbandWidthPx = 24.0,
    this.lightbandOffsetPx = 8.0,
    this.lightbandColorArgb = 0xFFFFFFFF,
    this.tintColorArgb = 0xFF171717,
    this.tintOpacity = 0.38,
    // Default mengikuti tampilan datar Stitch (latar gelap polos, kaca di navbar).
    this.backdrop = PreviewBackdrop.polos,
    this.scope = GlassScope.navbar,
  });

  final double refractStrength;
  final double blurRadiusPx;
  final double specStrength;
  final double blendPx;
  final double distortFalloffPx;
  final double distortExponent;
  final double specPower;
  final double specWidth;
  final double specAngle;
  final double lightbandStrength;
  final double lightbandWidthPx;
  final double lightbandOffsetPx;
  final int lightbandColorArgb;
  final int tintColorArgb;
  final double tintOpacity;
  final PreviewBackdrop backdrop;
  final GlassScope scope;

  static const GlassConfig defaults = GlassConfig();

  Color get tintColor => Color(tintColorArgb);
  Color get lightbandColor => Color(lightbandColorArgb);

  /// Tint siap pakai untuk [OCLiquidGlass.color] (warna + opasitas pilihan user).
  Color get tint => tintColor.withValues(alpha: tintOpacity);

  /// Petakan ke parameter shader oc_liquid_glass.
  OCLiquidGlassSettings toSettings() => OCLiquidGlassSettings(
    blendPx: blendPx,
    refractStrength: refractStrength,
    distortFalloffPx: distortFalloffPx,
    distortExponent: distortExponent,
    blurRadiusPx: blurRadiusPx,
    specAngle: specAngle,
    specStrength: specStrength,
    specPower: specPower,
    specWidth: specWidth,
    lightbandOffsetPx: lightbandOffsetPx,
    lightbandWidthPx: lightbandWidthPx,
    lightbandStrength: lightbandStrength,
    lightbandColor: lightbandColor,
  );

  GlassConfig copyWith({
    double? refractStrength,
    double? blurRadiusPx,
    double? specStrength,
    double? blendPx,
    double? distortFalloffPx,
    double? distortExponent,
    double? specPower,
    double? specWidth,
    double? specAngle,
    double? lightbandStrength,
    double? lightbandWidthPx,
    double? lightbandOffsetPx,
    int? lightbandColorArgb,
    int? tintColorArgb,
    double? tintOpacity,
    PreviewBackdrop? backdrop,
    GlassScope? scope,
  }) => GlassConfig(
    refractStrength: refractStrength ?? this.refractStrength,
    blurRadiusPx: blurRadiusPx ?? this.blurRadiusPx,
    specStrength: specStrength ?? this.specStrength,
    blendPx: blendPx ?? this.blendPx,
    distortFalloffPx: distortFalloffPx ?? this.distortFalloffPx,
    distortExponent: distortExponent ?? this.distortExponent,
    specPower: specPower ?? this.specPower,
    specWidth: specWidth ?? this.specWidth,
    specAngle: specAngle ?? this.specAngle,
    lightbandStrength: lightbandStrength ?? this.lightbandStrength,
    lightbandWidthPx: lightbandWidthPx ?? this.lightbandWidthPx,
    lightbandOffsetPx: lightbandOffsetPx ?? this.lightbandOffsetPx,
    lightbandColorArgb: lightbandColorArgb ?? this.lightbandColorArgb,
    tintColorArgb: tintColorArgb ?? this.tintColorArgb,
    tintOpacity: tintOpacity ?? this.tintOpacity,
    backdrop: backdrop ?? this.backdrop,
    scope: scope ?? this.scope,
  );

  Map<String, Object> toJson() => {
    'v': 1,
    'refractStrength': refractStrength,
    'blurRadiusPx': blurRadiusPx,
    'specStrength': specStrength,
    'blendPx': blendPx,
    'distortFalloffPx': distortFalloffPx,
    'distortExponent': distortExponent,
    'specPower': specPower,
    'specWidth': specWidth,
    'specAngle': specAngle,
    'lightbandStrength': lightbandStrength,
    'lightbandWidthPx': lightbandWidthPx,
    'lightbandOffsetPx': lightbandOffsetPx,
    'lightbandColorArgb': lightbandColorArgb,
    'tintColorArgb': tintColorArgb,
    'tintOpacity': tintOpacity,
    'backdrop': backdrop.name,
    'scope': scope.name,
  };

  /// JSON dari disk bisa hilang, typo, atau di luar rentang; semua jatuh ke default/clamp.
  factory GlassConfig.fromJson(Map<String, Object?> json) {
    const d = GlassConfig.defaults;
    return GlassConfig(
      refractStrength: _d(json['refractStrength'], d.refractStrength, GlassRanges.refract),
      blurRadiusPx: _d(json['blurRadiusPx'], d.blurRadiusPx, GlassRanges.blur),
      specStrength: _d(json['specStrength'], d.specStrength, GlassRanges.specStrength),
      blendPx: _d(json['blendPx'], d.blendPx, GlassRanges.blend),
      distortFalloffPx: _d(json['distortFalloffPx'], d.distortFalloffPx, GlassRanges.distortFalloff),
      distortExponent: _d(json['distortExponent'], d.distortExponent, GlassRanges.distortExponent),
      specPower: _d(json['specPower'], d.specPower, GlassRanges.specPower),
      specWidth: _d(json['specWidth'], d.specWidth, GlassRanges.specWidth),
      specAngle: _d(json['specAngle'], d.specAngle, GlassRanges.specAngle),
      lightbandStrength: _d(json['lightbandStrength'], d.lightbandStrength, GlassRanges.lightbandStrength),
      lightbandWidthPx: _d(json['lightbandWidthPx'], d.lightbandWidthPx, GlassRanges.lightbandWidth),
      lightbandOffsetPx: _d(json['lightbandOffsetPx'], d.lightbandOffsetPx, GlassRanges.lightbandOffset),
      lightbandColorArgb: _i(json['lightbandColorArgb'], d.lightbandColorArgb),
      tintColorArgb: _i(json['tintColorArgb'], d.tintColorArgb),
      tintOpacity: _d(json['tintOpacity'], d.tintOpacity, GlassRanges.tintOpacity),
      backdrop: _backdrop(json['backdrop']),
      scope: _scope(json['scope']),
    );
  }

  static double _d(Object? raw, double fallback, ({double min, double max}) range) {
    final value = raw is num ? raw.toDouble() : fallback;
    if (value.isNaN || value.isInfinite) return fallback;
    return value.clamp(range.min, range.max);
  }

  static int _i(Object? raw, int fallback) => raw is int ? raw : fallback;

  static PreviewBackdrop _backdrop(Object? raw) {
    for (final value in PreviewBackdrop.values) {
      if (value.name == raw) return value;
    }
    return GlassConfig.defaults.backdrop;
  }

  static GlassScope _scope(Object? raw) {
    for (final value in GlassScope.values) {
      if (value.name == raw) return value;
    }
    return GlassConfig.defaults.scope;
  }
}
