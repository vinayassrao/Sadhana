import 'package:flutter/services.dart';
import 'package:intl/intl.dart';
import 'package:material_ui/material_ui.dart';

import '../schedule.dart';
import '../store.dart';
import 'glass_panel.dart';
import 'progress_ring.dart';
import 'themes.dart';

class WeekStrip extends StatelessWidget
{
  final DateTime selected;
  final DateTime today;
  final RoutineStore store;
  final ThemeSettings settings;
  final ValueChanged<DateTime> onSelectDate;

  const WeekStrip(
  {
    super.key,
    required this.selected,
    required this.today,
    required this.store,
    required this.settings,
    required this.onSelectDate,
  });

  @override
  Widget build(BuildContext context)
  {
    return GlassPanel(
      settings: settings,
      padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 8),
      borderRadius: BorderRadius.circular(22),
      child: Row(
        children: <Widget>[
          for (var index = 0; index < 7; index++)
            Expanded(
              child: _DayCell(
                day: DateTime(
                  selected.year,
                  selected.month,
                  selected.day - (selected.weekday % 7) + index,
                ),
                selected: selected,
                today: today,
                store: store,
                settings: settings,
                onSelectDate: onSelectDate,
              ),
            ),
        ],
      ),
    );
  }
}

class _DayCell extends StatelessWidget
{
  final DateTime day;
  final DateTime selected;
  final DateTime today;
  final RoutineStore store;
  final ThemeSettings settings;
  final ValueChanged<DateTime> onSelectDate;

  const _DayCell(
  {
    required this.day,
    required this.selected,
    required this.today,
    required this.store,
    required this.settings,
    required this.onSelectDate,
  });

  @override
  Widget build(BuildContext context)
  {
    final palette = settings.palette;
    final isSelected = day == selected;
    final isToday = day == today;
    final plan = store.planFor(day);
    final (doneCount, totalCount) = countProgress(
      plan,
      store.readDoneFor(day),
    );
    final progress = totalCount == 0 ? 0.0 : doneCount / totalCount;
    final percent = (progress * 100).round();
    final ringColor = percent == 100
        ? const Color(0xFF10B981)
        : palette.accent;

    return GestureDetector(
      onTap: ()
      {
        HapticFeedback.selectionClick();
        onSelectDate(day);
      },
      child: AnimatedScale(
        scale: isSelected ? 1.04 : 1,
        duration: const Duration(milliseconds: 220),
        curve: Curves.easeOutBack,
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 220),
          margin: const EdgeInsets.symmetric(horizontal: 1),
          padding: const EdgeInsets.symmetric(vertical: 5),
          decoration: BoxDecoration(
            color: isSelected
                ? palette.accent.withValues(alpha: 0.12)
                : Colors.transparent,
            borderRadius: BorderRadius.circular(17),
            border: Border.all(
              color: isSelected
                  ? palette.accent
                  : (isToday
                      ? palette.accent.withValues(alpha: 0.48)
                      : Colors.transparent),
            ),
            boxShadow: isSelected
                ? <BoxShadow>[
                    BoxShadow(
                      color: palette.accent.withValues(alpha: 0.22),
                      blurRadius: 12,
                    ),
                  ]
                : const <BoxShadow>[],
          ),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: <Widget>[
              Text(
                DateFormat('EEE').format(day).toUpperCase(),
                maxLines: 1,
                style: TextStyle(
                  color: isSelected ? palette.accent : palette.mutedText,
                  fontSize: 9,
                  fontWeight: FontWeight.w800,
                ),
              ),
              const SizedBox(height: 4),
              ProgressRing(
                progress: progress,
                size: 31,
                strokeWidth: 3,
                colors: <Color>[ringColor, palette.secondaryAccent],
                child: Text(
                  '${day.day}',
                  style: TextStyle(
                    color: palette.text,
                    fontSize: 10,
                    fontWeight: FontWeight.w800,
                  ),
                ),
              ),
              const SizedBox(height: 3),
              FittedBox(
                fit: BoxFit.scaleDown,
                child: Text(
                  '$percent%',
                  style: TextStyle(
                    color: percent == 100 ? ringColor : palette.mutedText,
                    fontSize: 9,
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
