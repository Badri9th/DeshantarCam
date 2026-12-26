package com.fieldcam.gpsmapcamera.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.fieldcam.gpsmapcamera.model.AccentColorOption
import com.fieldcam.gpsmapcamera.model.ThemeMode

private fun buildDarkPalette(accent: AccentColorOption, amoled: Boolean): androidx.compose.material3.ColorScheme {
  val bg = if (amoled) Color(0xFF000000) else Color(0xFF0E151D)
  val primaryCol = Color(accent.darkArgb)
  // High-contrast opaque dark-tinted container & crisp bright icon color (zero faded same-hue muddy icons!)
  val containerCol = if (accent == AccentColorOption.MONO) {
    Color(0xFF262A30)
  } else {
    lerp(bg, primaryCol, 0.22f)
  }
  val onContainerCol = if (accent == AccentColorOption.MONO) {
    Color(0xFFFFFFFF)
  } else {
    lerp(primaryCol, Color.White, 0.35f)
  }
  val onPrimaryCol = if (accent == AccentColorOption.MONO) Color(0xFF0F172A) else Color(0xFF1A1000)

  return darkColorScheme(
    primary = primaryCol,
    onPrimary = onPrimaryCol,
    primaryContainer = containerCol,
    onPrimaryContainer = onContainerCol,
    secondary = lerp(primaryCol, Color.White, 0.2f),
    onSecondary = onPrimaryCol,
    background = bg,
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
}

private fun buildLightPalette(accent: AccentColorOption): androidx.compose.material3.ColorScheme {
  val primaryCol = Color(accent.lightArgb)
  val containerCol = if (accent == AccentColorOption.MONO) {
    Color(0xFFE2E8F0)
  } else {
    lerp(Color.White, primaryCol, 0.16f)
  }
  val onContainerCol = if (accent == AccentColorOption.MONO) {
    Color(0xFF0F172A)
  } else {
    lerp(primaryCol, Color.Black, 0.30f)
  }

  return lightColorScheme(
    primary = primaryCol,
    onPrimary = Color.White,
    primaryContainer = containerCol,
    onPrimaryContainer = onContainerCol,
    secondary = lerp(primaryCol, Color.Black, 0.12f),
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
}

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
