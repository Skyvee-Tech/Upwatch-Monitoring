import 'dart:ui' show Size;

import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart' show BackdropFilter, Key;
import 'package:shared_preferences/shared_preferences.dart';
import 'package:upwatch_flutter/app.dart';
import 'package:upwatch_flutter/glass/glass_config.dart';
import 'package:upwatch_flutter/glass/glass_config_store.dart';
import 'package:upwatch_flutter/widgets/upwatch_ui.dart';

void main() {
  testWidgets('shell: dock bisa diklik & digeser, Pengaturan membuka Tema & Warna, Reset berfungsi', (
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
    expect(find.text('Semua Monitor'), findsOneWidget);
    expect(find.text('1 layanan bermasalah'), findsOneWidget);
    expect(find.text('Cek Link Website'), findsNothing);

    final dock = find.byKey(const Key('glass-dock'));
    expect(dock, findsOneWidget);
    expect(find.descendant(of: dock, matching: find.text('Pengaturan')), findsOneWidget);
    expect(find.descendant(of: dock, matching: find.text('Tema')), findsNothing);

    // Geser dock ke kanan sampai tab terakhir: pindah ke Pengaturan tanpa klik.
    await tester.drag(dock, const Offset(400, 0));
    await tester.pumpAndSettle();
    expect(find.text('Tampilan'), findsOneWidget);
    expect(find.text('Notifikasi & Pengecekan'), findsOneWidget);
    expect(find.text('Data & Aplikasi'), findsOneWidget);
    expect(find.text('Debug'), findsOneWidget);
    expect(find.text('Dibuat oleh Skyvee Tech'), findsOneWidget);

    // Pengaturan -> Tema & Warna sebagai halaman turunan tanpa dock.
    await tester.tap(find.text('Tema & Warna'));
    await tester.pumpAndSettle();
    expect(find.text('Tema & Warna'), findsOneWidget);
    expect(find.byKey(const Key('glass-dock')), findsNothing);
    expect(find.text('Cakupan efek kaca'), findsOneWidget);

    await tester.ensureVisible(find.text('27.0 px'));
    await tester.pumpAndSettle();
    expect(find.text('27.0 px'), findsOneWidget);
    await tester.ensureVisible(find.text('Kembalikan ke default'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Kembalikan ke default'));
    await tester.pumpAndSettle();
    expect(find.text('16.0 px'), findsOneWidget);
    expect(store.load().blendPx, GlassConfig.defaults.blendPx);

    await tester.ensureVisible(find.text('Pengaturan lanjutan'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Pengaturan lanjutan'));
    await tester.pumpAndSettle();
    expect(find.text('Tint kaca'), findsOneWidget);
    await tester.ensureVisible(find.text('Tint kaca'));
    await tester.pumpAndSettle();

    // Tombol kembali ke Pengaturan.
    await tester.tap(find.bySemanticsLabel('Kembali ke Pengaturan'));
    await tester.pumpAndSettle();
    expect(find.text('Tampilan'), findsOneWidget);
    expect(find.byKey(const Key('glass-dock')), findsOneWidget);

    // Klik item dock "Grup" -> pindah ke halaman Grup.
    await tester.tap(find.descendant(of: dock, matching: find.text('Grup')));
    await tester.pumpAndSettle();
    expect(find.text('Jaringan & Router'), findsOneWidget);
    expect(find.text('6 monitor dalam 3 grup'), findsOneWidget);

    // Swipe konten ke kiri -> pindah ke halaman Statistik.
    await tester.drag(find.text('6 monitor dalam 3 grup'), const Offset(-300, 0));
    await tester.pumpAndSettle();
    expect(find.text('Distribusi Status'), findsOneWidget);
    expect(find.text('99,4%'), findsOneWidget);
  });

  testWidgets('cakupan kaca di Tema & Warna: Navbar saja, Kartu saja, dan Tanpa kaca mengubah permukaan', (
    tester,
  ) async {
    tester.view.physicalSize = const Size(1080, 1920);
    tester.view.devicePixelRatio = 3.0;
    addTearDown(tester.view.reset);

    SharedPreferences.setMockInitialValues({});
    final store = GlassConfigStore(await SharedPreferences.getInstance());
    await tester.pumpWidget(
      UpWatchApp(store: store, initialConfig: GlassConfig.defaults),
    );
    await tester.pumpAndSettle();

    // Default Navbar saja: 4 kartu stat Home solid, dock kaca (fallback blur).
    expect(find.byType(BackdropFilter), findsNWidgets(1));

    final dock = find.byKey(const Key('glass-dock'));
    Future<void> pickScope(String scope) async {
      await tester.tap(find.descendant(of: dock, matching: find.text('Pengaturan')));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Tema & Warna'));
      await tester.pumpAndSettle();
      final option = find.text(scope);
      await tester.ensureVisible(option);
      await tester.pumpAndSettle();
      await tester.tap(option);
      await tester.pumpAndSettle();
      await tester.tap(find.bySemanticsLabel('Kembali ke Pengaturan'));
      await tester.pumpAndSettle();
      await tester.tap(find.descendant(of: dock, matching: find.text('Home')));
      await tester.pumpAndSettle();
    }

    await pickScope('Kartu saja');
    expect(store.load().scope, GlassScope.kartu);
    expect(find.byType(BackdropFilter), findsNWidgets(4));

    await pickScope('Tanpa kaca');
    expect(store.load().scope, GlassScope.tanpa);
    expect(find.byType(BackdropFilter), findsNothing);

    await pickScope('Seluruh aplikasi');
    expect(store.load().scope, GlassScope.semua);
    expect(find.byType(BackdropFilter), findsNWidgets(5));

    await pickScope('Navbar saja');
    expect(store.load().scope, GlassScope.navbar);
    expect(find.byType(BackdropFilter), findsNWidgets(1));
  });

  testWidgets('Pengaturan: seksi Stitch, retensi riwayat, dialog hapus, dan switch berfungsi', (
    tester,
  ) async {
    tester.view.physicalSize = const Size(1080, 1920);
    tester.view.devicePixelRatio = 3.0;
    addTearDown(tester.view.reset);

    SharedPreferences.setMockInitialValues({});
    final store = GlassConfigStore(await SharedPreferences.getInstance());
    await tester.pumpWidget(
      UpWatchApp(store: store, initialConfig: GlassConfig.defaults),
    );
    await tester.pumpAndSettle();

    final dock = find.byKey(const Key('glass-dock'));
    await tester.tap(find.descendant(of: dock, matching: find.text('Pengaturan')));
    await tester.pumpAndSettle();

    expect(find.text('Tampilan'), findsOneWidget);
    expect(find.text('Gelap · Aksen Merah'), findsOneWidget);
    expect(find.text('Kirim notifikasi push untuk'), findsOneWidget);
    expect(find.text('Live mode'), findsOneWidget);
    expect(find.text('Biar cek tetap jalan'), findsOneWidget);
    expect(find.text('30 hari'), findsNWidgets(2));

    // Retensi: nilai dan chip ikut berubah.
    await tester.ensureVisible(find.text('7 hari'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('7 hari'));
    await tester.pumpAndSettle();
    expect(find.text('7 hari'), findsNWidgets(2));

    // Switch: SSL semula aktif lalu bisa dimatikan.
    final ssl = find.byKey(const Key('settings-switch-SSL'));
    expect(tester.widget<StitchSwitch>(ssl).value, isTrue);
    await tester.ensureVisible(ssl);
    await tester.pumpAndSettle();
    await tester.tap(ssl);
    await tester.pumpAndSettle();
    expect(tester.widget<StitchSwitch>(ssl).value, isFalse);

    // Dialog konfirmasi hapus riwayat.
    await tester.ensureVisible(find.text('Hapus semua riwayat'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Hapus semua riwayat'));
    await tester.pumpAndSettle();
    expect(find.text('Hapus semua riwayat?'), findsOneWidget);
    expect(find.text('Ya, hapus'), findsOneWidget);
    await tester.tap(find.text('Batal'));
    await tester.pumpAndSettle();
    expect(find.text('Hapus semua riwayat?'), findsNothing);
  });
}
