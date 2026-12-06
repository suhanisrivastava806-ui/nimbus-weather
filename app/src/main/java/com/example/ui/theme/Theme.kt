package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FolioDarkColorScheme = darkColorScheme(
  primary = AmberPrimaryDark,
  onPrimary = AmberOnPrimaryDark,
  primaryContainer = AmberContainerDark,
  onPrimaryContainer = AmberOnContainerDark,
  secondary = TealSecondaryDark,
  onSecondary = TealOnSecondaryDark,
  secondaryContainer = TealContainerDark,
  onSecondaryContainer = TealOnContainerDark,
  background = DarkBackground,
  onBackground = DarkOnBackground,
  surface = DarkSurface,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkOnSurfaceVariant,
  surfaceContainerLow = DarkSurface,
  surfaceContainer = DarkSurfaceVariant,
  surfaceContainerHigh = DarkSurfaceHigh,
  outline = DarkOutline,
  outlineVariant = DarkOutlineVariant,
  error = ErrorDark,
  errorContainer = ErrorContainerDark,
  onErrorContainer = OnErrorContainerDark,
)

private val FolioLightColorScheme = lightColorScheme(
  primary = AmberPrimaryLight,
  onPrimary = AmberOnPrimaryLight,
  primaryContainer = AmberContainerLight,
  onPrimaryContainer = AmberOnContainerLight,
  secondary = TealSecondaryLight,
  onSecondary = TealOnSecondaryLight,
  secondaryContainer = TealContainerLight,
  onSecondaryContainer = TealOnContainerLight,
  background = LightBackground,
  onBackground = LightOnBackground,
  surface = LightSurface,
  onSurface = LightOnSurface,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightOnSurfaceVariant,
  surfaceContainerLow = LightSurface,
  surfaceContainer = LightSurfaceVariant,
  surfaceContainerHigh = LightSurfaceHigh,
  outline = LightOutline,
  outlineVariant = LightOutlineVariant,
  error = ErrorLight,
  errorContainer = ErrorContainerLight,
  onErrorContainer = OnErrorContainerLight,
)

private val FolioShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun FolioTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) FolioDarkColorScheme else FolioLightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = FolioTypography,
    shapes = FolioShapes,
    content = content,
  )
}
