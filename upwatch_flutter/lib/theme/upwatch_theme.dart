import 'package:material_ui/material_ui.dart';

/// Token warna gelap UpWatch v2 (sama dengan app native) untuk slice Flutter ini.
abstract final class AppColors {
  static const Color bg = Color(0xFF0B0B0C);
  static const Color surface = Color(0xFF171717);
  static const Color surfaceHigh = Color(0xFF222224);
  static const Color outline = Color(0xFF2A2A2C);
  static const Color onSurface = Color(0xFFF5F5F5);
  static const Color muted = Color(0xFF9A9AA0);
  static const Color primary = Color(0xFFE5333A);
  static const Color onPrimary = Color(0xFF0D0D0D);
  static const Color statusNormal = Color(0xFF3FB97A);
  static const Color statusSlow = Color(0xFFE0A526);
  static const Color statusDown = Color(0xFFF0434B);
  static const Color statusPaused = Color(0xFF8E8E93);
  static const Color errorContainer = Color(0xFF1A0B0C);
  static const Color errorBorder = Color(0xFF5C2326);
}

/// Gaya teks datar ala Stitch (Inter), pengganti [glassTextStyle] untuk isi halaman.
TextStyle uiText(
  double size, {
  Color color = AppColors.onSurface,
  FontWeight weight = FontWeight.w400,
  double? lineHeightPx,
  double? letterSpacing,
}) => TextStyle(
  fontFamily: 'Inter',
  fontSize: size,
  fontWeight: weight,
  color: color,
  height: lineHeightPx == null ? null : lineHeightPx / size,
  letterSpacing: letterSpacing,
);

/// Tema gelap UpWatch: Inter untuk teks, aksen merah bawaan, latar hampir hitam.
ThemeData buildUpWatchTheme() {
  final scheme = ColorScheme.fromSeed(
    seedColor: AppColors.primary,
    brightness: Brightness.dark,
  ).copyWith(
    primary: AppColors.primary,
    onPrimary: Colors.white,
    surface: AppColors.surface,
    onSurface: AppColors.onSurface,
    outline: AppColors.outline,
    surfaceContainerHigh: AppColors.surfaceHigh,
  );

  return ThemeData(
    useMaterial3: true,
    brightness: Brightness.dark,
    colorScheme: scheme,
    scaffoldBackgroundColor: AppColors.bg,
    fontFamily: 'Inter',
    splashFactory: InkRipple.splashFactory,
    textTheme: const TextTheme(
      bodyMedium: TextStyle(fontFamily: 'Inter', color: AppColors.onSurface),
    ),
    sliderTheme: const SliderThemeData(
      trackHeight: 3,
      activeTrackColor: AppColors.primary,
      inactiveTrackColor: AppColors.outline,
      thumbColor: AppColors.primary,
      overlayColor: Color(0x33E5333A),
      thumbShape: RoundSliderThumbShape(enabledThumbRadius: 7),
      overlayShape: RoundSliderOverlayShape(overlayRadius: 16),
    ),
  );
}

/// Teks angka/teknis memakai JetBrains Mono seperti di app native.
TextStyle monoStyle(double size, {Color color = AppColors.muted, FontWeight weight = FontWeight.w500}) =>
    TextStyle(fontFamily: 'JetBrainsMono', fontSize: size, color: color, fontWeight: weight);

/// Teks yang diletakkan langsung di atas latar (di luar kartu) butuh bayangan tipis.
TextStyle glassTextStyle(double size, {FontWeight weight = FontWeight.w500, Color color = Colors.white}) =>
    TextStyle(
      fontFamily: 'Inter',
      fontSize: size,
      fontWeight: weight,
      color: color,
      shadows: const [Shadow(color: Color(0x99000000), blurRadius: 8)],
    );
