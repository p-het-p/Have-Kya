package com.example.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Indication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.IndusTheme

/**
 * Tactile Design tokens & geometry (kosta4a/tactile-design):
 * - 0.5.dp crisp hairlines
 * - Concentric radii (outer = inner + padding)
 * - Short, quiet motion timings
 */
object TactileTokens {
  val Hairline: Dp = 0.5.dp
  val FocusRing: Dp = 1.dp

  val RadiusChip: Dp = 8.dp
  val RadiusControl: Dp = 10.dp
  val RadiusCard: Dp = 16.dp
  val RadiusPanel: Dp = 18.dp
  val RadiusSheetTop: Dp = 28.dp
  val Pill: Shape = RoundedCornerShape(999.dp)

  const val EnterMs: Int = 150
  const val ExitMs: Int = 120
  const val FadeMs: Int = 200
  const val SheetEnterMs: Int = 320
  const val SheetExitMs: Int = 200

  const val PressScale: Float = 0.97f
  const val CompactPressScale: Float = 0.95f
  const val RowPressScale: Float = 0.985f
}

/**
 * Concentric corner radii: outerRadius = innerRadius + padding
 */
object ConcentricRadii {
  val HeroOuter: Dp = 20.dp
  val HeroPadding: Dp = 14.dp
  val HeroInner: Dp = 6.dp

  val CardOuter: Dp = 16.dp
  val CardPadding: Dp = 12.dp
  val CardInner: Dp = 6.dp

  val SelectionOuter: Dp = 18.dp
  val SelectionPadding: Dp = 12.dp
  val SelectionInner: Dp = 8.dp

  val SheetTop: Dp = 28.dp
  val SheetPanelOuter: Dp = 18.dp
  val SheetPanelPadding: Dp = 10.dp
  val SheetFieldInner: Dp = 10.dp

  val BrowseCardOuter: Dp = 16.dp
  val BrowseCardPadding: Dp = 12.dp
  val BrowseTagInner: Dp = 6.dp
}

/**
 * Detects Android system reduced-motion preference via ANIMATOR_DURATION_SCALE.
 */
@Composable
fun rememberReducedMotion(): Boolean {
  val context = LocalContext.current
  return remember(context) { isReducedMotionEnabled(context) }
}

private fun isReducedMotionEnabled(context: Context): Boolean {
  return runCatching {
    val scale = Settings.Global.getFloat(
      context.contentResolver,
      Settings.Global.ANIMATOR_DURATION_SCALE,
      1f
    )
    scale == 0f
  }.getOrDefault(false)
}

/**
 * Tactile Raised surface (kosta4a/tactile-design):
 * - Light mode: crisp white fill, 0.5.dp fine ring, subtle top highlight, tight neutral drop shadow.
 * - Dark mode: elevated neutral fill (2 steps lighter), 0.5.dp solid outline, tight black drop shadow.
 */
@Composable
fun Modifier.tactileRaised(
  shape: Shape,
  fill: Color = IndusTheme.colors.raised,
  borderColor: Color = IndusTheme.colors.hairline,
  elevation: Dp = 2.5.dp,
  showTopHighlight: Boolean = true,
  borderWidth: Dp = TactileTokens.Hairline
): Modifier {
  val ext = IndusTheme.colors
  val shadowAlpha = if (ext.isDark) 0.55f else 0.14f
  val ambientAlpha = if (ext.isDark) 0.35f else 0.08f
  val highlight = ext.topHighlight
  return this
    .shadow(
      elevation = elevation,
      shape = shape,
      clip = false,
      ambientColor = ext.shadowInk.copy(alpha = ambientAlpha),
      spotColor = ext.shadowInk.copy(alpha = shadowAlpha)
    )
    .clip(shape)
    .background(fill, shape)
    .then(
      if (showTopHighlight) {
        Modifier.drawWithContent {
          drawContent()
          val h = 1.dp.toPx()
          drawLine(
            color = highlight,
            start = Offset(0f, h * 0.5f),
            end = Offset(size.width, h * 0.5f),
            strokeWidth = h
          )
        }
      } else {
        Modifier
      }
    )
    .border(borderWidth, borderColor, shape)
}

/**
 * Tactile Well surface (kosta4a/tactile-design):
 * Recessed sunken surface for input fields, search bars, segmented tracks, and switch tracks.
 */
@Composable
fun Modifier.tactileWell(
  shape: Shape,
  fill: Color = IndusTheme.colors.well,
  borderColor: Color = IndusTheme.colors.hairline,
  borderWidth: Dp = TactileTokens.Hairline,
  innerDepth: Boolean = true
): Modifier {
  val ext = IndusTheme.colors
  val innerTop = ext.innerShadow
  return this
    .clip(shape)
    .background(fill, shape)
    .then(
      if (innerDepth) {
        Modifier.drawWithContent {
          drawContent()
          val bandH = 3.5.dp.toPx()
          drawRect(
            brush = Brush.verticalGradient(
              0f to innerTop,
              1f to Color.Transparent,
              startY = 0f,
              endY = bandH
            )
          )
        }
      } else {
        Modifier
      }
    )
    .border(borderWidth, borderColor, shape)
}

/**
 * Tactile Primary solid object surface:
 * Tight drop shadow + subtle inner specular top edge so solid ink/accent buttons feel pressable.
 */
@Composable
fun Modifier.tactilePrimarySurface(
  shape: Shape,
  fill: Color,
  elevation: Dp = 3.dp
): Modifier {
  val ext = IndusTheme.colors
  val rimColor = Color.White.copy(alpha = if (ext.isDark) 0.16f else 0.18f)
  val borderColor = if (ext.isDark) Color.White.copy(alpha = 0.12f) else fill.copy(alpha = 0.90f)
  return this
    .shadow(
      elevation = elevation,
      shape = shape,
      clip = false,
      ambientColor = ext.shadowInk.copy(alpha = if (ext.isDark) 0.45f else 0.16f),
      spotColor = ext.shadowInk.copy(alpha = if (ext.isDark) 0.65f else 0.24f)
    )
    .clip(shape)
    .background(fill, shape)
    .drawWithContent {
      drawContent()
      val h = 1.dp.toPx()
      drawLine(
        color = rimColor,
        start = Offset(0f, h * 0.5f),
        end = Offset(size.width, h * 0.5f),
        strokeWidth = h
      )
    }
    .border(TactileTokens.Hairline, borderColor, shape)
}

/**
 * Soft, background-adaptive warm shadow for elevated cards without harsh dark outlines.
 */
@Composable
fun Modifier.softCardShadow(
  shape: Shape,
  elevation: Dp = 4.dp,
  useBrandTint: Boolean = false
): Modifier {
  val ext = IndusTheme.colors
  val tint = if (useBrandTint) {
    ext.brandVermilion.copy(alpha = if (ext.isDark) 0.24f else 0.16f)
  } else {
    ext.shadowInk.copy(alpha = if (ext.isDark) 0.48f else 0.12f)
  }
  return this.shadow(
    elevation = elevation,
    shape = shape,
    clip = false,
    ambientColor = tint.copy(alpha = tint.alpha * 0.65f),
    spotColor = tint
  )
}

/**
 * Interruptible tactile press-down squeeze honoring reduced motion.
 */
fun Modifier.tactilePressScale(
  interactionSource: MutableInteractionSource,
  pressedScale: Float = TactileTokens.PressScale,
  enabled: Boolean = true
): Modifier = composed {
  val reducedMotion = rememberReducedMotion()
  val isPressed by interactionSource.collectIsPressedAsState()
  val target = if (enabled && isPressed && !reducedMotion) pressedScale else 1f
  val scale by animateFloatAsState(
    targetValue = target,
    animationSpec = if (reducedMotion) {
      spring(stiffness = Spring.StiffnessHigh)
    } else if (isPressed) {
      spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
    } else {
      spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
    },
    label = "tactile_press_scale"
  )
  this.graphicsLayer {
    scaleX = scale
    scaleY = scale
  }
}

/**
 * Convenience clickable combining Material ripple with interruptible tactile squeeze.
 */
fun Modifier.tactileClickable(
  enabled: Boolean = true,
  pressedScale: Float = TactileTokens.PressScale,
  boundedRipple: Boolean = true,
  onClick: () -> Unit
): Modifier = composed {
  val interactionSource = remember { MutableInteractionSource() }
  val ind: Indication = ripple(bounded = boundedRipple)
  this
    .tactilePressScale(interactionSource = interactionSource, pressedScale = pressedScale, enabled = enabled)
    .clickable(
      interactionSource = interactionSource,
      indication = ind,
      enabled = enabled,
      onClick = onClick
    )
}
