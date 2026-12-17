import 'package:material_ui/material_ui.dart';

import 'adapters.dart';
import 'home_screen.dart';
import 'store.dart';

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
    return MaterialApp(
      title: 'Weekly Routine',
      themeMode: ThemeMode.system,
      theme: ThemeData(
        colorSchemeSeed: const Color(0xFF4F46E5),
        scaffoldBackgroundColor: const Color(0xFFF6F7FB),
        useMaterial3: true,
      ),
      darkTheme: ThemeData(
        colorSchemeSeed: const Color(0xFF6366F1),
        scaffoldBackgroundColor: const Color(0xFF0D1117),
        brightness: Brightness.dark,
        useMaterial3: true,
      ),
      home: HomeScreen(store: store),
    );
  }
}
