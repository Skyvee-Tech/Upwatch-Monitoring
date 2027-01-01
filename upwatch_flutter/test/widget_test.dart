import 'dart:ui' show Size;

import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart' show Key;
import 'package:shared_preferences/shared_preferences.dart';
import 'package:upwatch_flutter/app.dart';
import 'package:upwatch_flutter/glass/glass_config.dart';
import 'package:upwatch_flutter/glass/glass_config_store.dart';

void main() {
  testWidgets('shell: dock bisa diklik & digeser, Tema bisa Reset dan buka pengaturan lanjutan', (
    tester,
  ) async {
    tester.view.physicalSize = const Size(1080, 1920);
    tester.view.devicePixelRatio = 3.0;
    addTearDown(tester.view.reset);

    SharedPreferences.setMockInitialValues({});
    final store = GlassConfigStore(await SharedPreferences.getInstance());
    await tester.pumpWidget(
      UpWatchApp(store: store, initialConfig: const GlassConfig(blendPx: 27.0)),
    );
    await tester.pumpAndSettle();

    expect(find.text('UpWatch'), findsOneWidget);
    expect(find.text('Semua normal'), findsOneWidget);
    expect(find.text('Cek Link Website'), findsOneWidget);

    // Geser dock ke kanan sampai tab terakhir: pindah layar tanpa klik.
    final dock = find.byKey(const Key('glass-dock'));
    expect(dock, findsOneWidget);
    await tester.drag(dock, const Offset(400, 0));
    await tester.pumpAndSettle();
    expect(find.text('Tema & Kaca'), findsOneWidget);

    expect(find.text('27.0 px'), findsOneWidget);
    await tester.tap(find.text('Reset'));
    await tester.pumpAndSettle();
    expect(find.text('16.0 px'), findsOneWidget);
    expect(store.load().blendPx, GlassConfig.defaults.blendPx);

    await tester.tap(find.text('Pengaturan lanjutan'));
    await tester.pumpAndSettle();
    expect(find.text('Tint kaca'), findsOneWidget);
    await tester.ensureVisible(find.text('Tint kaca'));
    await tester.pumpAndSettle();

    // Klik item dock "Grup" -> pindah ke halaman Grup.
    await tester.tap(find.text('Grup'));
    await tester.pumpAndSettle();
    expect(find.text('Jaringan & Router'), findsOneWidget);

    // Swipe konten ke kiri -> pindah ke halaman Statistik.
    await tester.drag(find.text('Jaringan & Router'), const Offset(-300, 0));
    await tester.pumpAndSettle();
    expect(find.text('7 hari terakhir • data contoh'), findsOneWidget);
  });
}
