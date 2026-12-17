import 'dart:math' as math;

import 'package:material_ui/material_ui.dart';

class ProgressRing extends StatelessWidget
{
  final double progress;
  final double size;
  final double strokeWidth;
  final List<Color> colors;
  final Widget? child;

  const ProgressRing(
  {
    super.key,
    required this.progress,
    required this.size,
    required this.colors,
    this.strokeWidth = 4,
    this.child,
  });

  @override
  Widget build(BuildContext context)
  {
    return SizedBox(
      width: size,
      height: size,
      child: TweenAnimationBuilder<double>(
        tween: Tween<double>(begin: 0, end: progress.clamp(0, 1)),
        duration: const Duration(milliseconds: 520),
        curve: Curves.easeOutCubic,
        builder: (context, animatedProgress, _)
        {
          return CustomPaint(
            painter: _RingPainter(
              progress: animatedProgress,
              strokeWidth: strokeWidth,
              colors: colors,
              trackColor: colors.first.withValues(alpha: 0.18),
            ),
            child: Center(child: child),
          );
        },
      ),
    );
  }
}

class _RingPainter extends CustomPainter
{
  final double progress;
  final double strokeWidth;
  final List<Color> colors;
  final Color trackColor;

  const _RingPainter(
  {
    required this.progress,
    required this.strokeWidth,
    required this.colors,
    required this.trackColor,
  });

  @override
  void paint(Canvas canvas, Size size)
  {
    final center = Offset(size.width / 2, size.height / 2);
    final radius = math.min(size.width, size.height) / 2 - strokeWidth;
    final rect = Rect.fromCircle(center: center, radius: radius);
    final track = Paint()
      ..color = trackColor
      ..style = PaintingStyle.stroke
      ..strokeWidth = strokeWidth;
    canvas.drawCircle(center, radius, track);
    if (progress <= 0)
    {
      return;
    }

    final shader = SweepGradient(
      colors: colors,
      startAngle: -math.pi / 2,
      endAngle: math.pi * 1.5,
    ).createShader(rect);
    final ring = Paint()
      ..shader = shader
      ..style = PaintingStyle.stroke
      ..strokeWidth = strokeWidth
      ..strokeCap = StrokeCap.round
      ..isAntiAlias = true;
    canvas.drawArc(
      rect,
      -math.pi / 2,
      math.pi * 2 * progress.clamp(0, 1).toDouble(),
      false,
      ring,
    );
  }

  @override
  bool shouldRepaint(_RingPainter oldDelegate)
  {
    return oldDelegate.progress != progress ||
        oldDelegate.strokeWidth != strokeWidth ||
        oldDelegate.colors != colors ||
        oldDelegate.trackColor != trackColor;
  }
}
