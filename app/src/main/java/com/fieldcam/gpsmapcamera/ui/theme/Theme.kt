package com.fieldcam.gpsmapcamera.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.fieldcam.gpsmapcamera.model.ThemeMode

private val DarkPalette = darkColorScheme(
  primary = Color(0xFFFFA726),
  onPrimary = Color(0xFF1F1200),
  primaryContainer = Color(0xFF3E290A),
  onPrimaryContainer = Color(0xFFFFE0B2),
  secondary = Color(0xFFFFD166),
  onSecondary = Color(0xFF261900),
  background = Color(0xFF0E151D),
  surface = Color(0xFF131B25),
  surfaceVariant = Color(0xFF1F2A38),
  surfaceContainerLowest = Color(0xFF0A1017),
  surfaceContainerLow = Color(0xFF161F2B),
  surfaceContainer = Color(0xFF1B2533),
  surfaceContainerHigh = Color(0xFF232F40),
  outline = Color(0xFF475569),
  outlineVariant = Color(0xFF2C394B),
  onBackground = Color(0xFFF8FAFC),
  onSurface = Color(0xFFF8FAFC),
  onSurfaceVariant = Color(0xFF94A3B8),
)

private val LightPalette = lightColorScheme(
  primary = Color(0xFFD97706),
  onPrimary = Color.White,
  primaryContainer = Color(0xFFFEF3C7),
  onPrimaryContainer = Color(0xFF78350F),
  secondary = Color(0xFFB45309),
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
  content: @Composable () -> Unit,
) {
  val darkTheme = when (themeMode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
  }
  MaterialTheme(
    colorScheme = if (darkTheme) DarkPalette else LightPalette,
    content = content,
  )
}
