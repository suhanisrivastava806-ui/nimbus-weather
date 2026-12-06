package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val NimbusAtmosphericColorScheme =
  darkColorScheme(
    primary = SkyHorizon,
    onPrimary = Color(0xFF041E3A),
    primaryContainer = Color(0xFF153866),
    onPrimaryContainer = Color(0xFFD6E9FF),
    secondary = WindMint,
    onSecondary = Color(0xFF03291E),
    secondaryContainer = Color(0xFF113E36),
    onSecondaryContainer = Color(0xFFC5F9E7),
    tertiary = UvAmber,
    onTertiary = Color(0xFF332100),
    background = TwilightDeep,
    onBackground = Color(0xFFF3F7FF),
    surface = TwilightSurface,
    onSurface = Color(0xFFF3F7FF),
    surfaceVariant = TwilightCard,
    onSurfaceVariant = Color(0xFFB5C5E0),
    outline = Color(0x33FFFFFF),
    outlineVariant = Color(0x1FFFFFFF),
    error = Color(0xFFFF7A7A),
    onError = Color(0xFF420606),
  )

@Composable
fun NimbusTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = NimbusAtmosphericColorScheme,
    typography = NimbusTypography,
    content = content,
  )
}
