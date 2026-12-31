package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class IndusExtendedColors(
  val brandVermilion: Color,
  val brandGlow: Color,
  val surfaceMuted: Color,
  val border: Color,
  val borderStrong: Color,
  val controlBorder: Color,
  val inkMuted: Color,
  val clash: Color,
  val clashBg: Color,
  val clashBorder: Color,
  val liveGreen: Color,
  val liveGreenBg: Color,
  val emeraldBorder: Color,
  val liveDotBlue: Color,
  val amber: Color,
  val amberBg: Color,
  val amberBorder: Color,
  val dotMatrix: Color,
  val floatingPillBg: Color,
  val floatingPillActive: Color,
  val shimmerBase: Color,
  val shimmerHighlight: Color,
  val ground: Color,
  val panel: Color,
  val raised: Color,
  val well: Color,
  val overlay: Color,
  val hairline: Color,
  val hairlineStrong: Color,
  val topHighlight: Color,
  val innerShadow: Color,
  val shadowInk: Color,
  val isDark: Boolean
)

val LocalIndusColors = staticCompositionLocalOf {
  IndusExtendedColors(
    brandVermilion = BrandVermilion,
    brandGlow = BrandVermilion.copy(alpha = 0.22f),
    surfaceMuted = LightSurfaceContainerHigh,
    border = LightOutline,
    borderStrong = LightOutlineVariant,
    controlBorder = LightControlBorder,
    inkMuted = LightInkMuted,
    clash = LightError,
    clashBg = LightErrorContainer,
    clashBorder = LightErrorBorder,
    liveGreen = LightEmerald,
    liveGreenBg = LightEmeraldContainer,
    emeraldBorder = LightEmeraldBorder,
    liveDotBlue = BrandVermilion,
    amber = LightTertiary,
    amberBg = LightTertiaryContainer,
    amberBorder = LightAmberBorder,
    dotMatrix = LightDotMatrix,
    floatingPillBg = LightFloatingPillBg,
    floatingPillActive = LightFloatingPillActive,
    shimmerBase = LightShimmerBase,
    shimmerHighlight = LightShimmerHighlight,
    ground = LightGround,
    panel = LightPanel,
    raised = LightRaised,
    well = LightWell,
    overlay = LightOverlay,
    hairline = LightHairline,
    hairlineStrong = LightHairlineStrong,
    topHighlight = LightTopHighlight,
    innerShadow = LightInnerShadow,
    shadowInk = LightShadowInk,
    isDark = false
  )
}

private val LightColorScheme = lightColorScheme(
  primary = LightPrimary,
  onPrimary = LightOnPrimary,
  primaryContainer = LightPrimaryContainer,
  onPrimaryContainer = LightOnPrimaryContainer,
  secondary = LightSecondary,
  onSecondary = LightOnSecondary,
  secondaryContainer = LightSecondaryContainer,
  onSecondaryContainer = LightOnSecondaryContainer,
  tertiary = LightTertiary,
  onTertiary = LightOnTertiary,
  tertiaryContainer = LightTertiaryContainer,
  onTertiaryContainer = LightOnTertiaryContainer,
  background = LightGround,
  onBackground = LightOnSurface,
  surface = LightGround,
  onSurface = LightOnSurface,
  surfaceVariant = LightRaised,
  onSurfaceVariant = LightOnSurfaceVariant,
  surfaceContainerLowest = LightSurfaceContainerLowest,
  surfaceContainerLow = LightSurfaceContainerLow,
  surfaceContainer = LightSurfaceContainer,
  surfaceContainerHigh = LightSurfaceContainerHigh,
  surfaceContainerHighest = LightSurfaceContainerHighest,
  outline = LightOutline,
  outlineVariant = LightOutlineVariant,
  error = LightError,
  onError = LightOnError,
  errorContainer = LightErrorContainer,
  onErrorContainer = LightOnErrorContainer
)

private val DarkColorScheme = darkColorScheme(
  primary = DarkPrimary,
  onPrimary = DarkOnPrimary,
  primaryContainer = DarkPrimaryContainer,
  onPrimaryContainer = DarkOnPrimaryContainer,
  secondary = DarkSecondary,
  onSecondary = DarkOnSecondary,
  secondaryContainer = DarkSecondaryContainer,
  onSecondaryContainer = DarkOnSecondaryContainer,
  tertiary = DarkTertiary,
  onTertiary = DarkOnTertiary,
  tertiaryContainer = DarkTertiaryContainer,
  onTertiaryContainer = DarkOnTertiaryContainer,
  background = DarkGround,
  onBackground = DarkOnSurface,
  surface = DarkGround,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkRaised,
  onSurfaceVariant = DarkOnSurfaceVariant,
  surfaceContainerLowest = DarkSurfaceContainerLowest,
  surfaceContainerLow = DarkSurfaceContainerLow,
  surfaceContainer = DarkSurfaceContainer,
  surfaceContainerHigh = DarkSurfaceContainerHigh,
  surfaceContainerHighest = DarkSurfaceContainerHighest,
  outline = DarkOutline,
  outlineVariant = DarkOutlineVariant,
  error = DarkError,
  onError = DarkOnError,
  errorContainer = DarkErrorContainer,
  onErrorContainer = DarkOnErrorContainer
)

private val AppShapes = Shapes(
  extraSmall = RoundedCornerShape(6.dp),
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun IndusTimetableTheme(
  darkTheme: Boolean = false,
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit
) {
  val context = LocalContext.current
  val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
  val colorScheme = when {
    useDynamic && darkTheme -> dynamicDarkColorScheme(context)
    useDynamic -> dynamicLightColorScheme(context)
    darkTheme -> DarkColorScheme
    else -> LightColorScheme
  }

  val extended = if (useDynamic) {
    IndusExtendedColors(
      brandVermilion = colorScheme.primary,
      brandGlow = colorScheme.primary.copy(alpha = if (darkTheme) 0.28f else 0.20f),
      surfaceMuted = colorScheme.surfaceContainerHigh,
      border = colorScheme.outlineVariant.copy(alpha = 0.72f),
      borderStrong = colorScheme.outline,
      controlBorder = colorScheme.outline,
      inkMuted = colorScheme.onSurfaceVariant,
      clash = colorScheme.error,
      clashBg = colorScheme.errorContainer,
      clashBorder = colorScheme.error.copy(alpha = 0.35f),
      liveGreen = if (darkTheme) DarkEmerald else LightEmerald,
      liveGreenBg = if (darkTheme) DarkEmeraldContainer else LightEmeraldContainer,
      emeraldBorder = if (darkTheme) DarkEmeraldBorder else LightEmeraldBorder,
      liveDotBlue = colorScheme.primary,
      amber = if (darkTheme) DarkTertiary else LightTertiary,
      amberBg = if (darkTheme) DarkTertiaryContainer else LightTertiaryContainer,
      amberBorder = if (darkTheme) DarkAmberBorder else LightAmberBorder,
      dotMatrix = colorScheme.outlineVariant.copy(alpha = 0.42f),
      floatingPillBg = colorScheme.surfaceContainerLow.copy(alpha = 0.94f),
      floatingPillActive = colorScheme.primaryContainer,
      shimmerBase = colorScheme.surfaceContainer,
      shimmerHighlight = colorScheme.surfaceContainerHighest,
      ground = colorScheme.background,
      panel = colorScheme.surfaceContainerLow,
      raised = if (darkTheme) colorScheme.surfaceContainerHigh else Color.White,
      well = if (darkTheme) colorScheme.surfaceContainerLowest else colorScheme.surfaceContainerHigh,
      overlay = if (darkTheme) colorScheme.surfaceContainer else Color(0xFFFCFBFA),
      hairline = colorScheme.onBackground.copy(alpha = 0.10f),
      hairlineStrong = colorScheme.onBackground.copy(alpha = 0.17f),
      topHighlight = Color.White.copy(alpha = if (darkTheme) 0.09f else 0.78f),
      innerShadow = Color.Black.copy(alpha = if (darkTheme) 0.42f else 0.08f),
      shadowInk = if (darkTheme) Color.Black else Color(0xFF14110F),
      isDark = darkTheme
    )
  } else if (darkTheme) {
    IndusExtendedColors(
      brandVermilion = BrandVermilion,
      brandGlow = BrandVermilion.copy(alpha = 0.26f),
      surfaceMuted = DarkSurfaceContainerHigh,
      border = DarkOutline,
      borderStrong = DarkOutlineVariant,
      controlBorder = DarkControlBorder,
      inkMuted = DarkInkMuted,
      clash = DarkError,
      clashBg = DarkErrorContainer,
      clashBorder = DarkErrorBorder,
      liveGreen = DarkEmerald,
      liveGreenBg = DarkEmeraldContainer,
      emeraldBorder = DarkEmeraldBorder,
      liveDotBlue = BrandVermilion,
      amber = DarkTertiary,
      amberBg = DarkTertiaryContainer,
      amberBorder = DarkAmberBorder,
      dotMatrix = DarkDotMatrix,
      floatingPillBg = DarkFloatingPillBg,
      floatingPillActive = DarkFloatingPillActive,
      shimmerBase = DarkShimmerBase,
      shimmerHighlight = DarkShimmerHighlight,
      ground = DarkGround,
      panel = DarkPanel,
      raised = DarkRaised,
      well = DarkWell,
      overlay = DarkOverlay,
      hairline = DarkHairline,
      hairlineStrong = DarkHairlineStrong,
      topHighlight = DarkTopHighlight,
      innerShadow = DarkInnerShadow,
      shadowInk = DarkShadowInk,
      isDark = true
    )
  } else {
    IndusExtendedColors(
      brandVermilion = BrandVermilion,
      brandGlow = BrandVermilion.copy(alpha = 0.20f),
      surfaceMuted = LightSurfaceContainerHigh,
      border = LightOutline,
      borderStrong = LightOutlineVariant,
      controlBorder = LightControlBorder,
      inkMuted = LightInkMuted,
      clash = LightError,
      clashBg = LightErrorContainer,
      clashBorder = LightErrorBorder,
      liveGreen = LightEmerald,
      liveGreenBg = LightEmeraldContainer,
      emeraldBorder = LightEmeraldBorder,
      liveDotBlue = BrandVermilion,
      amber = LightTertiary,
      amberBg = LightTertiaryContainer,
      amberBorder = LightAmberBorder,
      dotMatrix = LightDotMatrix,
      floatingPillBg = LightFloatingPillBg,
      floatingPillActive = LightFloatingPillActive,
      shimmerBase = LightShimmerBase,
      shimmerHighlight = LightShimmerHighlight,
      ground = LightGround,
      panel = LightPanel,
      raised = LightRaised,
      well = LightWell,
      overlay = LightOverlay,
      hairline = LightHairline,
      hairlineStrong = LightHairlineStrong,
      topHighlight = LightTopHighlight,
      innerShadow = LightInnerShadow,
      shadowInk = LightShadowInk,
      isDark = false
    )
  }

  CompositionLocalProvider(LocalIndusColors provides extended) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AppTypography,
      shapes = AppShapes,
      content = content
    )
  }
}

object IndusTheme {
  val colors: IndusExtendedColors
    @Composable get() = LocalIndusColors.current
}
