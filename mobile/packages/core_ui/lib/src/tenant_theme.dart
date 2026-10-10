import 'package:flutter/material.dart';
import 'package:core_domain/core_domain.dart';

Color hexToColor(String hexString) {
  final buffer = StringBuffer();
  if (hexString.length == 6 || hexString.length == 7) buffer.write('ff');
  buffer.write(hexString.replaceFirst('#', ''));
  return Color(int.parse(buffer.toString(), radix: 16));
}

class TenantTheme {
  final TenantConfig config;
  final Color primaryColor;
  final Color accentColor;

  TenantTheme({required this.config})
      : primaryColor = hexToColor(config.primaryColorHex),
        accentColor = hexToColor(config.accentColorHex);

  ThemeData toThemeData({bool isDark = false}) {
    final baseColorScheme = isDark
        ? ColorScheme.dark(
            primary: primaryColor,
            secondary: accentColor,
            surface: const Color(0xFF1E293B),
            surfaceContainerLowest: const Color(0xFF0F172A),
          )
        : ColorScheme.light(
            primary: primaryColor,
            secondary: accentColor,
            surface: Colors.white,
            surfaceContainerLowest: const Color(0xFFF8FAFC),
          );

    return ThemeData(
      useMaterial3: true,
      colorScheme: baseColorScheme,
      scaffoldBackgroundColor: isDark ? const Color(0xFF0A0F1D) : const Color(0xFFF8FAFC),
      fontFamily: 'Outfit',
      textTheme: const TextTheme(
        bodyLarge: TextStyle(fontSize: 16.0, fontWeight: FontWeight.normal),
        bodyMedium: TextStyle(fontSize: 15.0, fontWeight: FontWeight.normal),
        titleMedium: TextStyle(fontSize: 17.0, fontWeight: FontWeight.w600),
        titleLarge: TextStyle(fontSize: 20.0, fontWeight: FontWeight.bold),
      ),
      elevatedButtonTheme: ElevatedButtonThemeData(
        style: ElevatedButton.styleFrom(
          minimumSize: const Size(double.infinity, 48.0), // Min 48dp tap target
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(12.0),
          ),
          textStyle: const TextStyle(
            fontSize: 16.0,
            fontWeight: FontWeight.bold,
          ),
        ),
      ),
      inputDecorationTheme: InputDecorationTheme(
        contentPadding: const EdgeInsets.symmetric(horizontal: 16.0, vertical: 16.0),
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(12.0),
        ),
      ),
    );
  }
}
