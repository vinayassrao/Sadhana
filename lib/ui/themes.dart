import 'package:material_ui/material_ui.dart';

class ThemePalette
{
  final String id;
  final String name;
  final bool isDark;
  final Color background;
  final Color surface;
  final Color text;
  final Color mutedText;
  final Color accent;
  final Color secondaryAccent;
  final Color tertiaryAccent;

  const ThemePalette(
  {
    required this.id,
    required this.name,
    required this.isDark,
    required this.background,
    required this.surface,
    required this.text,
    required this.mutedText,
    required this.accent,
    required this.secondaryAccent,
    required this.tertiaryAccent,
  });

  Map<String, Object> toJson()
  {
    return <String, Object>
    {
      'background': background.toARGB32(),
      'surface': surface.toARGB32(),
      'text': text.toARGB32(),
      'mutedText': mutedText.toARGB32(),
      'accent': accent.toARGB32(),
      'secondaryAccent': secondaryAccent.toARGB32(),
      'tertiaryAccent': tertiaryAccent.toARGB32(),
      'isDark': isDark,
    };
  }

  static ThemePalette fromJson(Object? raw, ThemePalette fallback)
  {
    if (raw is! Map<String, dynamic>)
    {
      return fallback;
    }

    return ThemePalette(
      id: fallback.id,
      name: fallback.name,
      isDark: raw['isDark'] is bool ? raw['isDark'] as bool : fallback.isDark,
      background: _readColor(raw['background'], fallback.background),
      surface: _readColor(raw['surface'], fallback.surface),
      text: _readColor(raw['text'], fallback.text),
      mutedText: _readColor(raw['mutedText'], fallback.mutedText),
      accent: _readColor(raw['accent'], fallback.accent),
      secondaryAccent: _readColor(
        raw['secondaryAccent'],
        fallback.secondaryAccent,
      ),
      tertiaryAccent: _readColor(
        raw['tertiaryAccent'],
        fallback.tertiaryAccent,
      ),
    );
  }
}

Color _readColor(Object? value, Color fallback)
{
  if (value is int)
  {
    return Color(value);
  }
  if (value is String)
  {
    final parsed = int.tryParse(value);
    if (parsed != null)
    {
      return Color(parsed);
    }
  }
  return fallback;
}

const List<ThemePalette> curatedThemes = <ThemePalette>[
  ThemePalette(
    id: 'solar_ember',
    name: 'Solar Ember',
    isDark: true,
    background: Color(0xFF0A0810),
    surface: Color(0xFF1A1426),
    text: Color(0xFFF9F7FC),
    mutedText: Color(0xFFAAA3B4),
    accent: Color(0xFFFF6B35),
    secondaryAccent: Color(0xFFFFB84D),
    tertiaryAccent: Color(0xFFFF3E7F),
  ),
  ThemePalette(
    id: 'electric_iris',
    name: 'Electric Iris',
    isDark: true,
    background: Color(0xFF080914),
    surface: Color(0xFF14162C),
    text: Color(0xFFF7F7FF),
    mutedText: Color(0xFFA3A4BA),
    accent: Color(0xFF8B5CF6),
    secondaryAccent: Color(0xFF38BDF8),
    tertiaryAccent: Color(0xFFEC4899),
  ),
  ThemePalette(
    id: 'porcelain_bloom',
    name: 'Porcelain Bloom',
    isDark: false,
    background: Color(0xFFF7F4F1),
    surface: Color(0xFFFFFFFF),
    text: Color(0xFF181622),
    mutedText: Color(0xFF686572),
    accent: Color(0xFFF43F5E),
    secondaryAccent: Color(0xFFEA580C),
    tertiaryAccent: Color(0xFF9333EA),
  ),
  ThemePalette(
    id: 'jade_sanctuary',
    name: 'Jade Sanctuary',
    isDark: true,
    background: Color(0xFF06110E),
    surface: Color(0xFF0E221C),
    text: Color(0xFFF2FBF6),
    mutedText: Color(0xFFA1B8AC),
    accent: Color(0xFF10B981),
    secondaryAccent: Color(0xFFFBBF24),
    tertiaryAccent: Color(0xFF06B6D4),
  ),
  ThemePalette(
    id: 'glacier_sky',
    name: 'Glacier Sky',
    isDark: false,
    background: Color(0xFFEEF5FB),
    surface: Color(0xFFFFFFFF),
    text: Color(0xFF0F172A),
    mutedText: Color(0xFF526176),
    accent: Color(0xFF2563EB),
    secondaryAccent: Color(0xFF0284C7),
    tertiaryAccent: Color(0xFF7C3AED),
  ),
  ThemePalette(
    id: 'crimson_velvet',
    name: 'Crimson Velvet',
    isDark: true,
    background: Color(0xFF12070C),
    surface: Color(0xFF26101A),
    text: Color(0xFFFFF5F7),
    mutedText: Color(0xFFBFA6AF),
    accent: Color(0xFFF43F5E),
    secondaryAccent: Color(0xFFFBBF24),
    tertiaryAccent: Color(0xFFC026D3),
  ),
  ThemePalette(
    id: 'aurora_lotus',
    name: 'Aurora Lotus',
    isDark: true,
    background: Color(0xFF0D0716),
    surface: Color(0xFF1D1230),
    text: Color(0xFFFBF5FF),
    mutedText: Color(0xFFB5A5C8),
    accent: Color(0xFFE879F9),
    secondaryAccent: Color(0xFF2DD4BF),
    tertiaryAccent: Color(0xFF818CF8),
  ),
  ThemePalette(
    id: 'sandstone_temple',
    name: 'Sandstone Temple',
    isDark: false,
    background: Color(0xFFF6EFE6),
    surface: Color(0xFFFFFDF9),
    text: Color(0xFF241A12),
    mutedText: Color(0xFF76685B),
    accent: Color(0xFFD97706),
    secondaryAccent: Color(0xFFC2410C),
    tertiaryAccent: Color(0xFF92400E),
  ),
  ThemePalette(
    id: 'midnight_ocean',
    name: 'Midnight Ocean',
    isDark: true,
    background: Color(0xFF050E17),
    surface: Color(0xFF0D2033),
    text: Color(0xFFF2F9FF),
    mutedText: Color(0xFF9BB2C5),
    accent: Color(0xFF06B6D4),
    secondaryAccent: Color(0xFF38BDF8),
    tertiaryAccent: Color(0xFF34D399),
  ),
  ThemePalette(
    id: 'sakura_silk',
    name: 'Sakura Silk',
    isDark: false,
    background: Color(0xFFFDF2F6),
    surface: Color(0xFFFFFFFF),
    text: Color(0xFF2A1520),
    mutedText: Color(0xFF795C69),
    accent: Color(0xFFEC4899),
    secondaryAccent: Color(0xFFDB2777),
    tertiaryAccent: Color(0xFF9333EA),
  ),
  ThemePalette(
    id: 'cyber_moss',
    name: 'Cyber Moss',
    isDark: true,
    background: Color(0xFF0B100A),
    surface: Color(0xFF162015),
    text: Color(0xFFF4FAF0),
    mutedText: Color(0xFFA8B69E),
    accent: Color(0xFF84CC16),
    secondaryAccent: Color(0xFF22C55E),
    tertiaryAccent: Color(0xFFF59E0B),
  ),
];

ThemePalette paletteForTheme(String id)
{
  for (final palette in curatedThemes)
  {
    if (palette.id == id)
    {
      return palette;
    }
  }
  return curatedThemes.first;
}

class ThemeSettings
{
  final String themeId;
  final ThemePalette palette;
  final String? photoPath;
  final String? widgetPhotoPath;
  final double scrimOpacity;
  final int glassBlur;

  const ThemeSettings(
  {
    required this.themeId,
    required this.palette,
    this.photoPath,
    this.widgetPhotoPath,
    this.scrimOpacity = 0.52,
    this.glassBlur = 18,
  });

  factory ThemeSettings.initial()
  {
    final palette = curatedThemes.first;
    return ThemeSettings(themeId: palette.id, palette: palette);
  }

  factory ThemeSettings.fromJson(Object? raw)
  {
    if (raw is! Map<String, dynamic>)
    {
      return ThemeSettings.initial();
    }
    final requestedId = raw['themeId'];
    final themeId = requestedId is String ? requestedId : '';
    final fallback = paletteForTheme(themeId);
    final parsedScrim = raw['scrimOpacity'];
    final parsedBlur = raw['glassBlur'];
    final photoPath = raw['photoPath'];
    final widgetPhotoPath = raw['widgetPhotoPath'];
    final isGallery = themeId == 'gallery_photo' &&
        photoPath is String &&
        widgetPhotoPath is String;
    return ThemeSettings(
      themeId: isGallery ? themeId : fallback.id,
      palette: ThemePalette.fromJson(raw, fallback),
      photoPath: isGallery ? photoPath : null,
      widgetPhotoPath: isGallery ? widgetPhotoPath : null,
      scrimOpacity: parsedScrim is num
          ? parsedScrim.toDouble().clamp(0.20, 0.85)
          : 0.52,
      glassBlur: parsedBlur is num
          ? parsedBlur.round().clamp(6, 32)
          : 18,
    );
  }

  bool get usesGalleryPhoto => themeId == 'gallery_photo' &&
      photoPath != null &&
      widgetPhotoPath != null;

  ThemeSettings copyWith(
  {
    String? themeId,
    ThemePalette? palette,
    String? photoPath,
    String? widgetPhotoPath,
    bool clearPhoto = false,
    double? scrimOpacity,
    int? glassBlur,
  })
  {
    return ThemeSettings(
      themeId: themeId ?? this.themeId,
      palette: palette ?? this.palette,
      photoPath: clearPhoto ? null : photoPath ?? this.photoPath,
      widgetPhotoPath:
          clearPhoto ? null : widgetPhotoPath ?? this.widgetPhotoPath,
      scrimOpacity: (scrimOpacity ?? this.scrimOpacity).clamp(0.20, 0.85),
      glassBlur: (glassBlur ?? this.glassBlur).clamp(6, 32),
    );
  }

  Map<String, Object?> toJson()
  {
    return <String, Object?>
    {
      'themeId': themeId,
      'photoPath': photoPath,
      'widgetPhotoPath': widgetPhotoPath,
      'scrimOpacity': scrimOpacity,
      'glassBlur': glassBlur,
      ...palette.toJson(),
    };
  }
}

ThemePalette photoPaletteFromSamples(
  Iterable<Color> samples,
  ThemePalette fallback,
)
{
  final colors = samples.toList(growable: false);
  if (colors.isEmpty)
  {
    return fallback;
  }

  var red = 0.0;
  var green = 0.0;
  var blue = 0.0;
  var vibrant = colors.first;
  var saturation = HSLColor.fromColor(vibrant).saturation;
  for (final color in colors)
  {
    red += color.r;
    green += color.g;
    blue += color.b;
    final candidateSaturation = HSLColor.fromColor(color).saturation;
    if (candidateSaturation > saturation)
    {
      saturation = candidateSaturation;
      vibrant = color;
    }
  }

  final average = Color.fromARGB(
    255,
    (red * 255 / colors.length).round().clamp(0, 255),
    (green * 255 / colors.length).round().clamp(0, 255),
    (blue * 255 / colors.length).round().clamp(0, 255),
  );
  final hsl = HSLColor.fromColor(vibrant);
  final hue = hsl.hue;
  final primary = hsl
      .withSaturation(hsl.saturation.clamp(0.62, 1.0))
      .withLightness(0.68)
      .toColor();
  final secondary = hsl
      .withHue((hue + 48) % 360)
      .withSaturation(0.72)
      .withLightness(0.72)
      .toColor();
  final tertiary = hsl
      .withHue((hue + 158) % 360)
      .withSaturation(0.68)
      .withLightness(0.72)
      .toColor();

  return ThemePalette(
    id: 'gallery_photo',
    name: 'Gallery Photo',
    isDark: true,
    background: Color.lerp(const Color(0xFF090A10), average, 0.12) ??
        const Color(0xFF090A10),
    surface: Color.lerp(const Color(0xFF171821), average, 0.22) ??
        const Color(0xFF171821),
    text: const Color(0xFFFFFFFF),
    mutedText: const Color(0xFFD7D5DF),
    accent: primary,
    secondaryAccent: secondary,
    tertiaryAccent: tertiary,
  );
}

ThemeData themeDataFor(ThemeSettings settings)
{
  final palette = settings.palette;
  final brightness = palette.isDark ? Brightness.dark : Brightness.light;
  final baseScheme = ColorScheme.fromSeed(
    seedColor: palette.accent,
    brightness: brightness,
  );
  return ThemeData(
    useMaterial3: true,
    brightness: brightness,
    scaffoldBackgroundColor: palette.background,
    colorScheme: baseScheme.copyWith(
      primary: palette.accent,
      secondary: palette.secondaryAccent,
      tertiary: palette.tertiaryAccent,
      surface: palette.surface,
      onSurface: palette.text,
      onSurfaceVariant: palette.mutedText,
    ),
    appBarTheme: AppBarTheme(
      backgroundColor: Colors.transparent,
      foregroundColor: palette.text,
      surfaceTintColor: Colors.transparent,
    ),
  );
}
