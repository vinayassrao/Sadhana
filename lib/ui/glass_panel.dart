import 'dart:ui' as ui;

import 'package:material_ui/material_ui.dart';

import 'themes.dart';

class GlassPanel extends StatelessWidget
{
  final ThemeSettings settings;
  final Widget child;
  final EdgeInsetsGeometry padding;
  final BorderRadius borderRadius;
  final double? blur;

  const GlassPanel(
  {
    super.key,
    required this.settings,
    required this.child,
    this.padding = const EdgeInsets.all(14),
    this.borderRadius = const BorderRadius.all(Radius.circular(22)),
    this.blur,
  });

  @override
  Widget build(BuildContext context)
  {
    final palette = settings.palette;
    final sigma = blur ?? settings.glassBlur.toDouble();
    final highlight = palette.isDark ? 0.12 : 0.70;
    final fill = palette.isDark ? 0.74 : 0.88;
    return ClipRRect(
      borderRadius: borderRadius,
      child: BackdropFilter(
        filter: ui.ImageFilter.blur(sigmaX: sigma, sigmaY: sigma),
        child: DecoratedBox(
          decoration: BoxDecoration(
            gradient: LinearGradient(
              begin: Alignment.topLeft,
              end: Alignment.bottomRight,
              colors: <Color>[
                Colors.white.withValues(alpha: highlight),
                palette.surface.withValues(alpha: fill),
              ],
            ),
            borderRadius: borderRadius,
            border: Border.all(
              color: palette.text.withValues(alpha: palette.isDark ? 0.16 : 0.12),
              width: 1,
            ),
            boxShadow: <BoxShadow>[
              BoxShadow(
                color: Colors.black.withValues(alpha: palette.isDark ? 0.22 : 0.08),
                blurRadius: 22,
                offset: const Offset(0, 10),
              ),
              BoxShadow(
                color: Colors.white.withValues(alpha: palette.isDark ? 0.08 : 0.60),
                blurRadius: 1,
                offset: const Offset(0, 1),
              ),
            ],
          ),
          child: Padding(padding: padding, child: child),
        ),
      ),
    );
  }
}
