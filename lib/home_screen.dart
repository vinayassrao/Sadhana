import 'dart:io';
import 'dart:math' as math;
import 'dart:ui' as ui;

import 'package:flutter/services.dart';
import 'package:intl/intl.dart';
import 'package:material_ui/material_ui.dart';

import 'adapters.dart';
import 'models.dart';
import 'schedule.dart';
import 'schema.dart';
import 'store.dart';
import 'ui/glass_panel.dart';
import 'ui/dialogs.dart';
import 'ui/progress_ring.dart';
import 'ui/task_card.dart';
import 'ui/theme_studio.dart';
import 'ui/themes.dart';
import 'ui/vector_icons.dart';
import 'ui/week_strip.dart';

class HomeScreen extends StatefulWidget
{
  final RoutineStore store;

  const HomeScreen({super.key, required this.store});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen>
    with TickerProviderStateMixin, WidgetsBindingObserver
{
  late DateTime _selected;
  late DateTime _lastToday;
  late AnimationController _ambientController;
  late AnimationController _confettiController;
  bool _followToday = true;
  bool _showAll = false;
  Future<void>? _pendingIo;
  String? _celebratedKey;

  RoutineStore get _store => widget.store;

  static DateTime _dateOnly(DateTime date)
  {
    return DateTime(date.year, date.month, date.day);
  }

  DateTime _currentDay()
  {
    return _dateOnly(_store.clock());
  }

  @override
  void initState()
  {
    super.initState();
    _selected = _currentDay();
    _lastToday = _selected;
    _ambientController = AnimationController(
      vsync: this,
      duration: const Duration(seconds: 18),
    )..repeat(reverse: true);
    _confettiController = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 1250),
    );
    WidgetsBinding.instance.addObserver(this);
    _pendingIo = _store.save();
  }

  @override
  void dispose()
  {
    WidgetsBinding.instance.removeObserver(this);
    _ambientController.dispose();
    _confettiController.dispose();
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state)
  {
    if (state == AppLifecycleState.resumed)
    {
      _reloadFromStorage();
    }
  }

  Future<void> _reloadFromStorage() async
  {
    final inflight = _pendingIo;
    if (inflight != null)
    {
      await inflight;
    }
    await _store.load();
    final today = _currentDay();
    final dayRolledOver = today != _lastToday;
    if (dayRolledOver)
    {
      if (_followToday)
      {
        _selected = today;
      }
      await _store.refreshPlanCacheAndWidget();
      _lastToday = today;
    }
    if (mounted)
    {
      setState(() {});
    }
  }

  Future<void> _commit(VoidCallback change) async
  {
    if (!mounted)
    {
      return;
    }
    setState(change);
    final next = (_pendingIo ?? Future<void>.value()).then((_) => _store.save());
    _pendingIo = next;
    await next;
    _checkForCompletion();
  }

  void _checkForCompletion()
  {
    final plan = _store.planFor(_selected);
    final (doneCount, totalCount) = countProgress(
      plan,
      _store.readDoneFor(_selected),
    );
    final key = formatDateKey(_selected);
    if (totalCount > 0 && doneCount == totalCount)
    {
      if (_celebratedKey != key)
      {
        _celebratedKey = key;
        _confettiController.forward(from: 0);
      }
    }
    else
    {
      _celebratedKey = null;
    }
  }

  void _pickDate(DateTime date)
  {
    setState(()
    {
      _selected = _dateOnly(date);
      _followToday = _selected == _currentDay();
      _celebratedKey = null;
    });
  }

  Future<void> _openCalendar() async
  {
    final picked = await showDatePicker(
      context: context,
      initialDate: _selected,
      firstDate: DateTime(2024),
      lastDate: DateTime(2100),
    );
    if (!mounted || picked == null)
    {
      return;
    }
    _pickDate(picked);
  }

  Future<void> _openThemeStudio() async
  {
    await showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.transparent,
      builder: (context)
      {
        return ThemeStudioSheet(
          store: _store,
          photoGateway: const MethodChannelThemePhotoAdapter(),
        );
      },
    );
  }

  void _toggleDone(String id)
  {
    final set = _store.doneFor(_selected);
    _commit(()
    {
      if (set.contains(id))
      {
        set.remove(id);
      }
      else
      {
        set.add(id);
      }
    });
  }

  void _toggleItemDone(PlanItem item)
  {
    final subs = item.subs;
    final ids = subs == null
        ? <String>[item.id]
        : subs.map((sub) => sub.id).toList();
    if (ids.isEmpty)
    {
      return;
    }
    final set = _store.doneFor(_selected);
    final allDone = ids.every(set.contains);
    _commit(()
    {
      if (allDone)
      {
        set.removeAll(ids);
      }
      else
      {
        set.addAll(ids);
      }
    });
  }

  String _expandedKey(String id)
  {
    return '${formatDateKey(_selected)}|$id';
  }

  void _toggleExpanded(String id)
  {
    final key = _expandedKey(id);
    _commit(()
    {
      if (_store.expanded.contains(key))
      {
        _store.expanded.remove(key);
      }
      else
      {
        _store.expanded.add(key);
      }
    });
  }

  Future<void> _addCustom() async
  {
    final spec = await showDialog<NewCustomSpec>(
      context: context,
      builder: (_) => const AddCustomDialog(),
    );
    if (!mounted || spec == null)
    {
      return;
    }
    final id = 'c_${_store.clock().microsecondsSinceEpoch}';
    await _commit(()
    {
      _store.customFor(_selected).add(
        CustomEntry(id: id, title: spec.title, isList: spec.isList),
      );
      if (spec.isList)
      {
        _store.expanded.add(_expandedKey(id));
      }
    });
  }

  Future<void> _addSubItem(CustomEntry entry) async
  {
    final itemTitle = await showDialog<String>(
      context: context,
      builder: (_) => AddSubItemDialog(listTitle: entry.title),
    );
    if (!mounted || itemTitle == null)
    {
      return;
    }
    final subId = '${entry.id}_${_store.clock().microsecondsSinceEpoch}';
    await _commit(()
    {
      entry.subs.add(SubTask(subId, itemTitle));
    });
  }

  void _deleteCustom(CustomEntry entry)
  {
    final done = _store.doneFor(_selected);
    final reminders = _store.remindersFor(_selected);
    _commit(()
    {
      _store.customFor(_selected).remove(entry);
      done.remove(entry.id);
      reminders.remove(entry.id);
      _store.expanded.remove(_expandedKey(entry.id));
      for (final sub in entry.subs)
      {
        done.remove(sub.id);
        reminders.remove(sub.id);
      }
    });
  }

  void _deleteSubItem(CustomEntry entry, SubTask sub)
  {
    _commit(()
    {
      entry.subs.remove(sub);
      _store.doneFor(_selected).remove(sub.id);
      _store.remindersFor(_selected).remove(sub.id);
    });
  }

  Future<void> _pickReminderTime(String id, {String? initial}) async
  {
    await _store.alarmGateway.requestNotificationPermission();
    if (!mounted)
    {
      return;
    }
    var initialTime = TimeOfDay.fromDateTime(_store.clock());
    if (initial != null && ReminderCodec.isValidTime(initial))
    {
      final hour = int.tryParse(initial.substring(0, 2));
      final minute = int.tryParse(initial.substring(3, 5));
      if (hour != null && minute != null)
      {
        initialTime = TimeOfDay(hour: hour, minute: minute);
      }
    }
    final picked = await showTimePicker(
      context: context,
      initialTime: initialTime,
    );
    if (!mounted || picked == null)
    {
      return;
    }
    final hhmm = ReminderCodec.formatTime(picked.hour, picked.minute);
    final encoded = ReminderCodec.encode(hhmm, enabled: true);
    if (encoded == null)
    {
      return;
    }
    await _commit(()
    {
      _store.remindersFor(_selected)[id] = encoded;
    });
  }

  Future<void> _editReminder(String id, String title) async
  {
    final reminders = _store.remindersFor(_selected);
    final existing = ReminderCodec.parse(reminders[id]);
    if (existing == null)
    {
      await _pickReminderTime(id);
      return;
    }
    final action = await showDialog<ReminderAction>(
      context: context,
      builder: (_) => EditReminderDialog(title: title, setting: existing),
    );
    if (!mounted || action == null)
    {
      return;
    }
    if (action == ReminderAction.toggle)
    {
      final nextEnabled = !existing.enabled;
      if (nextEnabled)
      {
        await _store.alarmGateway.requestNotificationPermission();
      }
      if (!mounted)
      {
        return;
      }
      final encoded = ReminderCodec.encode(
        existing.time,
        enabled: nextEnabled,
      );
      if (encoded != null)
      {
        await _commit(()
        {
          reminders[id] = encoded;
        });
      }
    }
    else if (action == ReminderAction.changeTime)
    {
      await _pickReminderTime(id, initial: existing.time);
    }
    else if (action == ReminderAction.remove)
    {
      await _commit(()
      {
        reminders.remove(id);
      });
    }
  }

  void _toggleMode(String mode, bool selected)
  {
    _commit(()
    {
      final meta = _store.metaFor(_selected);
      if (mode == 'fasting')
      {
        meta.fasting = selected;
      }
      else if (mode == 'sankashti')
      {
        meta.sankashti = selected;
      }
      else
      {
        meta.contest = selected;
      }
    });
  }

  bool _isComplete(PlanItem item, Set<String> done)
  {
    final subs = item.subs;
    if (subs == null)
    {
      return done.contains(item.id);
    }
    return subs.isNotEmpty && subs.every((sub) => done.contains(sub.id));
  }

  int _streak()
  {
    final today = _currentDay();
    var streak = 0;
    for (var offset = 0; offset < 366; offset++)
    {
      final day = DateTime(today.year, today.month, today.day - offset);
      final plan = _store.planFor(day);
      final done = _store.readDoneFor(day);
      final (doneCount, totalCount) = countProgress(plan, done);
      final complete = totalCount > 0 && doneCount == totalCount;
      if (offset == 0 && !complete)
      {
        continue;
      }
      if (!complete)
      {
        break;
      }
      streak += 1;
    }
    return streak;
  }

  _FocusTarget? _nextFocus(List<PlanItem> plan, Set<String> done)
  {
    for (final item in plan)
    {
      final subs = item.subs;
      if (subs == null)
      {
        if (!done.contains(item.id))
        {
          return _FocusTarget(
            id: item.id,
            title: item.title,
            time: item.time,
            item: item,
          );
        }
        continue;
      }
      for (final sub in subs)
      {
        if (!done.contains(sub.id))
        {
          return _FocusTarget(
            id: sub.id,
            title: sub.title,
            time: item.time,
            item: item,
          );
        }
      }
    }
    return null;
  }

  Color _accentFor(PlanItem item, ThemePalette palette)
  {
    if (item.custom)
    {
      return palette.accent;
    }
    switch (item.id)
    {
      case 'sandhya':
        return const Color(0xFFEB867D);
      case 'slokas_am':
      case 'slokas_pm':
      case 'special_sloka':
      case 'temple':
        return const Color(0xFFE59A3C);
      case 'jog':
      case 'workout':
        return const Color(0xFF7DB562);
      case 'daytime':
        return const Color(0xFF5E84AB);
      case 'udemy':
        return const Color(0xFF365F8A);
      case 'contest':
        return const Color(0xFF6C63C9);
      case 'coding':
        return const Color(0xFF5E84AB);
      case 'journal':
        return const Color(0xFF9D486C);
      default:
        return palette.accent;
    }
  }

  String _sectionFor(PlanItem item)
  {
    if (item.custom)
    {
      return 'Custom Tasks';
    }
    if (item.time == 'Daily Must' || item.time == 'Morning')
    {
      return 'Morning Rhythm';
    }
    if (item.time == 'Daytime' ||
        item.time == 'Must Do' ||
        item.time == 'Special Sloka')
    {
      return 'Daytime Focus';
    }
    return 'Evening & Night';
  }

  List<PlanItem> _visiblePlan(List<PlanItem> plan, Set<String> done)
  {
    final remaining = plan
        .where((item) => !_isComplete(item, done))
        .toList(growable: false);
    if (!_showAll)
    {
      return remaining;
    }
    final completed = plan
        .where((item) => _isComplete(item, done))
        .toList(growable: false);
    return <PlanItem>[...remaining, ...completed];
  }

  Widget _buildHeader(
    ThemeSettings settings,
    int remaining,
    bool isToday,
  )
  {
    final palette = settings.palette;
    return Row(
      crossAxisAlignment: CrossAxisAlignment.center,
      children: <Widget>[
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: <Widget>[
              Text(
                'SADHANA',
                style: TextStyle(
                  color: palette.accent,
                  fontSize: 11,
                  fontWeight: FontWeight.w900,
                  letterSpacing: 2.2,
                ),
              ),
              const SizedBox(height: 4),
              Text(
                DateFormat('EEEE').format(_selected),
                style: TextStyle(
                  color: palette.text,
                  fontSize: 30,
                  fontWeight: FontWeight.w800,
                  height: 1.04,
                ),
              ),
              const SizedBox(height: 4),
              Text(
                '${DateFormat('d MMMM').format(_selected)}'
                ' · $remaining remaining',
                style: TextStyle(
                  color: palette.mutedText,
                  fontSize: 13,
                  fontWeight: FontWeight.w600,
                ),
              ),
            ],
          ),
        ),
        IconButton.filledTonal(
          onPressed: _openCalendar,
          tooltip: isToday ? 'Choose a date' : 'Change selected date',
          style: IconButton.styleFrom(
            backgroundColor: palette.surface.withValues(alpha: 0.78),
            foregroundColor: palette.accent,
          ),
          icon: const Icon(Icons.calendar_month_rounded),
        ),
        const SizedBox(width: 8),
        IconButton.filled(
          onPressed: _openThemeStudio,
          tooltip: 'Theme and photo studio',
          style: IconButton.styleFrom(
            backgroundColor: palette.accent,
            foregroundColor: Colors.white,
          ),
          icon: const Icon(Icons.palette_rounded),
        ),
      ],
    );
  }

  Widget _buildBento(
    ThemeSettings settings,
    double progress,
    int doneCount,
    int totalCount,
    bool isToday,
    List<PlanItem> plan,
    Set<String> done,
  )
  {
    return LayoutBuilder(
      builder: (context, constraints)
      {
        final flow = _buildFlowCard(
          settings,
          progress,
          doneCount,
          totalCount,
          isToday,
        );
        final side = Column(
          children: <Widget>[
            _buildStreakCard(settings),
            const SizedBox(height: 10),
            _buildNextCard(settings, plan, done),
          ],
        );
        if (constraints.maxWidth < 355)
        {
          return Column(
            children: <Widget>[
              SizedBox(height: 188, child: flow),
              const SizedBox(height: 10),
              SizedBox(height: 188, child: side),
            ],
          );
        }
        return SizedBox(
          height: 188,
          child: Row(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: <Widget>[
              Expanded(flex: 5, child: flow),
              const SizedBox(width: 10),
              Expanded(flex: 7, child: side),
            ],
          ),
        );
      },
    );
  }

  Widget _buildFlowCard(
    ThemeSettings settings,
    double progress,
    int doneCount,
    int totalCount,
    bool isToday,
  )
  {
    final palette = settings.palette;
    final percent = (progress * 100).round();
    final allDone = totalCount > 0 && doneCount == totalCount;
    return GlassPanel(
      settings: settings,
      padding: const EdgeInsets.all(14),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: <Widget>[
          Text(
            "TODAY'S FLOW",
            style: TextStyle(
              color: palette.mutedText,
              fontSize: 10,
              fontWeight: FontWeight.w800,
              letterSpacing: 1.1,
            ),
          ),
          const Spacer(),
          Center(
            child: ProgressRing(
              progress: progress,
              size: 104,
              strokeWidth: 9,
              colors: <Color>[palette.accent, palette.secondaryAccent],
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: <Widget>[
                  Text(
                    '$percent%',
                    style: TextStyle(
                      color: palette.text,
                      fontSize: 27,
                      fontWeight: FontWeight.w900,
                    ),
                  ),
                  Text(
                    '$doneCount / $totalCount',
                    style: TextStyle(
                      color: palette.mutedText,
                      fontSize: 10,
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                ],
              ),
            ),
          ),
          const Spacer(),
          Center(
            child: Text(
              allDone
                  ? (isToday ? 'All done for today' : 'Day complete')
                  : 'KEEP YOUR RHYTHM',
              style: TextStyle(
                color: allDone ? palette.secondaryAccent : palette.mutedText,
                fontSize: 9,
                fontWeight: FontWeight.w900,
                letterSpacing: 0.8,
              ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildStreakCard(ThemeSettings settings)
  {
    final palette = settings.palette;
    final streak = _streak();
    return Expanded(
      child: GlassPanel(
        settings: settings,
        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
        borderRadius: BorderRadius.circular(20),
        child: Row(
          children: <Widget>[
            SolidVectorIcon(
              glyph: SadhanaGlyph.flame,
              color: palette.tertiaryAccent,
              size: 30,
            ),
            const SizedBox(width: 10),
            Expanded(
              child: Column(
                mainAxisAlignment: MainAxisAlignment.center,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: <Widget>[
                  Text(
                    '$streak day${streak == 1 ? '' : 's'}',
                    maxLines: 1,
                    style: TextStyle(
                      color: palette.text,
                      fontSize: 18,
                      fontWeight: FontWeight.w900,
                    ),
                  ),
                  Text(
                    'RHYTHM STREAK',
                    maxLines: 1,
                    style: TextStyle(
                      color: palette.mutedText,
                      fontSize: 9,
                      fontWeight: FontWeight.w800,
                      letterSpacing: 0.8,
                    ),
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildNextCard(
    ThemeSettings settings,
    List<PlanItem> plan,
    Set<String> done,
  )
  {
    final palette = settings.palette;
    final next = _nextFocus(plan, done);
    return Expanded(
      child: GlassPanel(
        settings: settings,
        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
        borderRadius: BorderRadius.circular(20),
        child: Row(
          children: <Widget>[
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                mainAxisAlignment: MainAxisAlignment.center,
                children: <Widget>[
                  Text(
                    'UP NEXT',
                    style: TextStyle(
                      color: palette.accent,
                      fontSize: 9,
                      fontWeight: FontWeight.w900,
                      letterSpacing: 0.9,
                    ),
                  ),
                  const SizedBox(height: 3),
                  Text(
                    next?.title ?? 'All routines complete',
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: TextStyle(
                      color: palette.text,
                      fontSize: 13,
                      fontWeight: FontWeight.w800,
                    ),
                  ),
                  Text(
                    next == null ? '100% · celebrate your day' : next.time,
                    maxLines: 1,
                    style: TextStyle(
                      color: palette.mutedText,
                      fontSize: 10,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(width: 6),
            InkWell(
              onTap: next == null
                  ? null
                  : () => next.item.subs == null
                      ? _toggleItemDone(next.item)
                      : _toggleDone(next.id),
              customBorder: const CircleBorder(),
              child: AnimatedContainer(
                duration: const Duration(milliseconds: 180),
                width: 36,
                height: 36,
                decoration: BoxDecoration(
                  color: next == null ? palette.accent : palette.surface,
                  shape: BoxShape.circle,
                  border: Border.all(color: palette.accent, width: 2),
                ),
                child: Icon(
                  next == null ? Icons.celebration_rounded : Icons.check_rounded,
                  color: next == null ? Colors.white : palette.accent,
                  size: 19,
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildModeDiscs(ThemeSettings settings, DayMeta meta)
  {
    final palette = settings.palette;
    final modes = <(String, String, SadhanaGlyph, bool)>[
      ('Fasting', 'fasting', SadhanaGlyph.moon, meta.fasting),
      ('Sankashti', 'sankashti', SadhanaGlyph.temple, meta.sankashti),
      ('Contest', 'contest', SadhanaGlyph.trophy, meta.contest),
    ];
    return GlassPanel(
      settings: settings,
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 10),
      child: Row(
        children: <Widget>[
          for (final mode in modes)
            Expanded(
              child: InkWell(
                onTap: ()
                {
                  HapticFeedback.selectionClick();
                  _toggleMode(mode.$2, !mode.$4);
                },
                borderRadius: BorderRadius.circular(18),
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: <Widget>[
                    VectorIconDisc(
                      glyph: mode.$3,
                      selected: mode.$4,
                      accent: palette.accent,
                      surface: palette.surface,
                    ),
                    const SizedBox(height: 5),
                    Text(
                      mode.$1,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: TextStyle(
                        color: mode.$4 ? palette.accent : palette.mutedText,
                        fontSize: 11,
                        fontWeight: FontWeight.w800,
                      ),
                    ),
                  ],
                ),
              ),
            ),
        ],
      ),
    );
  }

  Widget _buildSection(
    String title,
    List<PlanItem> items,
    ThemeSettings settings,
    Set<String> done,
    Map<String, String> reminders,
    Map<String, CustomEntry> customMap,
  )
  {
    if (items.isEmpty)
    {
      return const SizedBox.shrink();
    }
    final palette = settings.palette;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: <Widget>[
        Padding(
          padding: const EdgeInsets.fromLTRB(5, 8, 5, 8),
          child: Row(
            children: <Widget>[
              Container(
                width: 5,
                height: 17,
                decoration: BoxDecoration(
                  color: palette.accent,
                  borderRadius: BorderRadius.circular(8),
                ),
              ),
              const SizedBox(width: 8),
              Text(
                title.toUpperCase(),
                style: TextStyle(
                  color: palette.mutedText,
                  fontSize: 10,
                  fontWeight: FontWeight.w900,
                  letterSpacing: 1.25,
                ),
              ),
            ],
          ),
        ),
        for (var index = 0; index < items.length; index++)
          TaskCard(
            item: items[index],
            done: done,
            reminders: reminders,
            settings: settings,
            accent: _accentFor(items[index], palette),
            isExpanded: _store.expanded.contains(_expandedKey(items[index].id)),
            customEntry: customMap[items[index].id],
            showConnector: index < items.length - 1,
            onToggleDone: _toggleDone,
            onToggleItemDone: _toggleItemDone,
            onToggleExpanded: _toggleExpanded,
            onTapReminder: _editReminder,
            onDeleteCustom: _deleteCustom,
            onAddSubItem: _addSubItem,
            onDeleteSubItem: _deleteSubItem,
          ),
      ],
    );
  }

  Widget _buildDock(ThemeSettings settings)
  {
    final palette = settings.palette;
    return SafeArea(
      top: false,
      child: Padding(
        padding: const EdgeInsets.fromLTRB(14, 8, 14, 10),
        child: GlassPanel(
          settings: settings,
          padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 8),
          borderRadius: BorderRadius.circular(24),
          child: Row(
            children: <Widget>[
              Expanded(
                child: SegmentedButton<bool>(
                  showSelectedIcon: false,
                  segments: const <ButtonSegment<bool>>[
                    ButtonSegment<bool>(
                      value: false,
                      label: Text('Remaining'),
                    ),
                    ButtonSegment<bool>(
                      value: true,
                      label: Text('All'),
                    ),
                  ],
                  selected: <bool>{_showAll},
                  onSelectionChanged: (selection)
                  {
                    setState(() => _showAll = selection.first);
                  },
                  style: ButtonStyle(
                    textStyle: const WidgetStatePropertyAll<TextStyle>(
                      TextStyle(fontSize: 11, fontWeight: FontWeight.w800),
                    ),
                    visualDensity: VisualDensity.compact,
                  ),
                ),
              ),
              const SizedBox(width: 4),
              IconButton(
                onPressed: _openThemeStudio,
                tooltip: 'Theme studio',
                color: palette.accent,
                icon: const Icon(Icons.palette_outlined),
              ),
              FilledButton.icon(
                onPressed: _addCustom,
                icon: const Icon(Icons.add_rounded, size: 19),
                label: const Text('Add'),
                style: FilledButton.styleFrom(
                  backgroundColor: palette.accent,
                  foregroundColor: Colors.white,
                  padding: const EdgeInsets.symmetric(horizontal: 15),
                  shape: const StadiumBorder(),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _buildBackdrop(ThemeSettings settings)
  {
    final palette = settings.palette;
    if (settings.usesGalleryPhoto)
    {
      final path = settings.photoPath;
      if (path != null)
      {
        return Stack(
          fit: StackFit.expand,
          children: <Widget>[
            Image.file(
              File(path),
              fit: BoxFit.cover,
              errorBuilder: (context, error, stackTrace)
              {
                return ColoredBox(color: palette.background);
              },
            ),
            DecoratedBox(
              decoration: BoxDecoration(
                gradient: LinearGradient(
                  begin: Alignment.topCenter,
                  end: Alignment.bottomCenter,
                  colors: <Color>[
                    Colors.black.withValues(alpha: settings.scrimOpacity),
                    Colors.black.withValues(
                      alpha: (settings.scrimOpacity * 0.62).clamp(0, 0.72),
                    ),
                    Colors.black.withValues(alpha: settings.scrimOpacity),
                  ],
                  stops: const <double>[0, 0.48, 1],
                ),
              ),
            ),
          ],
        );
      }
    }
    return Stack(
      fit: StackFit.expand,
      children: <Widget>[
        ColoredBox(color: palette.background),
        AnimatedBuilder(
          animation: _ambientController,
          builder: (context, child)
          {
            final progress = _ambientController.value;
            return Stack(
              children: <Widget>[
                _ambientOrb(
                  Offset(
                    math.sin(progress * math.pi * 2) * 55,
                    math.cos(progress * math.pi * 2) * 38,
                  ),
                  palette.accent,
                  const Alignment(-0.88, -0.75),
                ),
                _ambientOrb(
                  Offset(
                    math.cos(progress * math.pi * 2) * 62,
                    math.sin(progress * math.pi * 2) * 46,
                  ),
                  palette.secondaryAccent,
                  const Alignment(0.94, 0.10),
                ),
                _ambientOrb(
                  Offset(
                    math.sin(progress * math.pi * 2 + 1) * 48,
                    math.cos(progress * math.pi * 2 + 1) * 40,
                  ),
                  palette.tertiaryAccent,
                  const Alignment(-0.15, 0.95),
                ),
              ],
            );
          },
        ),
        DecoratedBox(
          decoration: BoxDecoration(
            gradient: LinearGradient(
              begin: Alignment.topCenter,
              end: Alignment.bottomCenter,
              colors: <Color>[
                palette.background.withValues(alpha: 0.14),
                palette.background.withValues(alpha: 0.62),
              ],
            ),
          ),
        ),
      ],
    );
  }

  Widget _ambientOrb(Offset offset, Color color, Alignment alignment)
  {
    return Align(
      alignment: alignment,
      child: Transform.translate(
        offset: offset,
        child: ImageFiltered(
          imageFilter: ui.ImageFilter.blur(sigmaX: 44, sigmaY: 44),
          child: Container(
            width: 190,
            height: 190,
            decoration: BoxDecoration(
              shape: BoxShape.circle,
              color: color.withValues(alpha: 0.14),
              boxShadow: <BoxShadow>[
                BoxShadow(
                  color: color.withValues(alpha: 0.26),
                  blurRadius: 84,
                  spreadRadius: 24,
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context)
  {
    final settings = _store.themeSettings;
    final palette = settings.palette;
    final today = _currentDay();
    final meta = _store.readMetaFor(_selected);
    final plan = _store.planFor(_selected);
    final done = _store.readDoneFor(_selected);
    final reminders = _store.readRemindersFor(_selected);
    final (doneCount, totalCount) = countProgress(plan, done);
    final progress = totalCount == 0 ? 0.0 : doneCount / totalCount;
    final remaining = totalCount - doneCount;
    final isToday = _selected == today;
    final customMap = <String, CustomEntry>
    {
      for (final entry in _store.readCustomFor(_selected)) entry.id: entry,
    };
    final visible = _visiblePlan(plan, done);
    final sections = <String, List<PlanItem>>
    {
      'Morning Rhythm': <PlanItem>[],
      'Daytime Focus': <PlanItem>[],
      'Evening & Night': <PlanItem>[],
      'Custom Tasks': <PlanItem>[],
    };
    for (final item in visible)
    {
      sections[_sectionFor(item)]?.add(item);
    }
    final children = <Widget>[
      _buildHeader(settings, remaining, isToday),
      const SizedBox(height: 18),
      _buildBento(
        settings,
        progress,
        doneCount,
        totalCount,
        isToday,
        plan,
        done,
      ),
      const SizedBox(height: 14),
      WeekStrip(
        selected: _selected,
        today: today,
        store: _store,
        settings: settings,
        onSelectDate: _pickDate,
      ),
      const SizedBox(height: 12),
      _buildModeDiscs(settings, meta),
      const SizedBox(height: 8),
      for (final entry in sections.entries)
        _buildSection(
          entry.key,
          entry.value,
          settings,
          done,
          reminders,
          customMap,
        ),
      const SizedBox(height: 20),
    ];

    return Scaffold(
      backgroundColor: palette.background,
      extendBody: true,
      body: Stack(
        fit: StackFit.expand,
        children: <Widget>[
          Positioned.fill(child: _buildBackdrop(settings)),
          SafeArea(
            bottom: false,
            child: CustomScrollView(
              physics: const BouncingScrollPhysics(),
              slivers: <Widget>[
                SliverPadding(
                  padding: const EdgeInsets.fromLTRB(16, 10, 16, 100),
                  sliver: SliverList(
                    delegate: SliverChildListDelegate(children),
                  ),
                ),
              ],
            ),
          ),
          Positioned.fill(
            child: IgnorePointer(
              child: AnimatedBuilder(
                animation: _confettiController,
                builder: (context, child)
                {
                  if (_confettiController.value == 0 ||
                      _confettiController.value >= 1)
                  {
                    return const SizedBox.shrink();
                  }
                  return CustomPaint(
                    painter: _ConfettiPainter(
                      progress: _confettiController.value,
                      colors: <Color>[
                        palette.accent,
                        palette.secondaryAccent,
                        palette.tertiaryAccent,
                      ],
                    ),
                  );
                },
              ),
            ),
          ),
        ],
      ),
      bottomNavigationBar: _buildDock(settings),
    );
  }
}

class _FocusTarget
{
  final String id;
  final String title;
  final String time;
  final PlanItem item;

  const _FocusTarget(
  {
    required this.id,
    required this.title,
    required this.time,
    required this.item,
  });
}

class _ConfettiPainter extends CustomPainter
{
  final double progress;
  final List<Color> colors;

  const _ConfettiPainter({required this.progress, required this.colors});

  @override
  void paint(Canvas canvas, Size size)
  {
    final opacity = (1 - progress).clamp(0, 1).toDouble();
    for (var index = 0; index < 36; index++)
    {
      final angle = index * math.pi * 2 / 36;
      final distance = 24 + progress * (size.shortestSide * 0.48);
      final x = size.width / 2 + math.cos(angle) * distance;
      final y = size.height * 0.36 +
          math.sin(angle) * distance +
          progress * progress * 50;
      final paint = Paint()
        ..color = colors[index % colors.length].withValues(alpha: opacity)
        ..style = PaintingStyle.fill;
      final width = 3 + (index % 3).toDouble();
      canvas.save();
      canvas.translate(x, y);
      canvas.rotate(angle + progress * math.pi);
      canvas.drawRRect(
        RRect.fromRectAndRadius(
          Rect.fromCenter(center: Offset.zero, width: width, height: width * 2),
          const Radius.circular(2),
        ),
        paint,
      );
      canvas.restore();
    }
  }

  @override
  bool shouldRepaint(_ConfettiPainter oldDelegate)
  {
    return oldDelegate.progress != progress || oldDelegate.colors != colors;
  }
}
