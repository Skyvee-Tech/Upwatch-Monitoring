import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart' show Color;
import 'package:shared_preferences/shared_preferences.dart';
import 'package:upwatch_flutter/glass/glass_config.dart';
import 'package:upwatch_flutter/glass/glass_config_store.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  group('GlassConfig', () {
    test('defaults bertahan setelah round-trip JSON', () {
      final encoded = jsonEncode(GlassConfig.defaults.toJson());
      final decoded = GlassConfig.fromJson(jsonDecode(encoded) as Map<String, Object?>);
      expect(decoded.toJson(), GlassConfig.defaults.toJson());
    });

    test('nilai di luar rentang di-clamp, tipe salah jatuh ke default', () {
      final c = GlassConfig.fromJson({
        'refractStrength': 5.0,
        'blurRadiusPx': -3,
        'blendPx': 'banyak',
        'specAngle': double.nan,
        'tintOpacity': 9.0,
        'lightbandWidthPx': 999,
        'tintColorArgb': 'putih',
        'backdrop': 'tidak-ada',
      });
      expect(c.refractStrength, GlassRanges.refract.max);
      expect(c.blurRadiusPx, GlassRanges.blur.min);
      expect(c.blendPx, GlassConfig.defaults.blendPx);
      expect(c.specAngle, GlassConfig.defaults.specAngle);
      expect(c.tintOpacity, GlassRanges.tintOpacity.max);
      expect(c.lightbandWidthPx, GlassRanges.lightbandWidth.max);
      expect(c.tintColorArgb, GlassConfig.defaults.tintColorArgb);
      expect(c.backdrop, PreviewBackdrop.polos);
    });

    test('scope tersimpan di JSON dan nilai tak dikenal jatuh ke default', () {
      const c = GlassConfig(scope: GlassScope.kartu);
      final decoded = GlassConfig.fromJson(jsonDecode(jsonEncode(c.toJson())) as Map<String, Object?>);
      expect(decoded.scope, GlassScope.kartu);
      expect(GlassConfig.fromJson({'scope': 'ngawur'}).scope, GlassScope.navbar);
      expect(GlassConfig.defaults.scope, GlassScope.navbar);
      expect(GlassConfig.defaults.backdrop, PreviewBackdrop.polos);
      expect(GlassScope.navbar.forNavbar, isTrue);
      expect(GlassScope.navbar.forKonten, isFalse);
      expect(GlassScope.kartu.forNavbar, isFalse);
      expect(GlassScope.kartu.forKonten, isTrue);
      expect(GlassScope.tanpa.forNavbar, isFalse);
      expect(GlassScope.tanpa.forKonten, isFalse);
    });

    test('toSettings memetakan semua parameter dan tint memakai opasitas', () {
      const c = GlassConfig(
        refractStrength: -0.1,
        blurRadiusPx: 3.5,
        specStrength: 8,
        blendPx: 20,
        lightbandColorArgb: 0xFFFFD166,
        tintColorArgb: 0xFF22D3EE,
        tintOpacity: 0.4,
      );
      final s = c.toSettings();
      expect(s.refractStrength, -0.1);
      expect(s.blurRadiusPx, 3.5);
      expect(s.specStrength, 8);
      expect(s.blendPx, 20);
      expect(s.lightbandColor, const Color(0xFFFFD166));
      expect(c.tint, const Color(0x6622D3EE));
    });
  });

  group('GlassConfigStore', () {
    test('JSON rusak jatuh ke default', () async {
      SharedPreferences.setMockInitialValues({GlassConfigStore.key: '{bukan json'});
      final store = GlassConfigStore(await SharedPreferences.getInstance());
      expect(store.load().toJson(), GlassConfig.defaults.toJson());
    });

    test('simpan lalu baca mengembalikan nilai yang sama', () async {
      SharedPreferences.setMockInitialValues({});
      final store = GlassConfigStore(await SharedPreferences.getInstance());
      const c = GlassConfig(
        blendPx: 26,
        tintColorArgb: 0xFF22D3EE,
        tintOpacity: 0.4,
        backdrop: PreviewBackdrop.aurora,
      );
      await store.save(c);
      final loaded = store.load();
      expect(loaded.blendPx, 26);
      expect(loaded.tintColorArgb, 0xFF22D3EE);
      expect(loaded.tintOpacity, 0.4);
      expect(loaded.backdrop, PreviewBackdrop.aurora);
    });
  });
}
