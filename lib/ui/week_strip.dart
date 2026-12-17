import 'package:flutter/services.dart';
import 'package:intl/intl.dart';
import 'package:material_ui/material_ui.dart';

import '../schedule.dart';
import '../store.dart';

class WeekStrip extends StatelessWidget
{
  final DateTime selected;
  final DateTime today;
  final RoutineStore store;
  final ValueChanged<DateTime> onSelectDate;

  const WeekStrip(
  {
    super.key,
    required this.selected,
    required this.today,
    required this.store,
    required this.onSelectDate,
  });

  @override
  Widget build(BuildContext context)
  {
    return Row(
      children: <Widget>[
        for (var i = 0; i < 7; i++)
          Expanded(
            child: _DayCell(
              day: DateTime(
                selected.year,
                selected.month,
                selected.day - (selected.weekday - 1) + i,
              ),
              selected: selected,
              today: today,
              store: store,
              onSelectDate: onSelectDate,
            ),
          ),
      ],
    );
  }
}

class _DayCell extends StatelessWidget
{
  final DateTime day;
  final DateTime selected;
  final DateTime today;
  final RoutineStore store;
  final ValueChanged<DateTime> onSelectDate;

  const _DayCell(
  {
    required this.day,
    required this.selected,
    required this.today,
    required this.store,
    required this.onSelectDate,
  });

  @override
  Widget build(BuildContext context)
  {
    final cs = Theme.of(context).colorScheme;
    final isSelected = day == selected;
    final isToday = day == today;
    final (doneCount, totalCount) = countProgress(
      store.planFor(day),
      store.readDoneFor(day),
    );
    final complete = totalCount > 0 && doneCount == totalCount;

    return GestureDetector(
      onTap: ()
      {
        HapticFeedback.selectionClick();
        onSelectDate(day);
      },
      child: AnimatedContainer(
        duration: const Duration(milliseconds: 220),
        curve: Curves.easeOutCubic,
        margin: const EdgeInsets.symmetric(horizontal: 2),
        padding: EdgeInsets.symmetric(vertical: isSelected ? 10 : 8),
        decoration: BoxDecoration(
          color: isSelected ? cs.primaryContainer : cs.surface,
          border: Border.all(
            color: isToday
                ? cs.primary
                : (isSelected ? cs.primary.withValues(alpha: 0.45) : cs.outlineVariant),
            width: isToday ? 2 : 1,
          ),
          borderRadius: BorderRadius.circular(14),
          boxShadow: isSelected
              ? <BoxShadow>[
                  BoxShadow(
                    color: cs.primary.withValues(alpha: 0.16),
                    blurRadius: 8,
                    offset: const Offset(0, 3),
                  ),
                ]
              : const <BoxShadow>[],
        ),
        child: Column(
          children: <Widget>[
            Text(
              DateFormat('E').format(day),
              style: Theme.of(context).textTheme.labelSmall?.copyWith(
                    color: isSelected ? cs.onPrimaryContainer : cs.onSurfaceVariant,
                    fontWeight: isSelected ? FontWeight.w700 : FontWeight.w500,
                  ),
            ),
            const SizedBox(height: 2),
            Text(
              '${day.day}',
              style: TextStyle(
                fontWeight: FontWeight.bold,
                fontSize: 16,
                color: isSelected ? cs.onPrimaryContainer : cs.onSurface,
              ),
            ),
            const SizedBox(height: 4),
            AnimatedSwitcher(
              duration: const Duration(milliseconds: 250),
              transitionBuilder: (child, anim) =>
                  ScaleTransition(scale: anim, child: child),
              child: Icon(
                complete ? Icons.check_circle : Icons.circle_outlined,
                key: ValueKey<bool>(complete),
                size: 13,
                color: complete ? const Color(0xFF10B981) : cs.outline,
              ),
            ),
          ],
        ),
      ),
    );
  }
}
