import 'package:material_ui/material_ui.dart';

import 'adapters.dart';
import 'home_screen.dart';
import 'store.dart';
import 'ui/themes.dart';

Future<void> main() async
{
  WidgetsFlutterBinding.ensureInitialized();
  const storageAdapter = HomeWidgetStorageAdapter();
  const alarmAdapter = MethodChannelAlarmAdapter();
  final store = RoutineStore(
    storage: storageAdapter,
    widgetRefresher: storageAdapter,
    alarmGateway: alarmAdapter,
  );
  await store.load();
  runApp(RoutineApp(store: store));
}

class RoutineApp extends StatelessWidget
{
  final RoutineStore store;

  const RoutineApp({super.key, required this.store});

  @override
  Widget build(BuildContext context)
  {
    return ValueListenableBuilder<ThemeSettings>(
      valueListenable: store.themeNotifier,
      builder: (context, settings, _)
      {
        final theme = themeDataFor(settings);
        return MaterialApp(
          title: 'Sadhana',
          themeMode: ThemeMode.light,
          theme: theme,
          darkTheme: theme,
          home: HomeScreen(store: store),
        );
      },
    );
  }
}
