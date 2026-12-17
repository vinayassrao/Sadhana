import 'package:flutter/services.dart';
import 'package:home_widget/home_widget.dart';

import 'ports.dart';
import 'schema.dart';

class HomeWidgetStorageAdapter implements KeyValueGateway, WidgetRefresher
{
  const HomeWidgetStorageAdapter();

  @override
  Future<String?> readString(String key) async
  {
    try
    {
      return await HomeWidget.getWidgetData<String>(key);
    }
    on PlatformException
    {
      return null;
    }
    on MissingPluginException
    {
      return null;
    }
  }

  @override
  Future<void> writeString(String key, String value) async
  {
    try
    {
      await HomeWidget.saveWidgetData<String>(key, value);
    }
    on PlatformException
    {
      return;
    }
    on MissingPluginException
    {
      return;
    }
  }

  @override
  Future<void> refreshWidget() async
  {
    try
    {
      await HomeWidget.updateWidget(
        qualifiedAndroidName: StorageKeys.widgetProvider,
      );
    }
    on PlatformException
    {
      return;
    }
    on MissingPluginException
    {
      return;
    }
  }
}

class MethodChannelAlarmAdapter implements AlarmGateway
{
  static const MethodChannel _channel = MethodChannel(
    StorageKeys.nativeChannel,
  );

  const MethodChannelAlarmAdapter();

  @override
  Future<void> rescheduleReminders() async
  {
    try
    {
      await _channel.invokeMethod<void>(StorageKeys.methodReschedule);
    }
    on PlatformException
    {
      return;
    }
    on MissingPluginException
    {
      return;
    }
  }

  @override
  Future<void> requestNotificationPermission() async
  {
    try
    {
      await _channel.invokeMethod<void>(StorageKeys.methodRequestPermissions);
    }
    on PlatformException
    {
      return;
    }
    on MissingPluginException
    {
      return;
    }
  }
}

class MethodChannelThemePhotoAdapter implements GalleryPhotoGateway
{
  static const MethodChannel _channel = MethodChannel(
    StorageKeys.nativeChannel,
  );

  const MethodChannelThemePhotoAdapter();

  @override
  Future<GalleryPhotoAsset?> pickGalleryPhoto() async
  {
    final result = await _channel.invokeMapMethod<String, String>(
      StorageKeys.methodPickGalleryPhoto,
    );
    if (result == null)
    {
      return null;
    }
    final photoPath = result['photoPath'];
    final widgetPhotoPath = result['widgetPhotoPath'];
    if (photoPath == null || widgetPhotoPath == null)
    {
      throw const FormatException('Gallery picker returned invalid paths');
    }
    return GalleryPhotoAsset(
      photoPath: photoPath,
      widgetPhotoPath: widgetPhotoPath,
    );
  }

  @override
  Future<void> deleteGalleryPhoto(GalleryPhotoAsset asset) async
  {
    await _channel.invokeMethod<void>(
      StorageKeys.methodDeleteGalleryPhoto,
      <String, String>
      {
        'photoPath': asset.photoPath,
        'widgetPhotoPath': asset.widgetPhotoPath,
      },
    );
  }
}

class InMemoryStorageAdapter implements KeyValueGateway, WidgetRefresher
{
  final Map<String, String> data = <String, String>{};
  int refreshCount = 0;

  @override
  Future<String?> readString(String key) async
  {
    return data[key];
  }

  @override
  Future<void> writeString(String key, String value) async
  {
    data[key] = value;
  }

  @override
  Future<void> refreshWidget() async
  {
    refreshCount += 1;
  }
}

class FakeAlarmAdapter implements AlarmGateway
{
  int rescheduleCount = 0;
  int permissionRequestCount = 0;

  @override
  Future<void> rescheduleReminders() async
  {
    rescheduleCount += 1;
  }

  @override
  Future<void> requestNotificationPermission() async
  {
    permissionRequestCount += 1;
  }
}
