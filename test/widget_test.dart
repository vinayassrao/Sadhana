import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';
import 'package:weekly_routine_widget/adapters.dart';
import 'package:weekly_routine_widget/main.dart';
import 'package:weekly_routine_widget/models.dart';
import 'package:weekly_routine_widget/schedule.dart';
import 'package:weekly_routine_widget/schema.dart';
import 'package:weekly_routine_widget/store.dart';
import 'package:weekly_routine_widget/ui/themes.dart';

void main()
{
  test('friday and saturday schedules include temple and special slokas', ()
  {
    final friPlan = buildPlan(
      DateTime(2026, 12, 18),
      DayMeta(),
      const <CustomEntry>[],
    );
    final friIds = friPlan.map((p) => p.id).toList();
    expect(friIds, containsAll(<String>['temple', 'special_sloka', 'workout']));

    final satPlan = buildPlan(
      DateTime(2026, 12, 19),
      DayMeta(),
      const <CustomEntry>[],
    );
    final evening = satPlan.firstWhere((p) => p.id == 'slokas_pm');
    final hanuman = evening.subs?.firstWhere((s) => s.id == 'hanuman');
    expect(hanuman?.title, 'Hanuman Chalisa (11×)');
  });

  test('fasting drops jog and workout while sankashti adds temple', ()
  {
    final plan = buildPlan(
      DateTime(2026, 12, 15),
      DayMeta(fasting: true, sankashti: true),
      const <CustomEntry>[],
    );
    final ids = plan.map((p) => p.id).toList();
    expect(ids, isNot(contains('jog')));
    expect(ids, isNot(contains('workout')));
    expect(ids, contains('temple'));
  });

  test('contest metadata adds a contest immediately before coding', ()
  {
    final plan = buildPlan(
      DateTime(2026, 12, 16),
      DayMeta(contest: true),
      const <CustomEntry>[],
    );
    final ids = plan.map((item) => item.id).toList();
    final contestIndex = ids.indexOf('contest');
    final codingIndex = ids.indexOf('coding');

    expect(contestIndex, greaterThanOrEqualTo(0));
    expect(contestIndex, codingIndex - 1);
    expect(plan[contestIndex].title, 'Coding Contest');
    expect(plan[contestIndex].detail, 'Rated contest & upsolving');
  });

  test('progress counts leaf tasks and custom list sub-items', ()
  {
    final custom = CustomEntry(
      id: 'c1',
      title: 'Grocery',
      isList: true,
      subs: <SubTask>[const SubTask('c1a', 'Milk')],
    );
    final plan = buildPlan(
      DateTime(2026, 12, 15),
      DayMeta(),
      <CustomEntry>[custom],
    );
    final (doneCount, totalCount) = countProgress(
      plan,
      <String>{'journal', 'c1a'},
    );
    expect(doneCount, 2);
    expect(totalCount, greaterThan(10));
  });

  test('reminder codec and input sanitizers enforce bounds', ()
  {
    expect(ReminderCodec.parse(null), isNull);
    expect(ReminderCodec.parse(''), isNull);
    expect(ReminderCodec.parse('25:00'), isNull);
    expect(ReminderCodec.parse('07:60'), isNull);
    expect(ReminderCodec.encode('99:00', enabled: true), isNull);

    final active = ReminderCodec.encode('07:30', enabled: true);
    expect(
      ReminderCodec.parse(active),
      const ReminderSetting('07:30', enabled: true),
    );

    final paused = ReminderCodec.encode('07:30', enabled: false);
    expect(paused, 'off:07:30');
    expect(
      ReminderCodec.parse(paused),
      const ReminderSetting('07:30', enabled: false),
    );

    expect(sanitizeTitle('   \n\t  '), isNull);
    expect(sanitizeTitle('  Buy\x00 Milk  '), 'Buy Milk');
    expect(sanitizeTitle('a' * 200)?.length, StorageKeys.maxTitleLength);

    expect(isValidDateKey('2026-12-16'), isTrue);
    expect(isValidDateKey('2026-02-31'), isFalse);
    expect(isValidDateKey('1999-12-16'), isFalse);
    expect(isValidDateKey('2026-13-01'), isFalse);
    expect(isValidDateKey('not-a-date'), isFalse);
  });

  test('theme settings serialize photo palettes and display controls', ()
  {
    final fallback = paletteForTheme('midnight_ocean');
    final photoPalette = photoPaletteFromSamples(
      <Color>[const Color(0xFFDA357E), const Color(0xFF2266CA)],
      fallback,
    );
    final settings = ThemeSettings(
      themeId: 'gallery_photo',
      palette: photoPalette,
      photoPath: '/private/photo.source',
      widgetPhotoPath: '/private/widget.jpg',
      scrimOpacity: 0.72,
      glassBlur: 26,
    );
    final decoded = ThemeSettings.fromJson(
      jsonDecode(jsonEncode(settings.toJson())),
    );

    expect(decoded.usesGalleryPhoto, isTrue);
    expect(decoded.themeId, 'gallery_photo');
    expect(decoded.photoPath, settings.photoPath);
    expect(decoded.widgetPhotoPath, settings.widgetPhotoPath);
    expect(decoded.scrimOpacity, closeTo(0.72, 0.001));
    expect(decoded.glassBlur, 26);
    expect(decoded.palette.accent, photoPalette.accent);
  });

  test('photo palette extraction uses curated palette when samples are empty', ()
  {
    final fallback = paletteForTheme('glacier_sky');
    expect(photoPaletteFromSamples(const <Color>[], fallback), same(fallback));
  });

  test('store round-trips JSON schema and survives corrupt payloads', () async
  {
    final mem = InMemoryStorageAdapter();
    final alarms = FakeAlarmAdapter();
    final fixedNow = DateTime(2026, 12, 16, 9, 0);

    final writer = RoutineStore(
      storage: mem,
      widgetRefresher: mem,
      alarmGateway: alarms,
      clock: () => fixedNow,
    );

    writer.doneFor(fixedNow).add('sandhya');
    writer.metaFor(fixedNow).sankashti = true;
    writer.customFor(fixedNow).add(
      CustomEntry(
        id: 'c_grocery',
        title: 'Grocery',
        isList: true,
        subs: <SubTask>[const SubTask('c_grocery_1', 'Oats')],
      ),
    );
    writer.expanded.add('2026-12-16|c_grocery');
    writer.remindersFor(fixedNow)['sandhya'] = '06:00';
    writer.remindersFor(fixedNow)['c_grocery_1'] = 'off:18:15';
    await writer.save();

    expect(mem.refreshCount, 1);
    expect(alarms.rescheduleCount, 1);

    final cachedPlan = jsonDecode(mem.data[StorageKeys.plan] ?? '{}');
    expect(cachedPlan, isA<Map<String, dynamic>>());
    final todayPlan = (cachedPlan as Map<String, dynamic>)['2026-12-16'];
    expect(todayPlan, isA<List<dynamic>>());

    final reader = RoutineStore(
      storage: mem,
      widgetRefresher: mem,
      alarmGateway: alarms,
      clock: () => fixedNow,
    );
    await reader.load();
    expect(reader.doneFor(fixedNow), contains('sandhya'));
    expect(reader.metaFor(fixedNow).sankashti, isTrue);
    expect(reader.customFor(fixedNow).single.title, 'Grocery');
    expect(reader.customFor(fixedNow).single.subs.single.title, 'Oats');
    expect(reader.remindersFor(fixedNow)['sandhya'], '06:00');
    expect(reader.remindersFor(fixedNow)['c_grocery_1'], 'off:18:15');

    // Corrupt JSON must degrade cleanly without throwing
    await mem.writeString(StorageKeys.done, '{corrupt');
    await mem.writeString(StorageKeys.reminders, '{"2026-12-16":{"x":"99:99"}}');
    await reader.load();
    expect(reader.done, isEmpty);
    expect(reader.reminders, isEmpty);
  });

  testWidgets('UI supports toggling tasks, chips, and expandable custom lists', (
    WidgetTester tester,
  ) async
  {
    final mem = InMemoryStorageAdapter();
    final alarms = FakeAlarmAdapter();
    final wednesday = DateTime(2026, 12, 16, 8, 30);
    final store = RoutineStore(
      storage: mem,
      widgetRefresher: mem,
      alarmGateway: alarms,
      clock: () => wednesday,
    );

    await tester.pumpWidget(RoutineApp(store: store));
    await tester.pump(const Duration(milliseconds: 500));

    expect(find.text('Wednesday'), findsOneWidget);
    expect(find.textContaining('16 December'), findsOneWidget);
    expect(find.text('Sandhyavandhane'), findsNWidgets(2));
    expect(find.text('10km Jog'), findsOneWidget);

    await tester.tap(find.text('Fasting').first);
    await tester.pump(const Duration(milliseconds: 500));
    expect(find.text('10km Jog'), findsNothing);

    await tester.tap(find.text('Sankashti').first);
    await tester.pump(const Duration(milliseconds: 500));
    expect(
      store.planFor(wednesday).any((item) => item.id == 'temple'),
      isTrue,
    );

    await tester.tap(find.text('Contest').first);
    await tester.pump(const Duration(milliseconds: 500));
    final modePlan = store.planFor(wednesday);
    final contestIndex = modePlan.indexWhere((item) => item.id == 'contest');
    final codingIndex = modePlan.indexWhere((item) => item.id == 'coding');
    expect(contestIndex, greaterThanOrEqualTo(0));
    expect(contestIndex, lessThan(codingIndex));

    await tester.drag(find.byType(CustomScrollView), const Offset(0, -300));
    await tester.pump(const Duration(milliseconds: 500));
    await tester.tap(find.text('Sandhyavandhane').last);
    await tester.pump(const Duration(milliseconds: 500));
    expect(store.doneFor(wednesday), contains('sandhya'));

    await tester.tap(find.text('Add'));
    await tester.pump(const Duration(milliseconds: 500));
    await tester.tap(find.text('List'));
    await tester.pump(const Duration(milliseconds: 500));
    await tester.enterText(find.byType(TextField), 'Groceries');
    await tester.tap(find.widgetWithText(FilledButton, 'Add').last);
    await tester.pump(const Duration(milliseconds: 500));
    expect(store.customFor(wednesday).single.title, 'Groceries');

    await tester.drag(find.byType(CustomScrollView), const Offset(0, -900));
    await tester.pump(const Duration(milliseconds: 500));
    expect(find.text('Groceries'), findsOneWidget);
    expect(find.text('Add item'), findsOneWidget);

    await tester.tap(find.text('Add item'));
    await tester.pump(const Duration(milliseconds: 500));
    await tester.enterText(find.byType(TextField), 'Bananas');
    await tester.tap(find.widgetWithText(FilledButton, 'Add').last);
    await tester.pump(const Duration(milliseconds: 500));

    expect(find.text('Bananas'), findsOneWidget);
    await tester.tap(find.text('Bananas'));
    await tester.pump(const Duration(milliseconds: 500));
    final addedSubId = store.customFor(wednesday).single.subs.single.id;
    expect(store.doneFor(wednesday), contains(addedSubId));
  });

  testWidgets('completed non-today shows Day complete', (WidgetTester tester) async
  {
    final mem = InMemoryStorageAdapter();
    final store = RoutineStore(
      storage: mem,
      widgetRefresher: mem,
      alarmGateway: FakeAlarmAdapter(),
      clock: () => DateTime(2026, 12, 16, 8, 30),
    );
    final yesterday = DateTime(2026, 12, 15);
    final done = store.doneFor(yesterday);
    for (final item in store.planFor(yesterday))
    {
      final subs = item.subs;
      if (subs == null)
      {
        done.add(item.id);
      }
      else
      {
        done.addAll(subs.map((sub) => sub.id));
      }
    }

    await tester.pumpWidget(RoutineApp(store: store));
    await tester.pump(const Duration(milliseconds: 500));
    await tester.tap(find.text('15'));
    await tester.pump(const Duration(milliseconds: 500));

    expect(find.text('Day complete'), findsOneWidget);
    expect(find.text('All done for today'), findsNothing);
  });

  testWidgets('building the screen does not insert empty day defaults', (
    WidgetTester tester,
  ) async
  {
    final mem = InMemoryStorageAdapter();
    final store = RoutineStore(
      storage: mem,
      widgetRefresher: mem,
      alarmGateway: FakeAlarmAdapter(),
      clock: () => DateTime(2026, 12, 16, 8, 30),
    );

    await tester.pumpWidget(RoutineApp(store: store));
    await tester.pump(const Duration(milliseconds: 500));

    expect(store.meta, isEmpty);
    expect(store.done, isEmpty);
    expect(store.reminders, isEmpty);
    expect(store.custom, isEmpty);
  });
}
