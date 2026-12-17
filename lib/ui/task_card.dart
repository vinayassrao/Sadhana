import 'dart:math' as math;

import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';

import '../models.dart';
import '../schema.dart';
import 'glass_panel.dart';
import 'themes.dart';
import 'vector_icons.dart';

typedef ReminderTapCallback = void Function(String id, String title);

class TaskCard extends StatefulWidget
{
  final PlanItem item;
  final Set<String> done;
  final Map<String, String> reminders;
  final ThemeSettings settings;
  final Color accent;
  final bool isExpanded;
  final bool showConnector;
  final CustomEntry? customEntry;
  final ValueChanged<String> onToggleDone;
  final ValueChanged<PlanItem> onToggleItemDone;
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
    required this.settings,
    required this.accent,
    required this.isExpanded,
    required this.showConnector,
    required this.customEntry,
    required this.onToggleDone,
    required this.onToggleItemDone,
    required this.onToggleExpanded,
    required this.onTapReminder,
    required this.onDeleteCustom,
    required this.onAddSubItem,
    required this.onDeleteSubItem,
  });

  @override
  State<TaskCard> createState() => _TaskCardState();
}

class _TaskCardState extends State<TaskCard>
    with TickerProviderStateMixin
{
  late AnimationController _holdController;
  late AnimationController _sparkController;
  bool _isPressing = false;
  bool _holdTriggered = false;
  bool _showSpark = false;

  PlanItem get _item => widget.item;

  List<SubTask>? get _subs => _item.subs;

  bool get _isDone
  {
    final subs = _subs;
    if (subs == null)
    {
      return widget.done.contains(_item.id);
    }
    return subs.isNotEmpty && subs.every((sub) => widget.done.contains(sub.id));
  }

  double get _completion
  {
    final subs = _subs;
    if (subs == null)
    {
      return widget.done.contains(_item.id) ? 1 : 0;
    }
    if (subs.isEmpty)
    {
      return 0;
    }
    final completed = subs.where((sub) => widget.done.contains(sub.id)).length;
    return completed / subs.length;
  }

  double get _nodeHeight
  {
    final subs = _subs;
    if (subs != null)
    {
      return subs.length > 3 ? 62 : 56;
    }
    if (_item.id == 'workout' || _item.id == 'daytime')
    {
      return 62;
    }
    if (_item.custom)
    {
      return 54;
    }
    return 46;
  }

  @override
  void initState()
  {
    super.initState();
    _holdController = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 500),
    );
    _holdController.addListener(_refresh);
    _sparkController = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 420),
    );
    _sparkController.addStatusListener((status)
    {
      if (status == AnimationStatus.completed && mounted)
      {
        setState(() => _showSpark = false);
      }
    });
  }

  @override
  void dispose()
  {
    _holdController.dispose();
    _sparkController.dispose();
    super.dispose();
  }

  void _refresh()
  {
    if (mounted)
    {
      setState(() {});
    }
  }

  void _handlePointerDown(PointerDownEvent event)
  {
    if (!widget.item.sacred)
    {
      return;
    }
    _holdTriggered = false;
    _isPressing = true;
    _holdController.forward(from: 0);
  }

  void _handlePointerUp(PointerEvent event)
  {
    if (!widget.item.sacred)
    {
      return;
    }
    if (_holdController.value >= 1)
    {
      _holdTriggered = true;
      _showSpark = true;
      HapticFeedback.mediumImpact();
      widget.onToggleItemDone(_item);
      _sparkController.forward(from: 0);
    }
    _isPressing = false;
    _holdController.reverse();
  }

  void _handlePointerCancel(PointerCancelEvent event)
  {
    _isPressing = false;
    _holdController.reverse();
  }

  void _handleSwipe(DragEndDetails details)
  {
    final velocity = details.primaryVelocity ?? 0;
    if (velocity > 450)
    {
      HapticFeedback.selectionClick();
      widget.onToggleItemDone(_item);
    }
    else if (velocity < -450)
    {
      widget.onTapReminder(_item.id, _item.title);
    }
  }

  void _handleMainTap()
  {
    if (_holdTriggered)
    {
      _holdTriggered = false;
      return;
    }
    HapticFeedback.selectionClick();
    if (_subs == null)
    {
      widget.onToggleItemDone(_item);
    }
    else
    {
      widget.onToggleExpanded(_item.id);
    }
  }

  void _toggleSub(String id)
  {
    HapticFeedback.lightImpact();
    widget.onToggleDone(id);
  }

  Widget _buildRail()
  {
    final subs = _subs;
    final progress = _completion.clamp(0, 1).toDouble();
    return SizedBox(
      width: 44,
      child: Column(
        children: <Widget>[
          SizedBox(
            width: 44,
            height: _nodeHeight,
            child: Stack(
              alignment: Alignment.center,
              children: <Widget>[
                ClipRRect(
                  borderRadius: BorderRadius.circular(999),
                  child: Stack(
                    alignment: Alignment.bottomCenter,
                    children: <Widget>[
                      Positioned.fill(
                        child: ColoredBox(
                          color: widget.accent.withValues(alpha: 0.80),
                        ),
                      ),
                      Align(
                        alignment: Alignment.bottomCenter,
                        child: FractionallySizedBox(
                          widthFactor: 1,
                          heightFactor: progress,
                          child: ColoredBox(
                            color: widget.accent,
                          ),
                        ),
                      ),
                      if (_isPressing && widget.item.sacred)
                        Positioned.fill(
                          child: Align(
                            alignment: Alignment.bottomCenter,
                            child: FractionallySizedBox(
                              heightFactor: _holdController.value,
                              widthFactor: 1,
                              child: ColoredBox(
                                color: Colors.white.withValues(alpha: 0.30),
                              ),
                            ),
                          ),
                        ),
                    ],
                  ),
                ),
                SolidVectorIcon(
                  glyph: glyphForPlan(_item.id, _item.title),
                  color: Colors.white,
                  size: 23,
                ),
                if (_showSpark)
                  Positioned.fill(
                    child: IgnorePointer(
                      child: AnimatedBuilder(
                        animation: _sparkController,
                        builder: (context, child)
                        {
                          return CustomPaint(
                            painter: _SparkPainter(
                              progress: _sparkController.value,
                              color: widget.accent,
                            ),
                          );
                        },
                      ),
                    ),
                  ),
              ],
            ),
          ),
          if (widget.showConnector)
            Container(
              width: 2.5,
              height: 15,
              margin: const EdgeInsets.only(top: 2),
              decoration: BoxDecoration(
                color: widget.accent.withValues(alpha: 0.72),
                borderRadius: BorderRadius.circular(5),
              ),
            ),
          if (subs != null && widget.isExpanded)
            Container(
              width: 2.5,
              height: subs.length * 38.0,
              margin: const EdgeInsets.only(top: 3),
              decoration: BoxDecoration(
                color: widget.accent.withValues(alpha: 0.30),
                borderRadius: BorderRadius.circular(5),
              ),
            ),
        ],
      ),
    );
  }

  Widget _buildCheckRing(bool checked, {double size = 27})
  {
    return AnimatedContainer(
      duration: const Duration(milliseconds: 180),
      width: size,
      height: size,
      decoration: BoxDecoration(
        color: checked ? widget.accent : Colors.transparent,
        shape: BoxShape.circle,
        border: Border.all(
          color: widget.accent,
          width: checked ? 0 : 2,
        ),
        boxShadow: checked
            ? <BoxShadow>[
                BoxShadow(
                  color: widget.accent.withValues(alpha: 0.28),
                  blurRadius: 9,
                ),
              ]
            : const <BoxShadow>[],
      ),
      child: checked
          ? const Icon(Icons.check_rounded, color: Colors.white, size: 17)
          : null,
    );
  }

  Widget _buildReminder()
  {
    return ReminderBadge(
      rawValue: widget.reminders[_item.id],
      onTap: () => widget.onTapReminder(_item.id, _item.title),
      accent: widget.accent,
      muted: widget.settings.palette.mutedText,
    );
  }

  Widget _buildSimpleContent()
  {
    final palette = widget.settings.palette;
    final custom = widget.customEntry;
    final subtitle = _item.detail.isEmpty
        ? _item.time
        : '${_item.time} · ${_item.detail}';
    return GestureDetector(
      onTap: _handleMainTap,
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 13, vertical: 12),
        child: Row(
          children: <Widget>[
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: <Widget>[
                  Text(
                    _item.time.toUpperCase(),
                    style: TextStyle(
                      color: widget.accent,
                      fontSize: 9,
                      fontWeight: FontWeight.w900,
                      letterSpacing: 0.9,
                    ),
                  ),
                  const SizedBox(height: 3),
                  Text(
                    _item.title,
                    maxLines: 2,
                    overflow: TextOverflow.ellipsis,
                    style: TextStyle(
                      color: _isDone ? palette.mutedText : palette.text,
                      fontSize: 14,
                      fontWeight: FontWeight.w800,
                      decoration:
                          _isDone ? TextDecoration.lineThrough : null,
                    ),
                  ),
                  if (subtitle.isNotEmpty)
                    Padding(
                      padding: const EdgeInsets.only(top: 3),
                      child: Text(
                        subtitle,
                        maxLines: 2,
                        overflow: TextOverflow.ellipsis,
                        style: TextStyle(
                          color: palette.mutedText,
                          fontSize: 10,
                          fontWeight: FontWeight.w500,
                        ),
                      ),
                    ),
                ],
              ),
            ),
            const SizedBox(width: 6),
            _buildReminder(),
            const SizedBox(width: 5),
            _buildCheckRing(_isDone),
            if (custom != null)
              IconButton(
                onPressed: () => widget.onDeleteCustom(custom),
                visualDensity: VisualDensity.compact,
                color: palette.mutedText,
                icon: const Icon(Icons.delete_outline_rounded, size: 19),
              ),
          ],
        ),
      ),
    );
  }

  Widget _buildGroupContent()
  {
    final palette = widget.settings.palette;
    final subs = _subs ?? const <SubTask>[];
    final doneCount = subs.where((sub) => widget.done.contains(sub.id)).length;
    final custom = widget.customEntry;
    return Column(
      children: <Widget>[
        Padding(
          padding: const EdgeInsets.fromLTRB(13, 11, 9, 10),
          child: Row(
            children: <Widget>[
              Expanded(
                child: GestureDetector(
                  onTap: _handleMainTap,
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: <Widget>[
                      Text(
                        _item.time.toUpperCase(),
                        style: TextStyle(
                          color: widget.accent,
                          fontSize: 9,
                          fontWeight: FontWeight.w900,
                          letterSpacing: 0.9,
                        ),
                      ),
                      const SizedBox(height: 3),
                      Text(
                        _item.title,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: TextStyle(
                          color: _isDone ? palette.mutedText : palette.text,
                          fontSize: 14,
                          fontWeight: FontWeight.w800,
                        ),
                      ),
                      const SizedBox(height: 3),
                      Text(
                        '$doneCount / ${subs.length} complete',
                        style: TextStyle(
                          color: palette.mutedText,
                          fontSize: 10,
                          fontWeight: FontWeight.w600,
                        ),
                      ),
                    ],
                  ),
                ),
              ),
              _buildReminder(),
              const SizedBox(width: 6),
              InkWell(
                onTap: () => widget.onToggleItemDone(_item),
                customBorder: const CircleBorder(),
                child: _buildCheckRing(_isDone),
              ),
              IconButton(
                onPressed: () => widget.onToggleExpanded(_item.id),
                visualDensity: VisualDensity.compact,
                color: palette.mutedText,
                icon: AnimatedRotation(
                  turns: widget.isExpanded ? 0.5 : 0,
                  duration: const Duration(milliseconds: 220),
                  child: const Icon(Icons.expand_more_rounded),
                ),
              ),
            ],
          ),
        ),
        AnimatedSize(
          duration: const Duration(milliseconds: 260),
          curve: Curves.easeOutCubic,
          alignment: Alignment.topCenter,
          child: widget.isExpanded
              ? Column(
                  children: <Widget>[
                    for (final sub in subs)
                      _buildSubRow(sub, custom, palette),
                    if (custom != null)
                      Align(
                        alignment: Alignment.centerLeft,
                        child: TextButton.icon(
                          onPressed: () => widget.onAddSubItem(custom),
                          icon: const Icon(Icons.add_rounded, size: 17),
                          label: const Text('Add item'),
                        ),
                      ),
                  ],
                )
              : const SizedBox.shrink(),
        ),
      ],
    );
  }

  Widget _buildSubRow(SubTask sub, CustomEntry? custom, ThemePalette palette)
  {
    final checked = widget.done.contains(sub.id);
    return InkWell(
      onTap: () => _toggleSub(sub.id),
      child: Padding(
        padding: const EdgeInsets.fromLTRB(17, 7, 11, 7),
        child: Row(
          children: <Widget>[
            _buildCheckRing(checked, size: 21),
            const SizedBox(width: 9),
            Expanded(
              child: Text(
                sub.title,
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                style: TextStyle(
                  color: checked ? palette.mutedText : palette.text,
                  fontSize: 12,
                  fontWeight: FontWeight.w600,
                  decoration: checked ? TextDecoration.lineThrough : null,
                ),
              ),
            ),
            ReminderBadge(
              rawValue: widget.reminders[sub.id],
              onTap: () => widget.onTapReminder(sub.id, sub.title),
              accent: widget.accent,
              muted: palette.mutedText,
            ),
            if (custom != null)
              IconButton(
                onPressed: () => widget.onDeleteSubItem(custom, sub),
                visualDensity: VisualDensity.compact,
                icon: const Icon(Icons.close_rounded, size: 17),
              ),
          ],
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context)
  {
    final isGroup = _subs != null;
    return Padding(
      padding: EdgeInsets.only(bottom: widget.showConnector ? 0 : 8),
      child: Listener(
        onPointerDown: _handlePointerDown,
        onPointerUp: _handlePointerUp,
        onPointerCancel: _handlePointerCancel,
        child: GestureDetector(
          onHorizontalDragEnd: _handleSwipe,
          child: Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: <Widget>[
              GestureDetector(
                onTap: _handleMainTap,
                child: _buildRail(),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: AnimatedScale(
                  scale: _isPressing ? 0.988 : 1,
                  duration: const Duration(milliseconds: 130),
                  curve: Curves.easeOut,
                  child: GlassPanel(
                    settings: widget.settings,
                    padding: EdgeInsets.zero,
                    borderRadius: BorderRadius.circular(19),
                    child: Stack(
                      children: <Widget>[
                        if (_isPressing &&
                            widget.item.sacred &&
                            _holdController.value > 0)
                          Positioned.fill(
                            child: Align(
                              alignment: Alignment.centerLeft,
                              child: FractionallySizedBox(
                                widthFactor: _holdController.value,
                                child: DecoratedBox(
                                  decoration: BoxDecoration(
                                    color: widget.accent.withValues(alpha: 0.18),
                                    borderRadius: BorderRadius.circular(19),
                                  ),
                                ),
                              ),
                            ),
                          ),
                        AnimatedContainer(
                          duration: const Duration(milliseconds: 220),
                          decoration: BoxDecoration(
                            borderRadius: BorderRadius.circular(19),
                            border: Border.all(
                              color: _isDone
                                  ? widget.accent.withValues(alpha: 0.76)
                                  : widget.accent.withValues(alpha: 0.22),
                            ),
                          ),
                          child: isGroup
                              ? _buildGroupContent()
                              : _buildSimpleContent(),
                        ),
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
}

class ReminderBadge extends StatelessWidget
{
  final String? rawValue;
  final VoidCallback onTap;
  final Color accent;
  final Color muted;

  const ReminderBadge(
  {
    super.key,
    required this.rawValue,
    required this.onTap,
    required this.accent,
    required this.muted,
  });

  @override
  Widget build(BuildContext context)
  {
    final setting = ReminderCodec.parse(rawValue);
    final color = setting == null
        ? muted
        : (setting.enabled ? accent : muted);
    return InkWell(
      borderRadius: BorderRadius.circular(14),
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 7, vertical: 5),
        decoration: BoxDecoration(
          color: color.withValues(alpha: 0.11),
          borderRadius: BorderRadius.circular(14),
        ),
        child: Row(
          mainAxisSize: MainAxisSize.min,
          children: <Widget>[
            Icon(
              setting == null
                  ? Icons.alarm_add_rounded
                  : (setting.enabled
                      ? Icons.notifications_active_rounded
                      : Icons.notifications_off_rounded),
              size: 15,
              color: color,
            ),
            if (setting != null) ...<Widget>[
              const SizedBox(width: 4),
              Text(
                setting.time,
                style: TextStyle(
                  color: color,
                  fontSize: 10,
                  fontWeight: FontWeight.w800,
                ),
              ),
            ],
          ],
        ),
      ),
    );
  }
}

class _SparkPainter extends CustomPainter
{
  final double progress;
  final Color color;

  const _SparkPainter({required this.progress, required this.color});

  @override
  void paint(Canvas canvas, Size size)
  {
    final paint = Paint()
      ..color = color.withValues(
        alpha: (1 - progress).clamp(0, 1).toDouble(),
      )
      ..strokeWidth = 2
      ..strokeCap = StrokeCap.round;
    final center = Offset(size.width / 2, size.height / 2);
    for (var index = 0; index < 8; index++)
    {
      final angle = index * 3.141592653589793 / 4;
      final inner = 15 + progress * 8;
      final outer = inner + (1 - progress) * 11;
      canvas.drawLine(
        center + Offset(mathCos(angle) * inner, mathSin(angle) * inner),
        center + Offset(mathCos(angle) * outer, mathSin(angle) * outer),
        paint,
      );
    }
  }

  double mathCos(double angle)
  {
    return math.cos(angle);
  }

  double mathSin(double angle)
  {
    return math.sin(angle);
  }

  @override
  bool shouldRepaint(_SparkPainter oldDelegate)
  {
    return oldDelegate.progress != progress || oldDelegate.color != color;
  }
}
