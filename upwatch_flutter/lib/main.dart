import 'dart:async';

import 'package:material_ui/material_ui.dart';
import 'package:oc_liquid_glass/oc_liquid_glass.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'app.dart';
import 'glass/glass_config_store.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  final prefs = await SharedPreferences.getInstance();
  final store = GlassConfigStore(prefs);
  // Muat shader lebih awal supaya kaca tidak sempat tampil tanpa efek saat pertama dibuka.
  unawaited(OCLiquidGlassGroup.precacheShader().catchError((Object _) {}));
  runApp(UpWatchApp(store: store, initialConfig: store.load()));
}
