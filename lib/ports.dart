abstract interface class KeyValueGateway
{
  Future<String?> readString(String key);

  Future<void> writeString(String key, String value);
}

abstract interface class WidgetRefresher
{
  Future<void> refreshWidget();
}

abstract interface class AlarmGateway
{
  Future<void> rescheduleReminders();

  Future<void> requestNotificationPermission();
}
