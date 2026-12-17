import 'package:material_ui/material_ui.dart';

enum SadhanaGlyph
{
  lotus,
  diya,
  runner,
  temple,
  laptop,
  gamepad,
  dumbbell,
  book,
  trophy,
  terminal,
  journal,
  moon,
  flame,
}

SadhanaGlyph glyphForPlan(String id, String title)
{
  switch (id)
  {
    case 'sandhya':
      return SadhanaGlyph.lotus;
    case 'slokas_am':
    case 'slokas_pm':
    case 'special_sloka':
      return SadhanaGlyph.diya;
    case 'jog':
      return SadhanaGlyph.runner;
    case 'temple':
      return SadhanaGlyph.temple;
    case 'daytime':
      return title == 'Job' ? SadhanaGlyph.laptop : SadhanaGlyph.gamepad;
    case 'workout':
      return SadhanaGlyph.dumbbell;
    case 'udemy':
      return SadhanaGlyph.book;
    case 'contest':
      return SadhanaGlyph.trophy;
    case 'coding':
      return SadhanaGlyph.terminal;
    case 'journal':
      return SadhanaGlyph.journal;
    default:
      return SadhanaGlyph.journal;
  }
}

class SolidVectorIcon extends StatelessWidget
{
  final SadhanaGlyph glyph;
  final Color color;
  final double size;

  const SolidVectorIcon(
  {
    super.key,
    required this.glyph,
    required this.color,
    this.size = 24,
  });

  @override
  Widget build(BuildContext context)
  {
    return CustomPaint(
      size: Size.square(size),
      painter: _SolidVectorPainter(glyph, color),
    );
  }
}

class VectorIconDisc extends StatelessWidget
{
  final SadhanaGlyph glyph;
  final bool selected;
  final Color accent;
  final Color surface;

  const VectorIconDisc(
  {
    super.key,
    required this.glyph,
    required this.selected,
    required this.accent,
    required this.surface,
  });

  @override
  Widget build(BuildContext context)
  {
    return AnimatedContainer(
      duration: const Duration(milliseconds: 220),
      width: 48,
      height: 48,
      decoration: BoxDecoration(
        color: selected ? accent : surface,
        shape: BoxShape.circle,
        border: Border.all(
          color: accent.withValues(alpha: selected ? 0.95 : 0.38),
          width: selected ? 2 : 1,
        ),
        boxShadow: selected
            ? <BoxShadow>[
                BoxShadow(
                  color: accent.withValues(alpha: 0.35),
                  blurRadius: 14,
                  spreadRadius: 1,
                ),
              ]
            : const <BoxShadow>[],
      ),
      child: Center(
        child: SolidVectorIcon(
          glyph: glyph,
          color: selected ? Colors.white : accent,
          size: 23,
        ),
      ),
    );
  }
}

class _SolidVectorPainter extends CustomPainter
{
  final SadhanaGlyph glyph;
  final Color color;

  const _SolidVectorPainter(this.glyph, this.color);

  @override
  void paint(Canvas canvas, Size size)
  {
    canvas.save();
    canvas.scale(size.width / 100, size.height / 100);
    final fill = Paint()
      ..color = color
      ..style = PaintingStyle.fill
      ..isAntiAlias = true;
    final stroke = Paint()
      ..color = color
      ..style = PaintingStyle.stroke
      ..strokeWidth = 12
      ..strokeCap = StrokeCap.round
      ..strokeJoin = StrokeJoin.round
      ..isAntiAlias = true;

    switch (glyph)
    {
      case SadhanaGlyph.lotus:
        _drawLotus(canvas, fill);
      case SadhanaGlyph.diya:
        _drawDiya(canvas, fill);
      case SadhanaGlyph.runner:
        _drawRunner(canvas, fill, stroke);
      case SadhanaGlyph.temple:
        _drawTemple(canvas, fill);
      case SadhanaGlyph.laptop:
        _drawLaptop(canvas, fill);
      case SadhanaGlyph.gamepad:
        _drawGamepad(canvas, fill);
      case SadhanaGlyph.dumbbell:
        _drawDumbbell(canvas, fill);
      case SadhanaGlyph.book:
        _drawBook(canvas, fill);
      case SadhanaGlyph.trophy:
        _drawTrophy(canvas, fill, stroke);
      case SadhanaGlyph.terminal:
        _drawTerminal(canvas, fill);
      case SadhanaGlyph.journal:
        _drawJournal(canvas, fill);
      case SadhanaGlyph.moon:
        _drawMoon(canvas, fill);
      case SadhanaGlyph.flame:
        _drawFlame(canvas, fill);
    }
    canvas.restore();
  }

  void _drawLotus(Canvas canvas, Paint paint)
  {
    canvas.drawOval(const Rect.fromLTRB(8, 61, 43, 82), paint);
    canvas.drawOval(const Rect.fromLTRB(32, 54, 68, 80), paint);
    canvas.drawOval(const Rect.fromLTRB(57, 61, 92, 82), paint);
    canvas.drawCircle(const Offset(50, 25), 11, paint);
    final body = Path()
      ..moveTo(41, 39)
      ..quadraticBezierTo(50, 32, 59, 39)
      ..lineTo(69, 61)
      ..lineTo(58, 68)
      ..lineTo(50, 55)
      ..lineTo(42, 68)
      ..lineTo(31, 61)
      ..close();
    canvas.drawPath(body, paint);
    canvas.drawOval(const Rect.fromLTRB(16, 77, 84, 89), paint);
  }

  void _drawDiya(Canvas canvas, Paint paint)
  {
    final flame = Path()
      ..moveTo(50, 9)
      ..cubicTo(62, 24, 67, 33, 50, 46)
      ..cubicTo(37, 37, 39, 26, 50, 9)
      ..close();
    canvas.drawPath(flame, paint);
    final bowl = Path()
      ..moveTo(15, 56)
      ..quadraticBezierTo(50, 87, 85, 56)
      ..lineTo(78, 71)
      ..quadraticBezierTo(50, 90, 22, 71)
      ..close();
    canvas.drawPath(bowl, paint);
    canvas.drawRRect(
      RRect.fromRectAndRadius(
        const Rect.fromLTRB(29, 82, 71, 91),
        const Radius.circular(5),
      ),
      paint,
    );
  }

  void _drawRunner(Canvas canvas, Paint fill, Paint stroke)
  {
    canvas.drawCircle(const Offset(66, 20), 10, fill);
    canvas.drawLine(const Offset(57, 37), const Offset(43, 54), stroke);
    canvas.drawLine(const Offset(50, 45), const Offset(71, 48), stroke);
    canvas.drawLine(const Offset(48, 52), const Offset(31, 72), stroke);
    canvas.drawLine(const Offset(48, 52), const Offset(68, 70), stroke);
    canvas.drawLine(const Offset(52, 39), const Offset(29, 34), stroke);
    canvas.drawLine(const Offset(59, 39), const Offset(78, 31), stroke);
    canvas.drawLine(const Offset(26, 78), const Offset(13, 78), stroke);
    canvas.drawLine(const Offset(72, 76), const Offset(87, 80), stroke);
  }

  void _drawTemple(Canvas canvas, Paint paint)
  {
    final tower = Path()
      ..moveTo(50, 7)
      ..lineTo(61, 23)
      ..lineTo(57, 23)
      ..lineTo(69, 40)
      ..lineTo(63, 40)
      ..lineTo(77, 57)
      ..lineTo(23, 57)
      ..lineTo(37, 40)
      ..lineTo(31, 40)
      ..lineTo(43, 23)
      ..lineTo(39, 23)
      ..close();
    canvas.drawPath(tower, paint);
    canvas.drawRect(const Rect.fromLTRB(17, 58, 83, 68), paint);
    canvas.drawRect(const Rect.fromLTRB(24, 70, 76, 80), paint);
    canvas.drawRect(const Rect.fromLTRB(12, 82, 88, 91), paint);
    final door = Paint()
      ..color = Colors.black.withValues(alpha: 0.32)
      ..style = PaintingStyle.fill;
    canvas.drawRRect(
      RRect.fromRectAndRadius(
        const Rect.fromLTRB(43, 70, 57, 91),
        const Radius.circular(7),
      ),
      door,
    );
  }

  void _drawLaptop(Canvas canvas, Paint paint)
  {
    canvas.drawRRect(
      RRect.fromRectAndRadius(
        const Rect.fromLTRB(18, 13, 82, 67),
        const Radius.circular(8),
      ),
      paint,
    );
    final screen = Paint()
      ..color = Colors.black.withValues(alpha: 0.38)
      ..style = PaintingStyle.fill;
    canvas.drawRRect(
      RRect.fromRectAndRadius(
        const Rect.fromLTRB(25, 20, 75, 59),
        const Radius.circular(3),
      ),
      screen,
    );
    final code = Path()
      ..moveTo(45, 30)
      ..lineTo(36, 39)
      ..lineTo(45, 48)
      ..moveTo(55, 30)
      ..lineTo(64, 39)
      ..lineTo(55, 48);
    final codePaint = Paint()
      ..color = Colors.white
      ..style = PaintingStyle.stroke
      ..strokeWidth = 5
      ..strokeCap = StrokeCap.round
      ..strokeJoin = StrokeJoin.round;
    canvas.drawPath(code, codePaint);
    final base = Path()
      ..moveTo(10, 72)
      ..lineTo(90, 72)
      ..lineTo(82, 84)
      ..lineTo(18, 84)
      ..close();
    canvas.drawPath(base, paint);
  }

  void _drawGamepad(Canvas canvas, Paint paint)
  {
    final body = Path()
      ..moveTo(26, 30)
      ..quadraticBezierTo(18, 30, 15, 43)
      ..lineTo(8, 73)
      ..quadraticBezierTo(7, 86, 20, 86)
      ..lineTo(38, 70)
      ..lineTo(62, 70)
      ..lineTo(80, 86)
      ..quadraticBezierTo(93, 86, 92, 73)
      ..lineTo(85, 43)
      ..quadraticBezierTo(82, 30, 74, 30)
      ..close();
    canvas.drawPath(body, paint);
    final detail = Paint()
      ..color = Colors.black.withValues(alpha: 0.38)
      ..style = PaintingStyle.fill;
    canvas.drawRect(const Rect.fromLTRB(25, 45, 32, 66), detail);
    canvas.drawRect(const Rect.fromLTRB(18, 52, 39, 59), detail);
    canvas.drawCircle(const Offset(68, 49), 5, detail);
    canvas.drawCircle(const Offset(78, 62), 5, detail);
  }

  void _drawDumbbell(Canvas canvas, Paint paint)
  {
    canvas.drawRRect(
      RRect.fromRectAndRadius(
        const Rect.fromLTRB(34, 43, 66, 57),
        const Radius.circular(7),
      ),
      paint,
    );
    canvas.drawRRect(
      RRect.fromRectAndRadius(
        const Rect.fromLTRB(14, 29, 32, 71),
        const Radius.circular(7),
      ),
      paint,
    );
    canvas.drawRRect(
      RRect.fromRectAndRadius(
        const Rect.fromLTRB(68, 29, 86, 71),
        const Radius.circular(7),
      ),
      paint,
    );
  }

  void _drawBook(Canvas canvas, Paint paint)
  {
    final left = Path()
      ..moveTo(12, 20)
      ..quadraticBezierTo(33, 17, 48, 29)
      ..lineTo(48, 82)
      ..quadraticBezierTo(31, 70, 12, 75)
      ..close();
    final right = Path()
      ..moveTo(52, 29)
      ..quadraticBezierTo(69, 17, 88, 20)
      ..lineTo(88, 75)
      ..quadraticBezierTo(68, 70, 52, 82)
      ..close();
    canvas.drawPath(left, paint);
    canvas.drawPath(right, paint);
    final spine = Paint()
      ..color = Colors.black.withValues(alpha: 0.28)
      ..strokeWidth = 4;
    canvas.drawLine(const Offset(50, 29), const Offset(50, 82), spine);
  }

  void _drawTrophy(Canvas canvas, Paint paint, Paint stroke)
  {
    final cup = Path()
      ..moveTo(25, 13)
      ..lineTo(75, 13)
      ..lineTo(71, 48)
      ..quadraticBezierTo(68, 63, 50, 66)
      ..quadraticBezierTo(32, 63, 29, 48)
      ..close();
    canvas.drawPath(cup, paint);
    canvas.drawArc(
      const Rect.fromLTRB(8, 17, 35, 54),
      1.57,
      3.14,
      false,
      stroke,
    );
    canvas.drawArc(
      const Rect.fromLTRB(65, 17, 92, 54),
      4.71,
      3.14,
      false,
      stroke,
    );
    canvas.drawRect(const Rect.fromLTRB(43, 65, 57, 78), paint);
    canvas.drawRRect(
      RRect.fromRectAndRadius(
        const Rect.fromLTRB(31, 78, 69, 88),
        const Radius.circular(4),
      ),
      paint,
    );
  }

  void _drawTerminal(Canvas canvas, Paint paint)
  {
    canvas.drawRRect(
      RRect.fromRectAndRadius(
        const Rect.fromLTRB(10, 17, 90, 83),
        const Radius.circular(12),
      ),
      paint,
    );
    final detail = Paint()
      ..color = Colors.black.withValues(alpha: 0.38)
      ..style = PaintingStyle.fill;
    canvas.drawRRect(
      RRect.fromRectAndRadius(
        const Rect.fromLTRB(18, 25, 82, 75),
        const Radius.circular(6),
      ),
      detail,
    );
    final chevron = Path()
      ..moveTo(34, 38)
      ..lineTo(44, 49)
      ..lineTo(34, 60)
      ..lineTo(40, 65)
      ..lineTo(54, 49)
      ..lineTo(40, 33)
      ..close();
    final codePaint = Paint()
      ..color = Colors.white
      ..style = PaintingStyle.fill;
    canvas.drawPath(chevron, codePaint);
    canvas.drawRRect(
      RRect.fromRectAndRadius(
        const Rect.fromLTRB(56, 57, 68, 63),
        const Radius.circular(2),
      ),
      codePaint,
    );
  }

  void _drawJournal(Canvas canvas, Paint paint)
  {
    canvas.drawRRect(
      RRect.fromRectAndRadius(
        const Rect.fromLTRB(20, 10, 83, 90),
        const Radius.circular(8),
      ),
      paint,
    );
    canvas.drawRect(const Rect.fromLTRB(29, 10, 36, 90), paint);
    final line = Paint()
      ..color = Colors.black.withValues(alpha: 0.32)
      ..strokeWidth = 4
      ..strokeCap = StrokeCap.round;
    canvas.drawLine(const Offset(47, 35), const Offset(70, 35), line);
    canvas.drawLine(const Offset(47, 49), const Offset(70, 49), line);
    canvas.drawLine(const Offset(47, 63), const Offset(66, 63), line);
  }

  void _drawMoon(Canvas canvas, Paint paint)
  {
    final crescent = Path()
      ..moveTo(63, 13)
      ..cubicTo(30, 17, 23, 63, 49, 79)
      ..cubicTo(63, 87, 80, 80, 88, 68)
      ..cubicTo(57, 75, 39, 41, 63, 13)
      ..close();
    canvas.drawPath(crescent, paint);
    canvas.drawCircle(const Offset(72, 25), 4, paint);
  }

  void _drawFlame(Canvas canvas, Paint paint)
  {
    final flame = Path()
      ..moveTo(51, 8)
      ..cubicTo(58, 26, 43, 31, 61, 43)
      ..cubicTo(77, 54, 73, 78, 54, 88)
      ..cubicTo(58, 70, 43, 67, 43, 56)
      ..cubicTo(27, 68, 33, 83, 39, 91)
      ..cubicTo(17, 84, 15, 59, 30, 43)
      ..cubicTo(42, 31, 47, 22, 51, 8)
      ..close();
    canvas.drawPath(flame, paint);
  }

  @override
  bool shouldRepaint(_SolidVectorPainter oldDelegate)
  {
    return oldDelegate.glyph != glyph || oldDelegate.color != color;
  }
}
