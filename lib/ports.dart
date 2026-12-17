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

class GalleryPhotoAsset
{
  final String photoPath;
  final String widgetPhotoPath;

  const GalleryPhotoAsset(
  {
    required this.photoPath,
    required this.widgetPhotoPath,
  });
}

abstract interface class GalleryPhotoGateway
{
  Future<GalleryPhotoAsset?> pickGalleryPhoto();

  Future<void> deleteGalleryPhoto(GalleryPhotoAsset asset);
}
