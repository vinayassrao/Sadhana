import 'package:intl/intl.dart';
import 'package:material_ui/material_ui.dart';

import 'models.dart';
import 'schedule.dart';
import 'schema.dart';
import 'store.dart';
import 'ui/dialogs.dart';
import 'ui/task_card.dart';
import 'ui/week_strip.dart';

class HomeScreen extends StatefulWidget
{
  final RoutineStore store;

  const HomeScreen({super.key, required this.store});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> with WidgetsBindingObserver
{
  late DateTime _selected;
  late DateTime _lastToday;
  bool _followToday = true;
  Future<void>? _pendingIo;

  RoutineStore get _store => widget.store;

  static DateTime _dateOnly(DateTime d)
  {
    return DateTime(d.year, d.month, d.day);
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
    WidgetsBinding.instance.addObserver(this);
    _pendingIo = _store.save();
  }

  @override
  void dispose()
  {
    WidgetsBinding.instance.removeObserver(this);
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
    // Sync mutations written by the home-screen widget while the app was backgrounded
    await _store.load();
    final today = _currentDay();
    final dayRolledOver = today != _lastToday;
    if (dayRolledOver)
    {
      if (_followToday)
      {
        _selected = today;
      }
    }
    if (dayRolledOver)
    {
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
    setState(change);
    final next = (_pendingIo ?? Future<void>.value()).then((_) => _store.save());
    _pendingIo = next;
    await next;
  }

  void _pickDate(DateTime date)
  {
    setState(()
    {
      _selected = _dateOnly(date);
      _followToday = _selected == _currentDay();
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
    final rems = _store.remindersFor(_selected);
    _commit(()
    {
      _store.customFor(_selected).remove(entry);
      done.remove(entry.id);
      rems.remove(entry.id);
      _store.expanded.remove(_expandedKey(entry.id));
      for (final sub in entry.subs)
      {
        done.remove(sub.id);
        rems.remove(sub.id);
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
    final rems = _store.remindersFor(_selected);
    final existing = ReminderCodec.parse(rems[id]);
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
          rems[id] = encoded;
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
        rems.remove(id);
      });
    }
  }

  @override
  Widget build(BuildContext context)
  {
    final today = _currentDay();
    final meta = _store.readMetaFor(_selected);
    final plan = _store.planFor(_selected);
    final done = _store.readDoneFor(_selected);
    final reminders = _store.readRemindersFor(_selected);
    final (doneCount, totalCount) = countProgress(plan, done);
    final pct = totalCount == 0 ? 0.0 : doneCount / totalCount;
    final isToday = _selected == today;
    final customMap = <String, CustomEntry>
    {
      for (final c in _store.readCustomFor(_selected)) c.id: c,
    };

    return Scaffold(
      appBar: AppBar(
        title: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: <Widget>[
            Text(
              DateFormat('EEEE').format(_selected),
              style: const TextStyle(fontWeight: FontWeight.bold),
            ),
            Text(
              DateFormat('d MMMM yyyy').format(_selected),
              style: Theme.of(context).textTheme.bodySmall,
            ),
          ],
        ),
        actions: <Widget>[
          if (!isToday)
            TextButton(
              onPressed: () => _pickDate(today),
              child: const Text('Today'),
            ),
          IconButton(
            icon: const Icon(Icons.calendar_month),
            onPressed: _openCalendar,
          ),
        ],
      ),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: _addCustom,
        icon: const Icon(Icons.add),
        label: const Text('Add'),
      ),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(16, 8, 16, 96),
        children: <Widget>[
          WeekStrip(
            selected: _selected,
            today: today,
            store: _store,
            onSelectDate: _pickDate,
          ),
          const SizedBox(height: 12),
          _buildProgressBanner(context, doneCount, totalCount, pct, isToday),
          const SizedBox(height: 10),
          Wrap(
            spacing: 8,
            children: <Widget>[
              FilterChip(
                label: const Text('Fasting'),
                selected: meta.fasting,
                onSelected: (v)
                {
                  _commit(()
                  {
                    _store.metaFor(_selected).fasting = v;
                  });
                },
              ),
              FilterChip(
                label: const Text('Sankashti'),
                selected: meta.sankashti,
                onSelected: (v)
                {
                  _commit(()
                  {
                    _store.metaFor(_selected).sankashti = v;
                  });
                },
              ),
              FilterChip(
                label: const Text('Contest'),
                selected: meta.contest,
                onSelected: (v)
                {
                  _commit(()
                  {
                    _store.metaFor(_selected).contest = v;
                  });
                },
              ),
            ],
          ),
          const SizedBox(height: 8),
          AnimatedSwitcher(
            duration: const Duration(milliseconds: 220),
            switchInCurve: Curves.easeOutCubic,
            switchOutCurve: Curves.easeInCubic,
            child: Column(
              key: ValueKey<String>(formatDateKey(_selected)),
              children: <Widget>[
                for (final item in plan)
                  TaskCard(
                    item: item,
                    done: done,
                    reminders: reminders,
                    isExpanded: _store.expanded.contains(_expandedKey(item.id)),
                    customEntry: customMap[item.id],
                    onToggleDone: _toggleDone,
                    onToggleExpanded: _toggleExpanded,
                    onTapReminder: _editReminder,
                    onDeleteCustom: _deleteCustom,
                    onAddSubItem: _addSubItem,
                    onDeleteSubItem: _deleteSubItem,
                  ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  static const Color _sageColor = Color(0xFF10B981);

  Widget _buildProgressBanner(
    BuildContext context,
    int doneCount,
    int totalCount,
    double pct,
    bool isToday,
  )
  {
    final cs = Theme.of(context).colorScheme;
    final allDone = totalCount > 0 && doneCount == totalCount;
    return AnimatedContainer(
      duration: const Duration(milliseconds: 260),
      curve: Curves.easeOutCubic,
      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
      decoration: BoxDecoration(
        color: allDone
            ? _sageColor.withValues(alpha: 0.10)
            : cs.surfaceContainerHighest.withValues(alpha: 0.45),
        borderRadius: BorderRadius.circular(14),
        border: Border.all(
          color: allDone
              ? _sageColor.withValues(alpha: 0.45)
              : cs.outlineVariant,
        ),
      ),
      child: TweenAnimationBuilder<double>(
        tween: Tween<double>(begin: 0.0, end: pct),
        duration: const Duration(milliseconds: 350),
        curve: Curves.easeOutCubic,
        builder: (context, animatedPct, _)
        {
          final percentLabel = (animatedPct * 100).round();
          return Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: <Widget>[
              Row(
                children: <Widget>[
                  AnimatedSwitcher(
                    duration: const Duration(milliseconds: 250),
                    transitionBuilder: (child, anim) =>
                        ScaleTransition(scale: anim, child: child),
                    child: Icon(
                      allDone ? Icons.verified : Icons.bolt,
                      key: ValueKey<bool>(allDone),
                      size: 18,
                      color: allDone ? _sageColor : cs.primary,
                    ),
                  ),
                  const SizedBox(width: 6),
                  Text(
                    allDone
                        ? (isToday ? 'All done for today' : 'Day complete')
                        : 'Daily Progress',
                    style: const TextStyle(fontWeight: FontWeight.w600),
                  ),
                  const Spacer(),
                  Text(
                    '$percentLabel% · $doneCount / $totalCount',
                    style: TextStyle(
                      fontWeight: FontWeight.w700,
                      color: allDone ? _sageColor : cs.primary,
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 8),
              ClipRRect(
                borderRadius: BorderRadius.circular(8),
                child: LinearProgressIndicator(
                  value: animatedPct,
                  minHeight: 9,
                  color: allDone ? _sageColor : cs.primary,
                ),
              ),
            ],
          );
        },
      ),
    );
  }
}
