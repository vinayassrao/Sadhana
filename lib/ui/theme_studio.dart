import 'dart:io';
import 'dart:ui' as ui;

import 'package:material_ui/material_ui.dart';

import '../ports.dart';
import '../store.dart';
import 'themes.dart';

class ThemeStudioSheet extends StatefulWidget
{
  final RoutineStore store;
  final GalleryPhotoGateway photoGateway;

  const ThemeStudioSheet(
  {
    super.key,
    required this.store,
    required this.photoGateway,
  });

  @override
  State<ThemeStudioSheet> createState() => _ThemeStudioSheetState();
}

class _ThemeStudioSheetState extends State<ThemeStudioSheet>
{
  late ThemeSettings _settings = widget.store.themeSettings;
  bool _busy = false;
  String? _error;

  Future<void> _applySettings(ThemeSettings settings) async
  {
    setState(()
    {
      _settings = settings;
      _error = null;
    });
    try
    {
      await widget.store.updateThemeSettings(settings);
    }
    catch (error)
    {
      if (mounted)
      {
        setState(()
        {
          _error = 'Theme settings could not be saved: $error';
        });
      }
    }
  }

  void _previewSettings(ThemeSettings settings)
  {
    setState(()
    {
      _settings = settings;
      _error = null;
    });
    widget.store.previewThemeSettings(settings);
  }

  Future<void> _pickPhoto() async
  {
    setState(()
    {
      _busy = true;
      _error = null;
    });
    try
    {
      final asset = await widget.photoGateway.pickGalleryPhoto();
      if (asset == null || !mounted)
      {
        return;
      }
      final imageBytes = await File(asset.photoPath).readAsBytes();
      final codec = await ui.instantiateImageCodec(
        imageBytes,
        targetWidth: 512,
        targetHeight: 512,
      );
      final frame = await codec.getNextFrame();
      try
      {
        final samples = await _sampleImage(frame.image);
        final palette = photoPaletteFromSamples(samples, _settings.palette);
        await _applySettings(
          ThemeSettings(
            themeId: 'gallery_photo',
            palette: palette,
            photoPath: asset.photoPath,
            widgetPhotoPath: asset.widgetPhotoPath,
            scrimOpacity: _settings.scrimOpacity,
            glassBlur: _settings.glassBlur,
          ),
        );
      }
      finally
      {
        frame.image.dispose();
        codec.dispose();
      }
    }
    catch (error)
    {
      if (mounted)
      {
        setState(()
        {
          _error = 'Photo theme could not be loaded: $error';
        });
      }
    }
    finally
    {
      if (mounted)
      {
        setState(()
        {
          _busy = false;
        });
      }
    }
  }

  Future<List<Color>> _sampleImage(ui.Image image) async
  {
    final data = await image.toByteData(format: ui.ImageByteFormat.rawRgba);
    if (data == null)
    {
      throw StateError('The selected photo could not be sampled');
    }
    final pixels = data.buffer.asUint8List(
      data.offsetInBytes,
      data.lengthInBytes,
    );
    final samples = <Color>[];
    final xStep = (image.width / 14).ceil().clamp(1, image.width);
    final yStep = (image.height / 14).ceil().clamp(1, image.height);
    for (var y = 0; y < image.height; y += yStep)
    {
      for (var x = 0; x < image.width; x += xStep)
      {
        final offset = (y * image.width + x) * 4;
        samples.add(
          Color.fromARGB(
            pixels[offset + 3],
            pixels[offset],
            pixels[offset + 1],
            pixels[offset + 2],
          ),
        );
      }
    }
    return samples;
  }

  Future<void> _removePhoto() async
  {
    final photoPath = _settings.photoPath;
    final widgetPhotoPath = _settings.widgetPhotoPath;
    if (photoPath == null || widgetPhotoPath == null)
    {
      return;
    }
    setState(()
    {
      _busy = true;
      _error = null;
    });
    try
    {
      await widget.photoGateway.deleteGalleryPhoto(
        GalleryPhotoAsset(
          photoPath: photoPath,
          widgetPhotoPath: widgetPhotoPath,
        ),
      );
      await _applySettings(
        ThemeSettings(
          themeId: paletteForTheme('solar_ember').id,
          palette: paletteForTheme('solar_ember'),
          scrimOpacity: _settings.scrimOpacity,
          glassBlur: _settings.glassBlur,
        ),
      );
    }
    catch (error)
    {
      if (mounted)
      {
        setState(()
        {
          _error = 'Photo theme could not be removed: $error';
        });
      }
    }
    finally
    {
      if (mounted)
      {
        setState(()
        {
          _busy = false;
        });
      }
    }
  }

  @override
  Widget build(BuildContext context)
  {
    final palette = _settings.palette;
    return SafeArea(
      child: Padding(
        padding: const EdgeInsets.fromLTRB(20, 12, 20, 20),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: <Widget>[
            Center(
              child: Container(
                width: 38,
                height: 4,
                decoration: BoxDecoration(
                  color: palette.mutedText.withValues(alpha: 0.45),
                  borderRadius: BorderRadius.circular(4),
                ),
              ),
            ),
            const SizedBox(height: 18),
            Row(
              children: <Widget>[
                Expanded(
                  child: Text(
                    'Theme & Photo Studio',
                    style: Theme.of(context).textTheme.titleLarge?.copyWith(
                          fontWeight: FontWeight.w800,
                        ),
                  ),
                ),
                if (_busy)
                  const SizedBox(
                    width: 20,
                    height: 20,
                    child: CircularProgressIndicator(strokeWidth: 2),
                  ),
              ],
            ),
            const SizedBox(height: 14),
            Flexible(
              child: SingleChildScrollView(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: <Widget>[
                    GridView.builder(
                      shrinkWrap: true,
                      physics: const NeverScrollableScrollPhysics(),
                      itemCount: curatedThemes.length,
                      gridDelegate:
                          const SliverGridDelegateWithFixedCrossAxisCount(
                        crossAxisCount: 3,
                        crossAxisSpacing: 9,
                        mainAxisSpacing: 9,
                        childAspectRatio: 1.48,
                      ),
                      itemBuilder: (context, index)
                      {
                        final theme = curatedThemes[index];
                        final selected = _settings.themeId == theme.id;
                        return InkWell(
                          borderRadius: BorderRadius.circular(14),
                          onTap: _busy
                              ? null
                              : () => _applySettings(
                                    ThemeSettings(
                                      themeId: theme.id,
                                      palette: theme,
                                      scrimOpacity: _settings.scrimOpacity,
                                      glassBlur: _settings.glassBlur,
                                    ),
                                  ),
                          child: AnimatedContainer(
                            duration: const Duration(milliseconds: 180),
                            padding: const EdgeInsets.all(9),
                            decoration: BoxDecoration(
                              color: theme.surface,
                              borderRadius: BorderRadius.circular(14),
                              border: Border.all(
                                color: selected
                                    ? theme.accent
                                    : theme.mutedText.withValues(alpha: 0.3),
                                width: selected ? 2 : 1,
                              ),
                            ),
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              mainAxisAlignment: MainAxisAlignment.spaceBetween,
                              children: <Widget>[
                                Row(
                                  children: <Widget>[
                                    for (final color in <Color>[
                                      theme.accent,
                                      theme.secondaryAccent,
                                      theme.tertiaryAccent,
                                    ])
                                      Container(
                                        width: 10,
                                        height: 10,
                                        margin: const EdgeInsets.only(right: 4),
                                        decoration: BoxDecoration(
                                          color: color,
                                          shape: BoxShape.circle,
                                        ),
                                      ),
                                  ],
                                ),
                                Text(
                                  theme.name,
                                  maxLines: 1,
                                  overflow: TextOverflow.ellipsis,
                                  style: TextStyle(
                                    color: theme.text,
                                    fontSize: 10,
                                    fontWeight: FontWeight.w700,
                                  ),
                                ),
                              ],
                            ),
                          ),
                        );
                      },
                    ),
                    const SizedBox(height: 12),
                    OutlinedButton.icon(
                      onPressed: _busy ? null : _pickPhoto,
                      icon: const Icon(Icons.photo_library_outlined),
                      label: Text(
                        _settings.usesGalleryPhoto
                            ? 'Choose another photo'
                            : 'Use a gallery photo',
                      ),
                    ),
                    if (_settings.usesGalleryPhoto) ...<Widget>[
                      const SizedBox(height: 12),
                      Text(
                        'Photo Scrim Contrast · '
                        '${(_settings.scrimOpacity * 100).round()}%',
                      ),
                      Slider(
                        min: 0.20,
                        max: 0.85,
                        value: _settings.scrimOpacity,
                        onChanged: _busy
                            ? null
                            : (value)
                            {
                              _previewSettings(
                                _settings.copyWith(scrimOpacity: value),
                              );
                            },
                        onChangeEnd: (value)
                        {
                          _applySettings(
                            _settings.copyWith(scrimOpacity: value),
                          );
                        },
                      ),
                    ],
                    const SizedBox(height: 4),
                    Text('Surface Glass Blur · ${_settings.glassBlur}'),
                    Slider(
                      min: 6,
                      max: 32,
                      divisions: 26,
                      value: _settings.glassBlur.toDouble(),
                      onChanged: _busy
                          ? null
                          : (value)
                          {
                            _previewSettings(
                              _settings.copyWith(glassBlur: value.round()),
                            );
                          },
                      onChangeEnd: (value)
                      {
                        _applySettings(
                          _settings.copyWith(glassBlur: value.round()),
                        );
                      },
                    ),
                    if (_settings.usesGalleryPhoto)
                      TextButton.icon(
                        onPressed: _busy ? null : _removePhoto,
                        icon: const Icon(Icons.delete_outline),
                        label: const Text('Remove Photo'),
                      ),
                    if (_error != null)
                      Padding(
                        padding: const EdgeInsets.only(top: 8),
                        child: Text(
                          _error ?? 'Theme operation failed',
                          style: TextStyle(color: Theme.of(context).colorScheme.error),
                        ),
                      ),
                  ],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
