import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';

import '../models.dart';
import '../schema.dart';

typedef ReminderTapCallback = void Function(String id, String title);

class TaskCard extends StatelessWidget
{
  final PlanItem item;
  final Set<String> done;
  final Map<String, String> reminders;
  final bool isExpanded;
  final CustomEntry? customEntry;
  final ValueChanged<String> onToggleDone;
  final ValueChanged<String> onToggleExpanded;
  final ReminderTapCallback onTapReminder;
  final ValueChanged<CustomEntry> onDeleteCustom;
  final ValueChanged<CustomEntry> onAddSubItem;
  final void Function(CustomEntry entry, SubTask sub) onDeleteSubItem;

  const TaskCard(
  {
    super.key,
    required this.item,
    required this.done,
    required this.reminders,
    required this.isExpanded,
    required this.customEntry,
    required this.onToggleDone,
    required this.onToggleExpanded,
    required this.onTapReminder,
    required this.onDeleteCustom,
    required this.onAddSubItem,
    required this.onDeleteSubItem,
  });

  static const Color _sageColor = Color(0xFF10B981);
  static const Color _goldColor = Color(0xFFCA8A04);

  @override
  Widget build(BuildContext context)
  {
    final cs = Theme.of(context).colorScheme;
    final subs = item.subs;
    final accent = item.sacred ? _goldColor : cs.primary;
    final custom = customEntry;

    if (subs == null)
    {
      return _buildSimpleCard(context, cs, accent, custom);
    }
    return _buildGroupCard(context, cs, accent, subs, custom);
  }

  Widget _buildSimpleCard(
    BuildContext context,
    ColorScheme cs,
    Color accent,
    CustomEntry? custom,
  )
  {
    final isDone = done.contains(item.id);
    final subtitleText = item.detail.isEmpty
        ? item.time
        : '${item.time} · ${item.detail}';
    final bgColor = isDone
        ? _sageColor.withValues(alpha: 0.08)
        : (item.sacred ? _goldColor.withValues(alpha: 0.05) : cs.surface);
    final borderColor = isDone
        ? _sageColor.withValues(alpha: 0.42)
        : (item.sacred ? accent.withValues(alpha: 0.55) : cs.outlineVariant);

    return AnimatedContainer(
      duration: const Duration(milliseconds: 220),
      curve: Curves.easeOutCubic,
      margin: const EdgeInsets.symmetric(vertical: 4),
      decoration: BoxDecoration(
        color: bgColor,
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: borderColor),
      ),
      child: Material(
        type: MaterialType.transparency,
        child: InkWell(
        borderRadius: BorderRadius.circular(14),
        onTap: ()
        {
          HapticFeedback.lightImpact();
          onToggleDone(item.id);
        },
        child: ListTile(
          leading: Checkbox(
            value: isDone,
            onChanged: (_)
            {
              HapticFeedback.lightImpact();
              onToggleDone(item.id);
            },
          ),
          title: AnimatedDefaultTextStyle(
            duration: const Duration(milliseconds: 200),
            style: (Theme.of(context).textTheme.bodyLarge ?? const TextStyle())
                .copyWith(
              decoration: isDone ? TextDecoration.lineThrough : null,
              color: isDone ? cs.onSurfaceVariant : cs.onSurface,
              fontWeight: FontWeight.w500,
            ),
            child: Text(item.title),
          ),
          subtitle: Text(subtitleText),
          trailing: Row(
            mainAxisSize: MainAxisSize.min,
            children: <Widget>[
              ReminderBadge(
                rawValue: reminders[item.id],
                onTap: () => onTapReminder(item.id, item.title),
              ),
              if (custom != null)
                IconButton(
                  icon: const Icon(Icons.delete_outline),
                  visualDensity: VisualDensity.compact,
                  onPressed: () => onDeleteCustom(custom),
                ),
            ],
          ),
        ),
      ),
      ),
    );
  }

  Widget _buildGroupCard(
    BuildContext context,
    ColorScheme cs,
    Color accent,
    List<SubTask> subs,
    CustomEntry? custom,
  )
  {
    final doneCount = subs.where((s) => done.contains(s.id)).length;
    final allDone = subs.isNotEmpty && doneCount == subs.length;
    final bgColor = allDone
        ? _sageColor.withValues(alpha: 0.08)
        : (item.sacred ? _goldColor.withValues(alpha: 0.05) : cs.surface);
    final borderColor = allDone
        ? _sageColor.withValues(alpha: 0.42)
        : (item.sacred ? accent.withValues(alpha: 0.55) : cs.outlineVariant);

    return AnimatedContainer(
      duration: const Duration(milliseconds: 220),
      curve: Curves.easeOutCubic,
      margin: const EdgeInsets.symmetric(vertical: 4),
      decoration: BoxDecoration(
        color: bgColor,
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: borderColor),
      ),
      child: Material(
        type: MaterialType.transparency,
        child: Column(
        children: <Widget>[
          InkWell(
            borderRadius: BorderRadius.circular(14),
            onTap: ()
            {
              HapticFeedback.selectionClick();
              onToggleExpanded(item.id);
            },
            child: ListTile(
              leading: AnimatedSwitcher(
                duration: const Duration(milliseconds: 220),
                transitionBuilder: (child, anim) =>
                    ScaleTransition(scale: anim, child: child),
                child: Icon(
                  allDone ? Icons.check_circle : Icons.list_alt,
                  key: ValueKey<bool>(allDone),
                  color: allDone ? _sageColor : accent,
                ),
              ),
              title: Text(
                item.title,
                style: const TextStyle(fontWeight: FontWeight.w600),
              ),
              subtitle: Text('${item.time} · $doneCount / ${subs.length}'),
              trailing: Row(
                mainAxisSize: MainAxisSize.min,
                children: <Widget>[
                  ReminderBadge(
                    rawValue: reminders[item.id],
                    onTap: () => onTapReminder(item.id, item.title),
                  ),
                  if (custom != null)
                    IconButton(
                      icon: const Icon(Icons.delete_outline),
                      visualDensity: VisualDensity.compact,
                      onPressed: () => onDeleteCustom(custom),
                    ),
                  AnimatedRotation(
                    turns: isExpanded ? 0.5 : 0.0,
                    duration: const Duration(milliseconds: 220),
                    curve: Curves.easeOutCubic,
                    child: const Icon(Icons.expand_more),
                  ),
                ],
              ),
            ),
          ),
          AnimatedSize(
            duration: const Duration(milliseconds: 240),
            curve: Curves.easeOutCubic,
            alignment: Alignment.topCenter,
            child: isExpanded
                ? Column(
                    children: <Widget>[
                      for (final sub in subs)
                        CheckboxListTile(
                          dense: true,
                          controlAffinity: ListTileControlAffinity.leading,
                          value: done.contains(sub.id),
                          title: AnimatedDefaultTextStyle(
                            duration: const Duration(milliseconds: 180),
                            style: (Theme.of(context).textTheme.bodyMedium ??
                                    const TextStyle())
                                .copyWith(
                              decoration: done.contains(sub.id)
                                  ? TextDecoration.lineThrough
                                  : null,
                              color: done.contains(sub.id)
                                  ? cs.onSurfaceVariant
                                  : cs.onSurface,
                            ),
                            child: Text(sub.title),
                          ),
                          secondary: Row(
                            mainAxisSize: MainAxisSize.min,
                            children: <Widget>[
                              ReminderBadge(
                                rawValue: reminders[sub.id],
                                onTap: () => onTapReminder(sub.id, sub.title),
                              ),
                              if (custom != null)
                                IconButton(
                                  icon: const Icon(Icons.close, size: 18),
                                  visualDensity: VisualDensity.compact,
                                  onPressed: () => onDeleteSubItem(custom, sub),
                                ),
                            ],
                          ),
                          onChanged: (_)
                          {
                            HapticFeedback.lightImpact();
                            onToggleDone(sub.id);
                          },
                        ),
                      if (custom != null)
                        Align(
                          alignment: Alignment.centerLeft,
                          child: TextButton.icon(
                            onPressed: () => onAddSubItem(custom),
                            icon: const Icon(Icons.add),
                            label: const Text('Add item'),
                          ),
                        ),
                    ],
                  )
                : const SizedBox.shrink(),
          ),
        ],
      ),
    ),
    );
  }
}

class ReminderBadge extends StatelessWidget
{
  final String? rawValue;
  final VoidCallback onTap;

  const ReminderBadge(
  {
    super.key,
    required this.rawValue,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context)
  {
    final setting = ReminderCodec.parse(rawValue);
    if (setting == null)
    {
      return IconButton(
        icon: const Icon(Icons.alarm_add_outlined, size: 20),
        tooltip: 'Set reminder',
        visualDensity: VisualDensity.compact,
        onPressed: onTap,
      );
    }

    final color = setting.enabled
        ? const Color(0xFFCA8A04)
        : Theme.of(context).colorScheme.outline;
    return InkWell(
      borderRadius: BorderRadius.circular(16),
      onTap: onTap,
      child: AnimatedContainer(
        duration: const Duration(milliseconds: 200),
        padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
        decoration: BoxDecoration(
          color: color.withValues(alpha: 0.12),
          borderRadius: BorderRadius.circular(16),
        ),
        child: Row(
          mainAxisSize: MainAxisSize.min,
          children: <Widget>[
            Icon(
              setting.enabled
                  ? Icons.notifications_active
                  : Icons.notifications_off_outlined,
              size: 15,
              color: color,
            ),
            const SizedBox(width: 4),
            Text(
              setting.time,
              style: TextStyle(
                fontSize: 12,
                fontWeight: FontWeight.w600,
                color: color,
              ),
            ),
          ],
        ),
      ),
    );
  }
}
