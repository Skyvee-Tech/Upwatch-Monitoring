import 'dart:math' as math;

import 'package:material_ui/material_ui.dart';

import '../glass/glass_config.dart';
import '../theme/upwatch_theme.dart';
import '../widgets/glass_shape.dart';

/// Halaman Tema & Kaca di dalam shell: tombol Reset + satu kartu kaca berisi semua slider.
/// Perubahan langsung dipakai seluruh permukaan kaca di shell (dock, kartu, tombol).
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
    return GlassLayer(
      config: config,
      shaderSupported: widget.shaderSupported,
      child: SafeArea(
        bottom: false,
        child: Padding(
          padding: const EdgeInsets.fromLTRB(16, 12, 16, 108),
          child: Column(
            children: [
              Row(
                children: [
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text('Tema & Kaca', style: glassTextStyle(20, weight: FontWeight.w700)),
                        const SizedBox(height: 2),
                        Text(
                          'Berlaku langsung di seluruh shell',
                          style: glassTextStyle(12, color: Colors.white70),
                        ),
                      ],
                    ),
                  ),
                  GlassShape(
                    config: config,
                    shaderSupported: widget.shaderSupported,
                    width: 88,
                    height: 36,
                    radius: 18,
                    child: InkWell(
                      borderRadius: BorderRadius.circular(18),
                      onTap: widget.onReset,
                      child: Row(
                        mainAxisAlignment: MainAxisAlignment.center,
                        children: [
                          const Icon(Icons.restart_alt_rounded, size: 16, color: AppColors.primary),
                          const SizedBox(width: 4),
                          const Text(
                            'Reset',
                            style: TextStyle(
                              fontSize: 12.5,
                              fontWeight: FontWeight.w600,
                              color: AppColors.primary,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 14),
              Expanded(
                child: GlassCard(
                  config: config,
                  shaderSupported: widget.shaderSupported,
                  padding: EdgeInsets.zero,
                  child: SingleChildScrollView(
                    padding: const EdgeInsets.fromLTRB(16, 14, 16, 16),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          'Atur kaca sesukamu — semua permukaan kaca di shell berubah langsung dan tersimpan otomatis.',
                          style: TextStyle(fontSize: 12.5, height: 1.35, color: Colors.white70),
                        ),
                        const SizedBox(height: 12),
                        _backdropRow(config),
                        const SizedBox(height: 8),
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
                        _advancedToggle(),
                        if (_advancedOpen) ..._advancedControls(config),
                        _statusCard(widget.shaderSupported),
                      ],
                    ),
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _backdropRow(GlassConfig config) => Row(
    children: [
      Text('Latar', style: TextStyle(fontSize: 12.5, color: Colors.white70)),
      const SizedBox(width: 10),
      Expanded(
        child: Wrap(
          spacing: 8,
          runSpacing: 6,
          children: [
            for (final option in PreviewBackdrop.values)
              _PillChoice(
                label: switch (option) {
                  PreviewBackdrop.taman => 'Taman',
                  PreviewBackdrop.aurora => 'Aurora',
                  PreviewBackdrop.polos => 'Polos',
                },
                selected: config.backdrop == option,
                onTap: () => _apply(config.copyWith(backdrop: option)),
              ),
          ],
        ),
      ),
    ],
  );

  Widget _advancedToggle() => InkWell(
    borderRadius: BorderRadius.circular(10),
    onTap: () => setState(() => _advancedOpen = !_advancedOpen),
    child: Padding(
      padding: const EdgeInsets.symmetric(vertical: 10),
      child: Row(
        children: [
          const Expanded(
            child: Text(
              'Pengaturan lanjutan',
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: TextStyle(fontSize: 13.5, fontWeight: FontWeight.w600, color: Colors.white),
            ),
          ),
          const SizedBox(width: 8),
          Text(
            _advancedOpen ? 'Tutup' : '11 lainnya',
            style: const TextStyle(fontSize: 12, color: Colors.white70),
          ),
          const SizedBox(width: 4),
          AnimatedRotation(
            turns: _advancedOpen ? 0.5 : 0,
            duration: const Duration(milliseconds: 180),
            child: const Icon(Icons.expand_more_rounded, size: 20, color: Colors.white70),
          ),
        ],
      ),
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
    padding: const EdgeInsets.only(top: 8, bottom: 8),
    child: Text(
      text,
      style: const TextStyle(fontSize: 12.5, fontWeight: FontWeight.w600, color: Colors.white),
    ),
  );

  Widget _swatches({
    required List<({String label, Color color})> choices,
    required int selectedArgb,
    required ValueChanged<int> onPick,
  }) => Padding(
    padding: const EdgeInsets.only(bottom: 6),
    child: Wrap(
      spacing: 12,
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

  Widget _statusCard(bool shaderSupported) => Container(
    margin: const EdgeInsets.only(top: 12),
    padding: const EdgeInsets.all(12),
    decoration: BoxDecoration(
      color: Colors.white.withValues(alpha: 0.06),
      borderRadius: BorderRadius.circular(14),
      border: Border.all(color: Colors.white.withValues(alpha: 0.10)),
    ),
    child: Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Icon(
          shaderSupported ? Icons.auto_awesome_rounded : Icons.info_outline_rounded,
          size: 17,
          color: shaderSupported ? AppColors.statusNormal : Colors.white70,
        ),
        const SizedBox(width: 8),
        Expanded(
          child: Text(
            shaderSupported
                ? 'Shader kaca aktif (Impeller). Semua permukaan kaca di shell memakai pengaturan ini.'
                : 'Shader kaca tidak didukung di perangkat ini (butuh Impeller). Shell memakai blur biasa; refraksi, specular, dan blend tidak terlihat.',
            style: const TextStyle(fontSize: 12, height: 1.35, color: Colors.white70),
          ),
        ),
      ],
    ),
  );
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
        Row(
          children: [
            Expanded(
              child: Text(
                label,
                style: const TextStyle(fontSize: 12.5, fontWeight: FontWeight.w500, color: Colors.white),
              ),
            ),
            Text(valueText, style: monoStyle(11.5, color: Colors.white70)),
          ],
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

class _PillChoice extends StatelessWidget {
  const _PillChoice({required this.label, required this.selected, required this.onTap});

  final String label;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Semantics(
      button: true,
      selected: selected,
      child: InkWell(
        borderRadius: BorderRadius.circular(999),
        onTap: onTap,
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 160),
          padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
          decoration: BoxDecoration(
            color: selected ? AppColors.primary.withValues(alpha: 0.22) : Colors.transparent,
            borderRadius: BorderRadius.circular(999),
            border: Border.all(
              color: selected ? AppColors.primary : Colors.white.withValues(alpha: 0.24),
            ),
          ),
          child: Text(
            label,
            style: TextStyle(
              fontSize: 12,
              fontWeight: selected ? FontWeight.w600 : FontWeight.w500,
              color: selected ? Colors.white : Colors.white70,
            ),
          ),
        ),
      ),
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
        customBorder: const CircleBorder(),
        child: Container(
          width: 34,
          height: 34,
          decoration: BoxDecoration(
            color: color,
            shape: BoxShape.circle,
            border: Border.all(
              color: selected ? Colors.white : Colors.white30,
              width: selected ? 2.5 : 1,
            ),
          ),
          child: selected ? Icon(Icons.check_rounded, size: 18, color: checkColor) : null,
        ),
      ),
    );
  }
}
