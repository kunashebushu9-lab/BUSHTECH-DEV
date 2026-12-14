package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BushBotDarkColorScheme = darkColorScheme(
  primary = ElectricEmerald,
  onPrimary = Color(0xFF042416),
  primaryContainer = DeepEmeraldContainer,
  onPrimaryContainer = MintGlow,
  secondary = AmberSpark,
  onSecondary = Color(0xFF2B1800),
  secondaryContainer = DeepAmberContainer,
  onSecondaryContainer = WarmGoldText,
  tertiary = CircuitCyan,
  onTertiary = Color(0xFF00242A),
  background = ObsidianForest,
  onBackground = MintInk,
  surface = SlateForge,
  onSurface = MintInk,
  surfaceVariant = CardMoss,
  onSurfaceVariant = MutedSage,
  surfaceContainerLowest = ObsidianForest,
  surfaceContainerLow = SlateForge,
  surfaceContainer = CardMoss,
  surfaceContainerHigh = ElevatedMoss,
  surfaceContainerHighest = Color(0xFF243A32),
  outline = MossOutline,
  outlineVariant = MossDivider,
  error = ForgeError,
  onError = Color(0xFF2D0000)
)

private val BushBotLightColorScheme = lightColorScheme(
  primary = RichForestEmerald,
  onPrimary = PureWhite,
  primaryContainer = SoftEmeraldContainer,
  onPrimaryContainer = Color(0xFF002112),
  secondary = WarmCopper,
  onSecondary = PureWhite,
  secondaryContainer = SoftCopperContainer,
  onSecondaryContainer = Color(0xFF321800),
  tertiary = Color(0xFF006876),
  onTertiary = PureWhite,
  background = MineralIvory,
  onBackground = DeepForestInk,
  surface = PureWhite,
  onSurface = DeepForestInk,
  surfaceVariant = SoftMintSurface,
  onSurfaceVariant = LightMutedSage,
  surfaceContainerLowest = PureWhite,
  surfaceContainerLow = Color(0xFFF7FBF9),
  surfaceContainer = SoftMintSurface,
  surfaceContainerHigh = Color(0xFFD9EAE1),
  surfaceContainerHighest = Color(0xFFCFE3D8),
  outline = LightSageOutline,
  outlineVariant = Color(0xFFD6E5DD),
  error = Color(0xFFBA1A1A),
  onError = PureWhite
)

private val BushBotShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BushBotTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit
) {
  val colorScheme = if (darkTheme) BushBotDarkColorScheme else BushBotLightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = BushBotShapes,
    content = content
  )
}
