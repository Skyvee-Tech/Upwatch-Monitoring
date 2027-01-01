import 'dart:math' as math;

import 'package:material_ui/material_ui.dart';

import '../glass/glass_config.dart';
import '../theme/upwatch_theme.dart';
import '../widgets/glass_shape.dart';
import '../widgets/upwatch_ui.dart';

/// Halaman Tema & Warna di dalam shell, disusun mengikuti layar Stitch
/// "Tema & Warna": kartu pratinjau, seksi berlabel, kartu gaya kaca, dan
/// panel lanjutan. Semua kontrol mengubah seluruh permukaan kaca di shell.
class ThemeLabPage extends StatefulWidget {
  const ThemeLabPage({
    super.key,
    required this.config,
    required this.shaderSupported,
    required this.onChanged,
    required this.onPersist,
    required this.onReset,
  });

  final GlassConfig config;
  final bool shaderSupported;
  final void Function(GlassConfig next, {bool persist}) onChanged;
  final VoidCallback onPersist;
  final VoidCallback onReset;

  @override
  State<ThemeLabPage> createState() => _ThemeLabPageState();
}

class _ThemeLabPageState extends State<ThemeLabPage> {
  bool _advancedOpen = false;

  void _apply(GlassConfig next, {bool persist = true}) =>
      widget.onChanged(next, persist: persist);

  @override
  Widget build(BuildContext context) {
    final config = widget.config;
    final bottomInset = MediaQuery.paddingOf(context).bottom;
    return GlassLayer(
      config: config,
      shaderSupported: widget.shaderSupported,
      child: SafeArea(
        bottom: false,
        child: Column(
          children: [
            const UpWatchTopBar(showDot: true),
            Expanded(
              child: SingleChildScrollView(
                padding: EdgeInsets.fromLTRB(16, 4, 16, 92 + bottomInset),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'Tema & Warna',
                      style: uiText(30, weight: FontWeight.w700, letterSpacing: -0.5, lineHeightPx: 36),
                    ),
                    const SizedBox(height: 16),
                    _PreviewCard(config: config, shaderSupported: widget.shaderSupported),
                    const SizedBox(height: 8),
                    Text(
                      'Pratinjau langsung',
                      style: uiText(12, color: AppColors.muted, weight: FontWeight.w500, lineHeightPx: 16),
                    ),
                    const SizedBox(height: 20),
                    _sectionTitle('Cakupan efek kaca'),
                    const SizedBox(height: 8),
                    _scopeGrid(config),
                    const SizedBox(height: 20),
                    _sectionTitle('Latar belakang'),
                    const SizedBox(height: 8),
                    _backdropTiles(config),
                    const SizedBox(height: 20),
                    _sectionTitle('Gaya kaca'),
                    const SizedBox(height: 8),
                    StitchCard(
                      padding: const EdgeInsets.fromLTRB(16, 8, 16, 12),
                      child: Column(
                        children: [
                          _GlassSlider(
                            label: 'Refraksi',
                            value: config.refractStrength,
                            range: GlassRanges.refract,
                            valueText: config.refractStrength.toStringAsFixed(3),
                            onChanged: (v) =>
                                _apply(config.copyWith(refractStrength: v), persist: false),
                            onChangeEnd: (_) => widget.onPersist(),
                          ),
                          _GlassSlider(
                            label: 'Blur',
                            value: config.blurRadiusPx,
                            range: GlassRanges.blur,
                            valueText: config.blurRadiusPx.toStringAsFixed(1),
                            onChanged: (v) => _apply(config.copyWith(blurRadiusPx: v), persist: false),
                            onChangeEnd: (_) => widget.onPersist(),
                          ),
                          _GlassSlider(
                            label: 'Specular',
                            value: config.specStrength,
                            range: GlassRanges.specStrength,
                            valueText: config.specStrength.toStringAsFixed(1),
                            onChanged: (v) => _apply(config.copyWith(specStrength: v), persist: false),
                            onChangeEnd: (_) => widget.onPersist(),
                          ),
                          _GlassSlider(
                            label: 'Blend',
                            value: config.blendPx,
                            range: GlassRanges.blend,
                            valueText: '${config.blendPx.toStringAsFixed(1)} px',
                            onChanged: (v) => _apply(config.copyWith(blendPx: v), persist: false),
                            onChangeEnd: (_) => widget.onPersist(),
                          ),
                        ],
                      ),
                    ),
                    const SizedBox(height: 12),
                    _advancedCard(config),
                    const SizedBox(height: 12),
                    _statusCard(widget.shaderSupported, config.scope),
                    const SizedBox(height: 16),
                    Center(
                      child: TextButton(
                        onPressed: widget.onReset,
                        style: TextButton.styleFrom(
                          foregroundColor: AppColors.muted,
                          minimumSize: const Size(48, 48),
                          padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
                        ),
                        child: Text(
                          'Kembalikan ke default',
                          style: uiText(13, color: AppColors.muted, weight: FontWeight.w500, lineHeightPx: 18),
                        ),
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _sectionTitle(String text) => Text(
    text,
    style: uiText(15, weight: FontWeight.w600, lineHeightPx: 20),
  );

  Widget _scopeGrid(GlassConfig config) {
    Widget tile(GlassScope option, IconData icon) => _ChoiceTile(
      icon: icon,
      label: option.label,
      selected: config.scope == option,
      onTap: () => _apply(config.copyWith(scope: option)),
    );
    return Column(
      children: [
        Row(
          children: [
            Expanded(child: tile(GlassScope.semua, Icons.auto_awesome_rounded)),
            const SizedBox(width: 8),
            Expanded(child: tile(GlassScope.navbar, Icons.call_to_action_rounded)),
          ],
        ),
        const SizedBox(height: 8),
        Row(
          children: [
            Expanded(child: tile(GlassScope.kartu, Icons.dashboard_rounded)),
            const SizedBox(width: 8),
            Expanded(child: tile(GlassScope.tanpa, Icons.crop_square_rounded)),
          ],
        ),
      ],
    );
  }

  Widget _backdropTiles(GlassConfig config) {
    Widget tile(PreviewBackdrop option, String label, IconData icon) => _ChoiceTile(
      icon: icon,
      label: label,
      selected: config.backdrop == option,
      onTap: () => _apply(config.copyWith(backdrop: option)),
    );
    return Row(
      children: [
        Expanded(child: tile(PreviewBackdrop.polos, 'Polos', Icons.square_rounded)),
        const SizedBox(width: 8),
        Expanded(child: tile(PreviewBackdrop.taman, 'Taman', Icons.park_rounded)),
        const SizedBox(width: 8),
        Expanded(child: tile(PreviewBackdrop.aurora, 'Aurora', Icons.gradient_rounded)),
      ],
    );
  }

  Widget _advancedCard(GlassConfig config) => StitchCard(
    padding: EdgeInsets.zero,
    child: Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        InkWell(
          borderRadius: BorderRadius.circular(18),
          onTap: () => setState(() => _advancedOpen = !_advancedOpen),
          child: Padding(
            padding: const EdgeInsets.fromLTRB(16, 14, 12, 14),
            child: Row(
              children: [
                Expanded(
                  child: Text(
                    'Pengaturan lanjutan',
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: uiText(15, weight: FontWeight.w600, lineHeightPx: 20),
                  ),
                ),
                const SizedBox(width: 8),
                Text(
                  _advancedOpen ? 'Tutup' : '11 lainnya',
                  style: uiText(12, color: AppColors.muted, weight: FontWeight.w600, lineHeightPx: 14),
                ),
                const SizedBox(width: 4),
                AnimatedRotation(
                  turns: _advancedOpen ? 0.5 : 0,
                  duration: const Duration(milliseconds: 180),
                  child: const Icon(Icons.expand_more_rounded, size: 20, color: AppColors.muted),
                ),
              ],
            ),
          ),
        ),
        if (_advancedOpen) ...[
          const Divider(height: 1, thickness: 1, color: AppColors.outline),
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 4, 16, 16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: _advancedControls(config),
            ),
          ),
        ],
      ],
    ),
  );

  List<Widget> _advancedControls(GlassConfig config) => [
    _sectionLabel('Tint kaca'),
    _swatches(
      choices: kTintChoices,
      selectedArgb: config.tintColorArgb,
      onPick: (argb) => _apply(config.copyWith(tintColorArgb: argb)),
    ),
    _GlassSlider(
      label: 'Opasitas tint',
      value: config.tintOpacity,
      range: GlassRanges.tintOpacity,
      valueText: config.tintOpacity.toStringAsFixed(2),
      onChanged: (v) => _apply(config.copyWith(tintOpacity: v), persist: false),
      onChangeEnd: (_) => widget.onPersist(),
    ),
    _sectionLabel('Light band'),
    _swatches(
      choices: kLightbandChoices,
      selectedArgb: config.lightbandColorArgb,
      onPick: (argb) => _apply(config.copyWith(lightbandColorArgb: argb)),
    ),
    _GlassSlider(
      label: 'Kekuatan light band',
      value: config.lightbandStrength,
      range: GlassRanges.lightbandStrength,
      valueText: config.lightbandStrength.toStringAsFixed(2),
      onChanged: (v) => _apply(config.copyWith(lightbandStrength: v), persist: false),
      onChangeEnd: (_) => widget.onPersist(),
    ),
    _GlassSlider(
      label: 'Lebar light band',
      value: config.lightbandWidthPx,
      range: GlassRanges.lightbandWidth,
      valueText: config.lightbandWidthPx.toStringAsFixed(0),
      onChanged: (v) => _apply(config.copyWith(lightbandWidthPx: v), persist: false),
      onChangeEnd: (_) => widget.onPersist(),
    ),
    _GlassSlider(
      label: 'Offset light band',
      value: config.lightbandOffsetPx,
      range: GlassRanges.lightbandOffset,
      valueText: config.lightbandOffsetPx.toStringAsFixed(0),
      onChanged: (v) => _apply(config.copyWith(lightbandOffsetPx: v), persist: false),
      onChangeEnd: (_) => widget.onPersist(),
    ),
    _sectionLabel('Bentuk & highlight'),
    _GlassSlider(
      label: 'Jarak falloff',
      value: config.distortFalloffPx,
      range: GlassRanges.distortFalloff,
      valueText: config.distortFalloffPx.toStringAsFixed(0),
      onChanged: (v) => _apply(config.copyWith(distortFalloffPx: v), persist: false),
      onChangeEnd: (_) => widget.onPersist(),
    ),
    _GlassSlider(
      label: 'Eksponen distorsi',
      value: config.distortExponent,
      range: GlassRanges.distortExponent,
      valueText: config.distortExponent.toStringAsFixed(1),
      onChanged: (v) => _apply(config.copyWith(distortExponent: v), persist: false),
      onChangeEnd: (_) => widget.onPersist(),
    ),
    _GlassSlider(
      label: 'Ketajaman specular',
      value: config.specPower,
      range: GlassRanges.specPower,
      valueText: config.specPower.toStringAsFixed(0),
      onChanged: (v) => _apply(config.copyWith(specPower: v), persist: false),
      onChangeEnd: (_) => widget.onPersist(),
    ),
    _GlassSlider(
      label: 'Lebar specular',
      value: config.specWidth,
      range: GlassRanges.specWidth,
      valueText: config.specWidth.toStringAsFixed(1),
      onChanged: (v) => _apply(config.copyWith(specWidth: v), persist: false),
      onChangeEnd: (_) => widget.onPersist(),
    ),
    _GlassSlider(
      label: 'Sudut specular',
      value: config.specAngle,
      range: GlassRanges.specAngle,
      valueText: '${(config.specAngle * 180 / math.pi).round()}°',
      onChanged: (v) => _apply(config.copyWith(specAngle: v), persist: false),
      onChangeEnd: (_) => widget.onPersist(),
    ),
  ];

  Widget _sectionLabel(String text) => Padding(
    padding: const EdgeInsets.only(top: 12, bottom: 8),
    child: Text(
      text,
      style: uiText(12, color: AppColors.muted, weight: FontWeight.w600, lineHeightPx: 16),
    ),
  );

  Widget _swatches({
    required List<({String label, Color color})> choices,
    required int selectedArgb,
    required ValueChanged<int> onPick,
  }) => Padding(
    padding: const EdgeInsets.only(bottom: 4),
    child: Wrap(
      spacing: 10,
      runSpacing: 8,
      children: [
        for (final choice in choices)
          _ColorSwatch(
            label: choice.label,
            color: choice.color,
            selected: choice.color.toARGB32() == selectedArgb,
            onTap: () => onPick(choice.color.toARGB32()),
          ),
      ],
    ),
  );

  Widget _statusCard(bool shaderSupported, GlassScope scope) {
    final active = shaderSupported && scope != GlassScope.tanpa;
    final text = switch (scope) {
      GlassScope.tanpa => 'Efek kaca dimatikan. Semua permukaan memakai warna padat.',
      _ when !shaderSupported =>
        'Shader kaca tidak didukung di perangkat ini (butuh Impeller). Shell memakai blur biasa; refraksi, specular, dan blend tidak terlihat.',
      _ => 'Shader kaca aktif (Impeller). Cakupan: ${scope.label}.',
    };
    return StitchCard(
      radius: 16,
      padding: const EdgeInsets.all(12),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Icon(
            active ? Icons.check_circle_rounded : Icons.info_outline_rounded,
            size: 18,
            color: active ? AppColors.statusNormal : AppColors.muted,
          ),
          const SizedBox(width: 8),
          Expanded(
            child: Text(
              text,
              style: uiText(12, color: AppColors.muted, lineHeightPx: 16),
            ),
          ),
        ],
      ),
    );
  }
}

class _PreviewCard extends StatelessWidget {
  const _PreviewCard({required this.config, required this.shaderSupported});

  final GlassConfig config;
  final bool shaderSupported;

  @override
  Widget build(BuildContext context) {
    return GlassCard(
      config: config,
      shaderSupported: shaderSupported,
      radius: 18,
      padding: const EdgeInsets.all(16),
      child: Column(
        children: [
          Row(
            children: [
              const UpWatchWordmark(size: 16),
              const Spacer(),
              StitchPrimaryButton(
                label: 'Cek Sekarang',
                padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
                onTap: () {},
              ),
            ],
          ),
          const SizedBox(height: 12),
          const _PreviewRow(
            name: 'api.example.com',
            statusLabel: 'Normal · 142 ms',
            icon: Icons.check_circle_rounded,
            color: AppColors.statusNormal,
          ),
          const SizedBox(height: 8),
          const _PreviewRow(
            name: 'blog.example.org',
            statusLabel: 'Down',
            icon: Icons.warning_amber_rounded,
            color: AppColors.statusDown,
          ),
          const SizedBox(height: 12),
          const Divider(height: 1, thickness: 1, color: AppColors.outline),
          const SizedBox(height: 10),
          Row(
            children: [
              for (final item in const [
                (icon: Icons.home_rounded, label: 'Home', active: true),
                (icon: Icons.folder_rounded, label: 'Grup', active: false),
                (icon: Icons.bar_chart_rounded, label: 'Statistik', active: false),
                (icon: Icons.palette_rounded, label: 'Tema', active: false),
              ])
                Expanded(
                  child: Column(
                    children: [
                      Icon(
                        item.icon,
                        size: 18,
                        color: item.active ? AppColors.primary : AppColors.muted,
                      ),
                      const SizedBox(height: 2),
                      Text(
                        item.label,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: uiText(
                          10.5,
                          color: item.active ? AppColors.primary : AppColors.muted,
                          weight: item.active ? FontWeight.w600 : FontWeight.w500,
                          lineHeightPx: 14,
                        ),
                      ),
                    ],
                  ),
                ),
            ],
          ),
        ],
      ),
    );
  }
}

class _PreviewRow extends StatelessWidget {
  const _PreviewRow({
    required this.name,
    required this.statusLabel,
    required this.icon,
    required this.color,
  });

  final String name;
  final String statusLabel;
  final IconData icon;
  final Color color;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(12),
        border: Border.all(color: AppColors.outline),
      ),
      child: Row(
        children: [
          Expanded(
            child: Text(
              name,
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: monoStyle(12, color: AppColors.onSurface, weight: FontWeight.w500),
            ),
          ),
          const SizedBox(width: 8),
          Icon(icon, size: 14, color: color),
          const SizedBox(width: 4),
          Text(
            statusLabel,
            style: uiText(12, color: color, weight: FontWeight.w500, lineHeightPx: 16),
          ),
        ],
      ),
    );
  }
}

class _ChoiceTile extends StatelessWidget {
  const _ChoiceTile({
    required this.icon,
    required this.label,
    required this.selected,
    required this.onTap,
  });

  final IconData icon;
  final String label;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final tile = Material(
      color: AppColors.surface,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(16),
        side: BorderSide(
          color: selected ? AppColors.onSurface : AppColors.outline,
          width: selected ? 1.5 : 1,
        ),
      ),
      clipBehavior: Clip.antiAlias,
      child: InkWell(
        onTap: onTap,
        child: ConstrainedBox(
          constraints: const BoxConstraints(minHeight: 48),
          child: Padding(
            padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
            child: Row(
              children: [
                Icon(icon, size: 18, color: selected ? AppColors.onSurface : AppColors.muted),
                const SizedBox(width: 8),
                Expanded(
                  child: Text(
                    label,
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: uiText(12, weight: FontWeight.w500, lineHeightPx: 16),
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
    return Semantics(button: true, selected: selected, child: tile);
  }
}

class _GlassSlider extends StatelessWidget {
  const _GlassSlider({
    required this.label,
    required this.value,
    required this.range,
    required this.valueText,
    required this.onChanged,
    this.onChangeEnd,
  });

  final String label;
  final double value;
  final ({double min, double max}) range;
  final String valueText;
  final ValueChanged<double> onChanged;
  final ValueChanged<double>? onChangeEnd;

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Padding(
          padding: const EdgeInsets.only(top: 6),
          child: Row(
            children: [
              Expanded(
                child: Text(
                  label,
                  style: uiText(13, weight: FontWeight.w500, lineHeightPx: 18),
                ),
              ),
              Text(valueText, style: monoStyle(12, color: AppColors.muted, weight: FontWeight.w500)),
            ],
          ),
        ),
        SizedBox(
          height: 34,
          child: Slider(
            value: value.clamp(range.min, range.max),
            min: range.min,
            max: range.max,
            onChanged: onChanged,
            onChangeEnd: onChangeEnd,
            semanticFormatterCallback: (v) => '$label $valueText',
          ),
        ),
      ],
    );
  }
}

class _ColorSwatch extends StatelessWidget {
  const _ColorSwatch({
    required this.label,
    required this.color,
    required this.selected,
    required this.onTap,
  });

  final String label;
  final Color color;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final checkColor = color.computeLuminance() > 0.5 ? Colors.black : Colors.white;
    return Semantics(
      button: true,
      selected: selected,
      label: 'Warna $label',
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(10),
        child: Container(
          width: 34,
          height: 34,
          decoration: BoxDecoration(
            color: color,
            borderRadius: BorderRadius.circular(10),
            border: Border.all(
              color: selected ? AppColors.onSurface : AppColors.outline,
              width: selected ? 2 : 1,
            ),
          ),
          child: selected ? Icon(Icons.check_rounded, size: 18, color: checkColor) : null,
        ),
      ),
    );
  }
}
