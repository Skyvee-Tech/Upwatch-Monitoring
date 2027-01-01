import 'package:material_ui/material_ui.dart';

import 'glass/glass_config.dart';
import 'glass/glass_config_store.dart';
import 'shell/upwatch_shell.dart';
import 'theme/upwatch_theme.dart';

class UpWatchApp extends StatelessWidget {
  const UpWatchApp({super.key, required this.store, required this.initialConfig});

  final GlassConfigStore store;
  final GlassConfig initialConfig;

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'UpWatch',
      debugShowCheckedModeBanner: false,
      theme: buildUpWatchTheme(),
      home: UpWatchShell(initialConfig: initialConfig, store: store),
    );
  }
}
