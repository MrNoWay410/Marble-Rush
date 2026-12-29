package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MarbleRushColorScheme = darkColorScheme(
  primary = GoldAccent,
  onPrimary = ArenaVoid,
  primaryContainer = ArenaElevated,
  onPrimaryContainer = GoldBright,
  secondary = ElectricCyan,
  onSecondary = ArenaVoid,
  secondaryContainer = ArenaElevated,
  onSecondaryContainer = ElectricCyan,
  tertiary = TurboLime,
  onTertiary = ArenaVoid,
  error = BombCrimson,
  onError = TextPrimary,
  background = ArenaVoid,
  onBackground = TextPrimary,
  surface = ArenaSurface,
  onSurface = TextPrimary,
  surfaceVariant = ArenaElevated,
  onSurfaceVariant = TextSecondary,
  outline = ArenaOutline,
  outlineVariant = ArenaOutline.copy(alpha = 0.45f),
)

private val AppShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MarbleRushTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = MarbleRushColorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
