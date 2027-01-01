import 'dart:convert';

import 'package:shared_preferences/shared_preferences.dart';

import 'glass_config.dart';

/// Simpan/baca [GlassConfig] di SharedPreferences sebagai satu string JSON.
class GlassConfigStore {
  GlassConfigStore(this._prefs);

  static const String key = 'glass_config_v1';

  final SharedPreferences _prefs;

  /// Data hilang atau rusak tidak boleh bikin layar gagal — selalu kembalikan default.
  GlassConfig load() {
    final raw = _prefs.getString(key);
    if (raw == null) return GlassConfig.defaults;
    try {
      final decoded = jsonDecode(raw);
      if (decoded is! Map<String, Object?>) return GlassConfig.defaults;
      return GlassConfig.fromJson(decoded);
    } catch (_) {
      return GlassConfig.defaults;
    }
  }

  Future<void> save(GlassConfig config) =>
      _prefs.setString(key, jsonEncode(config.toJson()));
}
