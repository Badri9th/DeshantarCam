package com.fieldcam.gpsmapcamera.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.fieldcam.gpsmapcamera.model.AccentColorOption
import com.fieldcam.gpsmapcamera.model.ThemeMode

private fun buildDarkPalette(accent: AccentColorOption, amoled: Boolean) = darkColorScheme(
  primary = Color(accent.darkArgb),
  onPrimary = if (accent == AccentColorOption.MONO) Color(0xFF0F172A) else Color(0xFF1A1000),
  primaryContainer = Color(accent.darkArgb).copy(alpha = 0.22f),
  onPrimaryContainer = Color(accent.darkArgb),
  secondary = Color(accent.darkArgb).copy(alpha = 0.85f),
  onSecondary = Color(0xFF1A1000),
  background = if (amoled) Color(0xFF000000) else Color(0xFF0E151D),
  surface = if (amoled) Color(0xFF000000) else Color(0xFF131B25),
  surfaceVariant = if (amoled) Color(0xFF121212) else Color(0xFF1F2A38),
  surfaceContainerLowest = if (amoled) Color(0xFF000000) else Color(0xFF0A1017),
  surfaceContainerLow = if (amoled) Color(0xFF0A0A0A) else Color(0xFF161F2B),
  surfaceContainer = if (amoled) Color(0xFF121212) else Color(0xFF1B2533),
  surfaceContainerHigh = if (amoled) Color(0xFF1A1A1A) else Color(0xFF232F40),
  outline = if (amoled) Color(0xFF333333) else Color(0xFF475569),
  outlineVariant = if (amoled) Color(0xFF242424) else Color(0xFF2C394B),
  onBackground = Color(0xFFF8FAFC),
  onSurface = Color(0xFFF8FAFC),
  onSurfaceVariant = Color(0xFF94A3B8),
)

private fun buildLightPalette(accent: AccentColorOption) = lightColorScheme(
  primary = Color(accent.lightArgb),
  onPrimary = Color.White,
  primaryContainer = Color(accent.lightArgb).copy(alpha = 0.16f),
  onPrimaryContainer = Color(accent.lightArgb),
  secondary = Color(accent.lightArgb).copy(alpha = 0.85f),
  onSecondary = Color.White,
  background = Color(0xFFF4F6F8),
  surface = Color(0xFFFFFFFF),
  surfaceVariant = Color(0xFFE8ECF1),
  surfaceContainerLowest = Color(0xFFFFFFFF),
  surfaceContainerLow = Color(0xFFFFFFFF),
  surfaceContainer = Color(0xFFF8FAFC),
  surfaceContainerHigh = Color(0xFFEDF1F5),
  outline = Color(0xFF94A3B8),
  outlineVariant = Color(0xFFD1D9E2),
  onBackground = Color(0xFF0F172A),
  onSurface = Color(0xFF0F172A),
  onSurfaceVariant = Color(0xFF526071),
)

@Composable
fun GpsMapCameraTheme(
  themeMode: ThemeMode,
  accentColor: AccentColorOption = AccentColorOption.AMBER,
  content: @Composable () -> Unit,
) {
  val isAmoled = themeMode == ThemeMode.AMOLED
  val darkTheme = when (themeMode) {
    ThemeMode.DARK, ThemeMode.AMOLED -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
  }
  MaterialTheme(
    colorScheme = if (darkTheme) buildDarkPalette(accentColor, isAmoled) else buildLightPalette(accentColor),
    content = content,
  )
}
