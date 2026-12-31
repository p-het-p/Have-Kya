package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppIconStyle
import com.example.data.BlockCategory
import com.example.data.ClassType
import com.example.data.ScheduleBlock
import com.example.ui.theme.IndusTheme
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.RoomCodeStyle
import com.example.ui.theme.SfProTextFamily
import com.example.viewmodel.MainTab
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun EditorialHeader(
  title: String,
  eyebrow: String,
  modifier: Modifier = Modifier,
  eyebrowColor: Color = IndusTheme.colors.inkMuted,
  trailingContent: @Composable () -> Unit = {
    EditorialWireframeGlobe(modifier = Modifier.size(40.dp))
  }
) {
  val ext = IndusTheme.colors
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 14.dp, bottom = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.weight(1f)
      )
      Spacer(modifier = Modifier.width(14.dp))
      trailingContent()
    }
    HorizontalDivider(color = ext.hairlineStrong, thickness = TactileTokens.Hairline)
    if (eyebrow.isNotBlank()) {
      Text(
        text = eyebrow,
        style = MonoCodeStyle.copy(letterSpacing = 0.2.sp),
        color = eyebrowColor,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 10.dp)
      )
    }
  }
}

@Composable
fun EditorialWireframeGlobe(
  modifier: Modifier = Modifier,
  progress: Float? = null
) {
  val primary = MaterialTheme.colorScheme.primary
  val ringColor = IndusTheme.colors.inkMuted
  Canvas(modifier = modifier) {
    val strokePx = 0.8.dp.toPx()
    val r = (size.minDimension / 2f) - strokePx * 2f
    val cx = size.width / 2f
    val cy = size.height / 2f
    drawCircle(
      color = ringColor.copy(alpha = 0.45f),
      radius = r,
      center = Offset(cx, cy),
      style = Stroke(width = strokePx)
    )
    drawOval(
      color = ringColor.copy(alpha = 0.34f),
      topLeft = Offset(cx - r * 0.46f, cy - r),
      size = Size(r * 0.92f, r * 2f),
      style = Stroke(width = strokePx)
    )
    drawOval(
      color = ringColor.copy(alpha = 0.30f),
      topLeft = Offset(cx - r, cy - r * 0.42f),
      size = Size(r * 2f, r * 0.84f),
      style = Stroke(width = strokePx)
    )
    drawLine(
      color = ringColor.copy(alpha = 0.30f),
      start = Offset(cx - r, cy),
      end = Offset(cx + r, cy),
      strokeWidth = strokePx
    )
    if (progress != null) {
      drawArc(
        color = primary,
        startAngle = -90f,
        sweepAngle = (progress.coerceIn(0.05f, 1f)) * 360f,
        useCenter = false,
        topLeft = Offset(cx - r, cy - r),
        size = Size(r * 2f, r * 2f),
        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
      )
    }
  }
}

/**
 * Tactile circular raised icon button (kosta4a/tactile-design) preserving a full 48.dp touch target.
 */
@Composable
fun TactileIconButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  tint: Color = MaterialTheme.colorScheme.onSurface,
  iconSize: Dp = 18.dp,
  visualSize: Dp = 38.dp
) {
  val interactionSource = remember { MutableInteractionSource() }
  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .size(48.dp)
      .clip(CircleShape)
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(bounded = false, radius = 24.dp),
        role = Role.Button,
        onClick = onClick
      ),
    contentAlignment = Alignment.Center
  ) {
    Box(
      modifier = Modifier
        .size(visualSize)
        .tactilePressScale(interactionSource = interactionSource, pressedScale = 0.93f)
        .tactileRaised(
          shape = CircleShape,
          elevation = 2.5.dp
        ),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier.size(iconSize)
      )
    }
  }
}

/**
 * Tactile recessed-well switch with high-contrast off track and crisp raised circular thumb.
 */
@Composable
fun TactileSwitch(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true
) {
  val ext = IndusTheme.colors
  val reducedMotion = rememberReducedMotion()
  val haptic = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val trackWidth = 50.dp
  val trackHeight = 28.dp
  val thumbSize = 22.dp
  val thumbPadding = 3.dp

  val thumbOffset by animateDpAsState(
    targetValue = if (checked) trackWidth - thumbSize - thumbPadding else thumbPadding,
    animationSpec = if (reducedMotion) {
      spring(stiffness = Spring.StiffnessHigh)
    } else {
      spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
    },
    label = "tactile_switch_thumb"
  )
  val trackColor by animateColorAsState(
    targetValue = if (checked) MaterialTheme.colorScheme.primary else ext.well,
    animationSpec = tween(durationMillis = if (reducedMotion) 0 else TactileTokens.EnterMs),
    label = "tactile_switch_track"
  )
  val trackBorder by animateColorAsState(
    targetValue = if (checked) {
      MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
    } else {
      ext.controlBorder
    },
    animationSpec = tween(durationMillis = if (reducedMotion) 0 else TactileTokens.EnterMs),
    label = "tactile_switch_border"
  )

  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .heightIn(min = 48.dp)
      .toggleable(
        value = checked,
        enabled = enabled,
        interactionSource = interactionSource,
        indication = ripple(bounded = false, radius = 26.dp),
        role = Role.Switch,
        onValueChange = { next ->
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onCheckedChange(next)
        }
      ),
    contentAlignment = Alignment.Center
  ) {
    Box(
      modifier = Modifier
        .width(trackWidth)
        .height(trackHeight)
        .tactileWell(
          shape = CircleShape,
          fill = trackColor,
          borderColor = trackBorder,
          borderWidth = if (checked) TactileTokens.Hairline else 1.dp,
          innerDepth = !checked
        ),
      contentAlignment = Alignment.CenterStart
    ) {
      val thumbFill = if (checked) MaterialTheme.colorScheme.onPrimary else if (ext.isDark) Color(0xFFF2EFED) else Color.White
      val thumbBorder = if (checked) Color.Transparent else ext.hairlineStrong
      Box(
        modifier = Modifier
          .offset(x = thumbOffset)
          .size(thumbSize)
          .tactilePressScale(interactionSource = interactionSource, pressedScale = 0.90f, enabled = enabled)
          .shadow(
            elevation = 2.dp,
            shape = CircleShape,
            clip = false,
            ambientColor = ext.shadowInk.copy(alpha = if (ext.isDark) 0.45f else 0.14f),
            spotColor = ext.shadowInk.copy(alpha = if (ext.isDark) 0.65f else 0.24f)
          )
          .clip(CircleShape)
          .background(thumbFill, CircleShape)
          .border(TactileTokens.Hairline, thumbBorder, CircleShape)
      )
    }
  }
}

/**
 * Quiet tactile pill tag with subtle fill and 0.5.dp hairline ring.
 */
@Composable
fun TactileTagChip(
  text: String,
  modifier: Modifier = Modifier,
  fg: Color = MaterialTheme.colorScheme.onSurfaceVariant,
  fill: Color = IndusTheme.colors.well,
  borderColor: Color = IndusTheme.colors.hairlineStrong
) {
  Text(
    text = text,
    style = MonoCodeStyle.copy(fontWeight = FontWeight.Medium),
    color = fg,
    maxLines = 1,
    modifier = modifier
      .clip(TactileTokens.Pill)
      .background(fill, TactileTokens.Pill)
      .border(TactileTokens.Hairline, borderColor, TactileTokens.Pill)
      .padding(horizontal = 8.dp, vertical = 3.dp)
  )
}

@Composable
fun AnimatedAsciiBall(
  modifier: Modifier = Modifier
) {
  val primary = MaterialTheme.colorScheme.primary
  val ext = IndusTheme.colors
  val textMeasurer = rememberTextMeasurer()
  val charStyle = remember {
    TextStyle(
      fontFamily = SfProTextFamily,
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold,
      fontFeatureSettings = "tnum"
    )
  }
  val ramp = ".,:;+=*#%@"
  val glyphs = remember(textMeasurer, charStyle) {
    ramp.map { ch -> textMeasurer.measure(text = ch.toString(), style = charStyle) }
  }
  val cellW = remember(glyphs) { glyphs.maxOf { it.size.width }.toFloat().coerceAtLeast(1f) }
  val cellH = remember(glyphs) { glyphs.maxOf { it.size.height }.toFloat().coerceAtLeast(1f) }
  val angle = 0.7f

  Canvas(modifier = modifier) {
    val radius = (size.minDimension / 2f) * 0.88f
    if (radius <= 0f) return@Canvas
    val cx = size.width / 2f
    val cy = size.height / 2f

    drawCircle(
      brush = Brush.radialGradient(
        0f to primary.copy(alpha = if (ext.isDark) 0.28f else 0.22f),
        0.72f to primary.copy(alpha = if (ext.isDark) 0.12f else 0.10f),
        1f to Color.Transparent,
        center = Offset(cx, cy),
        radius = radius * 1.24f
      ),
      center = Offset(cx, cy),
      radius = radius * 1.24f
    )

    val stepX = cellW * 1.12f
    val stepY = cellH * 0.92f
    val cosA = cos(angle)
    val sinA = sin(angle)
    val tilt = 0.36f
    val cosT = cos(tilt)
    val sinT = sin(tilt)
    val lx = -0.44f
    val ly = -0.52f
    val lz = 0.73f

    var dy = -radius
    while (dy <= radius) {
      val ny = dy / radius
      var dx = -radius
      while (dx <= radius) {
        val nx = dx / radius
        val r2 = nx * nx + ny * ny
        if (r2 <= 1f) {
          val nz = sqrt(1f - r2)
          val rx = nx * cosA + nz * sinA
          val rz0 = -nx * sinA + nz * cosA
          val ry = ny * cosT - rz0 * sinT
          val rz = ny * sinT + rz0 * cosT

          val swirl = sin(rx * 5.0f + cos(ry * 3.0f)) * cos(ry * 4.2f) + 0.35f * sin(rz * 6.0f)
          val diffuse = (nx * lx + ny * ly + nz * lz).coerceAtLeast(0f)
          val spec = diffuse * diffuse * diffuse * diffuse
          val lum = (0.18f + 0.56f * diffuse + 0.24f * swirl + 0.26f * spec).coerceIn(0f, 1f)

          val idx = (lum * (glyphs.size - 1)).toInt().coerceIn(0, glyphs.lastIndex)
          val g = glyphs[idx]
          val whiteMix = (spec * 1.55f + if (diffuse > 0.56f && swirl > 0.06f) 0.70f else 0f).coerceIn(0f, 1f)
          val charColor = lerp(primary, Color.White, whiteMix)
          val alpha = (0.38f + 0.62f * lum).coerceIn(0.35f, 1f)

          drawText(
            textLayoutResult = g,
            color = charColor.copy(alpha = alpha),
            topLeft = Offset(cx + dx - g.size.width / 2f, cy + dy - g.size.height / 2f)
          )
        }
        dx += stepX
      }
      dy += stepY
    }
  }
}

@Composable
fun IndusBrandMark(
  modifier: Modifier = Modifier,
  containerSize: Dp = 104.dp,
  cornerRadius: Dp = 26.dp,
  darkBadge: Boolean = true,
  showGlow: Boolean = true,
  enableBreathing: Boolean = false,
  iconStyle: AppIconStyle? = null
) {
  val ext = IndusTheme.colors
  val useDarkIcon = when (iconStyle) {
    AppIconStyle.DARK -> true
    AppIconStyle.LIGHT -> false
    null -> ext.isDark || darkBadge
  }
  val reducedMotion = rememberReducedMotion()
  val activeBreathing = enableBreathing && !reducedMotion
  val activeScale: Float
  val activeGlowAlpha: Float
  if (activeBreathing) {
    val transition = rememberInfiniteTransition(label = "brand_glow_breath")
    val breathScale by transition.animateFloat(
      initialValue = 0.94f,
      targetValue = 1.08f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse
      ),
      label = "glow_scale"
    )
    val glowAlpha by transition.animateFloat(
      initialValue = 0.28f,
      targetValue = 0.48f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse
      ),
      label = "glow_alpha"
    )
    activeScale = breathScale
    activeGlowAlpha = glowAlpha
  } else {
    activeScale = 1f
    activeGlowAlpha = 0.30f
  }

  Box(
    modifier = modifier.size(if (showGlow) containerSize * 1.48f else containerSize),
    contentAlignment = Alignment.Center
  ) {
    if (showGlow) {
      Canvas(
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer {
            scaleX = activeScale
            scaleY = activeScale
            alpha = activeGlowAlpha
          }
      ) {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              ext.brandVermilion,
              ext.brandVermilion.copy(alpha = 0.28f),
              Color.Transparent
            ),
            center = center,
            radius = size.minDimension / 2f
          )
        )
      }
    }

    val iconShape = RoundedCornerShape(cornerRadius)
    val iconRes = if (useDarkIcon) R.drawable.app_icon_dark else R.drawable.app_icon_light
    val iconFill = if (useDarkIcon) Color.Black else Color.White
    Box(
      modifier = Modifier
        .size(containerSize)
        .tactileRaised(
          shape = iconShape,
          fill = iconFill,
          borderColor = ext.hairlineStrong,
          elevation = if (showGlow && darkBadge) 8.dp else 2.5.dp
        ),
      contentAlignment = Alignment.Center
    ) {
      Image(
        painter = painterResource(id = iconRes),
        contentDescription = "Have Kya? app icon",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
      )
    }
  }
}

/**
 * Primary tactile action button:
 * Solid ink (or brand primary when useAccent=true) with specular top bevel, crisp drop shadow, and 0.97f squeeze.
 */
@Composable
fun PillPrimaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  useAccent: Boolean = false
) {
  val ext = IndusTheme.colors
  val pillShape = TactileTokens.Pill
  val interactionSource = remember { MutableInteractionSource() }
  val fill = when {
    !enabled -> ext.well
    useAccent -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.onBackground
  }
  val contentColor = when {
    !enabled -> ext.inkMuted
    useAccent -> MaterialTheme.colorScheme.onPrimary
    else -> MaterialTheme.colorScheme.background
  }

  val surfaceModifier = if (enabled) {
    Modifier.tactilePrimarySurface(shape = pillShape, fill = fill, elevation = 3.dp)
  } else {
    Modifier.tactileWell(shape = pillShape, fill = ext.well, borderColor = ext.hairline)
  }

  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .heightIn(min = 48.dp)
      .tactilePressScale(interactionSource = interactionSource, pressedScale = TactileTokens.PressScale, enabled = enabled)
      .then(surfaceModifier)
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(bounded = true, color = contentColor.copy(alpha = 0.2f)),
        enabled = enabled,
        role = Role.Button,
        onClick = onClick
      )
      .padding(horizontal = 24.dp, vertical = 13.dp),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
      color = contentColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

/**
 * Secondary tactile action button:
 * Raised white (light) / elevated neutral (dark) with 0.5.dp fine ring and tight drop shadow.
 */
@Composable
fun PillSecondaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true
) {
  val ext = IndusTheme.colors
  val pillShape = TactileTokens.Pill
  val interactionSource = remember { MutableInteractionSource() }
  Box(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .heightIn(min = 48.dp)
      .tactilePressScale(interactionSource = interactionSource, pressedScale = TactileTokens.PressScale, enabled = enabled)
      .tactileRaised(
        shape = pillShape,
        fill = if (enabled) ext.raised else ext.well,
        borderColor = ext.hairlineStrong,
        elevation = if (enabled) 2.5.dp else 0.dp
      )
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(bounded = true),
        enabled = enabled,
        role = Role.Button,
        onClick = onClick
      )
      .padding(horizontal = 20.dp, vertical = 12.dp),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
      color = if (enabled) MaterialTheme.colorScheme.onSurface else ext.inkMuted,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

@Composable
fun ClassTypeBadge(
  classType: ClassType,
  hasClash: Boolean = false,
  isCanceled: Boolean = false,
  modifier: Modifier = Modifier
) {
  val ext = IndusTheme.colors
  val (fg, bg, border, label) = when {
    isCanceled -> Quad(ext.clash, ext.clashBg, ext.clashBorder, "Canceled")
    hasClash -> Quad(ext.clash, ext.clashBg, ext.clashBorder, "Clash")
    classType == ClassType.PRACTICAL -> Quad(
      MaterialTheme.colorScheme.primary,
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
      MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
      "Practical"
    )
    classType == ClassType.TUTORIAL -> Quad(ext.amber, ext.amberBg, ext.amberBorder, "Tutorial")
    classType == ClassType.MINOR -> Quad(MaterialTheme.colorScheme.onSurfaceVariant, ext.well, ext.hairlineStrong, "Minor")
    classType == ClassType.RECESS -> Quad(ext.inkMuted, ext.well, ext.hairline, "Recess")
    classType == ClassType.LIBRARY -> Quad(ext.liveGreen, ext.liveGreenBg, ext.emeraldBorder, "Library")
    classType == ClassType.FREE -> Quad(ext.inkMuted, ext.well, ext.hairline, "Free")
    else -> Quad(MaterialTheme.colorScheme.onSurfaceVariant, ext.well, ext.hairlineStrong, "Lecture")
  }

  Text(
    text = label,
    style = MonoCodeStyle.copy(fontWeight = FontWeight.SemiBold),
    color = fg,
    maxLines = 1,
    modifier = modifier
      .clip(TactileTokens.Pill)
      .background(bg, TactileTokens.Pill)
      .border(TactileTokens.Hairline, border, TactileTokens.Pill)
      .padding(horizontal = 8.dp, vertical = 3.dp)
  )
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun ScheduleBlockCard(
  block: ScheduleBlock,
  isCurrent: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val ext = IndusTheme.colors
  val isCalm = block.category == BlockCategory.FREE || block.category == BlockCategory.RECESS
  val interactionSource = remember { MutableInteractionSource() }

  val titleColor = when {
    block.isCanceled || block.hasClash -> ext.clash
    isCurrent -> MaterialTheme.colorScheme.primary
    isCalm -> MaterialTheme.colorScheme.onSurfaceVariant
    else -> MaterialTheme.colorScheme.onBackground
  }

  val timeAndTypeText = buildString {
    append("${block.startTimeText}–${block.endTimeText}")
    if (!isCalm) {
      append(" · ${block.classType.label}")
    }
    if (block.batchLabel.isNotBlank()) {
      append(" · ${block.batchLabel}")
    }
  }

  val secondaryMeta = buildString {
    if (!isCalm && block.fullTeacherName != "-" && block.fullTeacherName.isNotBlank()) {
      append(block.fullTeacherName)
    }
    if (block.hasClash && block.clashWith.isNotEmpty()) {
      if (isNotEmpty()) append(" · ")
      append("Clashes with ${block.clashWith.joinToString(", ")}")
    }
  }

  Row(
    modifier = modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .tactilePressScale(interactionSource = interactionSource, pressedScale = TactileTokens.RowPressScale)
      .background(
        when {
          isCurrent && !block.isCanceled -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (ext.isDark) 0.22f else 0.34f)
          block.hasClash && !block.isCanceled -> ext.clashBg.copy(alpha = if (ext.isDark) 0.32f else 0.50f)
          else -> Color.Transparent
        }
      )
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(),
        onClick = onClick
      )
      .padding(horizontal = 14.dp, vertical = 13.dp)
      .testTag("schedule_card_${block.id}"),
    verticalAlignment = Alignment.CenterVertically
  ) {
    // Leading tactile status ring / dot
    Box(
      modifier = Modifier.size(24.dp),
      contentAlignment = Alignment.Center
    ) {
      when {
        isCurrent && !block.isCanceled -> {
          LivePulseDot(dotSize = 7.dp, color = MaterialTheme.colorScheme.primary)
        }
        block.hasClash || block.isCanceled -> {
          Box(
            modifier = Modifier
              .size(20.dp)
              .clip(CircleShape)
              .background(ext.clashBg)
              .border(1.dp, ext.clash, CircleShape),
            contentAlignment = Alignment.Center
          ) {
            Box(
              modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(ext.clash)
            )
          }
        }
        isCalm -> {
          Box(
            modifier = Modifier
              .size(20.dp)
              .dashedBorder(1.dp, ext.controlBorder.copy(alpha = 0.7f), 10.dp)
          )
        }
        block.classType == ClassType.PRACTICAL -> {
          Box(
            modifier = Modifier
              .size(20.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
              .border(1.2.dp, MaterialTheme.colorScheme.primary, CircleShape)
          )
        }
        else -> {
          Box(
            modifier = Modifier
              .size(20.dp)
              .clip(CircleShape)
              .border(1.1.dp, ext.controlBorder, CircleShape)
          )
        }
      }
    }

    Spacer(modifier = Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Text(
          text = block.title,
          style = MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.SemiBold,
            textDecoration = if (block.isCanceled) TextDecoration.LineThrough else TextDecoration.None
          ),
          color = titleColor,
          modifier = Modifier.weight(1f, fill = false)
        )
        if (isCurrent && !block.isCanceled) {
          TactileTagChip(
            text = "Now",
            fg = MaterialTheme.colorScheme.onPrimary,
            fill = MaterialTheme.colorScheme.primary,
            borderColor = MaterialTheme.colorScheme.primary
          )
        } else if (block.isCanceled) {
          TactileTagChip(
            text = "Canceled",
            fg = ext.clash,
            fill = ext.clashBg,
            borderColor = ext.clashBorder
          )
        }
      }

      Spacer(modifier = Modifier.height(3.dp))

      if (!isCalm) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            text = block.roomDisplay,
            style = RoomCodeStyle,
            color = when {
              block.isCanceled -> ext.inkMuted
              block.isMovedRoom || block.hasCustomMinorRoom -> MaterialTheme.colorScheme.primary
              else -> MaterialTheme.colorScheme.onBackground
            },
            modifier = Modifier.weight(1f, fill = false)
          )
          if (block.isMovedRoom) {
            TactileTagChip(
              text = "Moved",
              fg = MaterialTheme.colorScheme.primary,
              fill = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
              borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            )
          } else if (block.hasCustomMinorRoom) {
            TactileTagChip(
              text = "Your room",
              fg = MaterialTheme.colorScheme.primary,
              fill = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
              borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            )
          }
        }
        Spacer(modifier = Modifier.height(2.dp))
      }

      Text(
        text = timeAndTypeText,
        style = MonoCodeStyle,
        color = ext.inkMuted
      )

      if (secondaryMeta.isNotBlank()) {
        Text(
          text = secondaryMeta,
          style = MonoCodeStyle,
          color = if (block.hasClash) ext.clash else ext.inkMuted
        )
      }

      if (block.personalNote.isNotBlank()) {
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.StickyNote2,
            contentDescription = "Note",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(13.dp)
          )
          Text(
            text = block.personalNote,
            style = MonoCodeStyle,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }

    Spacer(modifier = Modifier.width(8.dp))

    Icon(
      imageVector = Icons.Outlined.ChevronRight,
      contentDescription = null,
      tint = if (isCurrent) MaterialTheme.colorScheme.primary else ext.inkMuted,
      modifier = Modifier.size(17.dp)
    )
  }
}

/**
 * Interactive right-to-left swipe wrapper for timetable lecture rows.
 * - Gentle swipe right-to-left reveals a tactile Cancel/Restore button scoped to that class's date.
 * - Full confident swipe (or fling) toggles Cancel/Restore immediately with haptic feedback.
 * - Left-to-right swipes on a closed row remain unconsumed so WeekScreen's HorizontalPager works freely.
 */
@Composable
fun SwipeableScheduleBlockRow(
  block: ScheduleBlock,
  isCurrent: Boolean,
  isToday: Boolean,
  onClick: () -> Unit,
  onToggleCancel: () -> Unit,
  modifier: Modifier = Modifier
) {
  val canSwipe = block.category != BlockCategory.FREE && block.category != BlockCategory.RECESS
  if (!canSwipe) {
    ScheduleBlockCard(
      block = block,
      isCurrent = isCurrent,
      onClick = onClick,
      modifier = modifier
    )
    return
  }

  val ext = IndusTheme.colors
  val haptic = LocalHapticFeedback.current
  val density = LocalDensity.current
  val touchSlop = LocalViewConfiguration.current.touchSlop
  val scope = rememberCoroutineScope()

  val revealWidthDp = 124.dp
  val revealPx = with(density) { revealWidthDp.toPx() }
  val offsetX = remember(block.overrideKey) { Animatable(0f) }
  var rowWidthPx by remember { mutableFloatStateOf(0f) }

  // Reset cleanly whenever cancel status changes externally
  LaunchedEffect(block.isCanceled) {
    if (offsetX.value != 0f) {
      offsetX.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium))
    }
  }

  val targetDayText = when {
    isToday -> "today"
    block.overrideDateLabel.isNotBlank() -> block.overrideDateLabel
    else -> block.day.shortName
  }
  val actionBg = if (block.isCanceled) ext.liveGreenBg else ext.clashBg
  val actionFg = if (block.isCanceled) ext.liveGreen else ext.clash
  val actionBorder = if (block.isCanceled) ext.emeraldBorder else ext.clashBorder
  val actionIcon = if (block.isCanceled) Icons.Outlined.Restore else Icons.Outlined.Block
  val actionLabel = if (block.isCanceled) "Restore\n$targetDayText" else "Cancel\n$targetDayText"

  val commitThresholdPx = if (rowWidthPx > 0f) {
    (rowWidthPx * 0.56f).coerceAtLeast(revealPx * 1.45f)
  } else {
    revealPx * 1.7f
  }
  val maxDragPx = if (rowWidthPx > 0f) rowWidthPx * 0.78f else revealPx * 2.2f

  Box(
    modifier = modifier
      .fillMaxWidth()
      .clipToBounds()
      .onSizeChanged { rowWidthPx = it.width.toFloat() }
  ) {
    // Revealed action panel on the right (only visible when dragged left)
    val revealedFraction = ((-offsetX.value) / revealPx).coerceIn(0f, 1.35f)
    if (revealedFraction > 0.01f) {
      Box(
        modifier = Modifier
          .matchParentSize()
          .background(actionBg),
        contentAlignment = Alignment.CenterEnd
      ) {
        Box(
          modifier = Modifier
            .align(Alignment.CenterEnd)
            .width(with(density) { (-offsetX.value).coerceAtLeast(revealPx).toDp() })
            .fillMaxHeight()
            .clickable(role = Role.Button) {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onToggleCancel()
              scope.launch {
                offsetX.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium))
              }
            }
            .testTag("swipe_cancel_action_${block.id}"),
          contentAlignment = Alignment.Center
        ) {
          Box(
            modifier = Modifier
              .align(Alignment.CenterStart)
              .width(TactileTokens.Hairline)
              .fillMaxHeight()
              .background(actionBorder)
          )
          Column(
            modifier = Modifier
              .padding(horizontal = 12.dp)
              .graphicsLayer {
                val s = 0.86f + (0.14f * revealedFraction.coerceIn(0f, 1f))
                scaleX = s
                scaleY = s
                alpha = (revealedFraction * 1.35f).coerceIn(0f, 1f)
              },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Icon(
              imageVector = actionIcon,
              contentDescription = if (block.isCanceled) "Restore class for $targetDayText" else "Cancel class for $targetDayText",
              tint = actionFg,
              modifier = Modifier.size(18.dp)
            )
            Text(
              text = actionLabel,
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                lineHeight = 14.sp
              ),
              color = actionFg,
              textAlign = TextAlign.Center,
              maxLines = 2
            )
          }
        }
      }
    }

    // Opaque sliding foreground lecture card
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .offset { IntOffset(offsetX.value.roundToInt(), 0) }
        .background(ext.raised)
        .pointerInput(block.overrideKey, block.isCanceled, revealPx, commitThresholdPx, maxDragPx) {
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val velocityTracker = VelocityTracker()
            velocityTracker.addPosition(down.uptimeMillis, down.position)
            var totalDx = 0f
            var totalDy = 0f
            var dragging = false
            var crossedCommitHaptic = false

            while (true) {
              val event = awaitPointerEvent()
              val change = event.changes.firstOrNull { it.id == down.id } ?: break
              if (!change.pressed) {
                if (dragging) {
                  val vx = velocityTracker.calculateVelocity().x
                  val cur = offsetX.value
                  val shouldCommit = cur <= -commitThresholdPx || (vx < -1450f && cur < -revealPx * 0.45f)
                  val shouldReveal = !shouldCommit && (cur <= -revealPx * 0.34f || (vx < -550f && cur < -12f))
                  scope.launch {
                    when {
                      shouldCommit -> {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleCancel()
                        offsetX.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium))
                      }
                      shouldReveal -> {
                        offsetX.animateTo(-revealPx, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow))
                      }
                      else -> {
                        offsetX.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium))
                      }
                    }
                  }
                }
                break
              }

              val dx = change.position.x - change.previousPosition.x
              val dy = change.position.y - change.previousPosition.y
              totalDx += dx
              totalDy += dy
              velocityTracker.addPosition(change.uptimeMillis, change.position)

              if (!dragging) {
                if (abs(totalDy) > touchSlop && abs(totalDy) > abs(totalDx)) {
                  // Vertical scroll wins
                  break
                }
                if (abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy)) {
                  val swipingLeft = totalDx < 0f
                  val closingOpenRow = totalDx > 0f && offsetX.value < -1f
                  if (swipingLeft || closingOpenRow) {
                    dragging = true
                    change.consume()
                  } else {
                    // Right swipe on a closed row stays unconsumed for WeekScreen's pager
                    break
                  }
                }
              }

              if (dragging) {
                change.consume()
                val next = (offsetX.value + dx).coerceIn(-maxDragPx, 0f)
                if (!crossedCommitHaptic && next <= -commitThresholdPx) {
                  crossedCommitHaptic = true
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else if (crossedCommitHaptic && next > -commitThresholdPx * 0.92f) {
                  crossedCommitHaptic = false
                }
                scope.launch { offsetX.snapTo(next) }
              }
            }
          }
        }
    ) {
      ScheduleBlockCard(
        block = block,
        isCurrent = isCurrent,
        onClick = {
          if (offsetX.value < -12f) {
            scope.launch {
              offsetX.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium))
            }
          } else {
            onClick()
          }
        }
      )
    }
  }
}

fun Modifier.dashedBorder(width: Dp, color: Color, cornerRadius: Dp): Modifier =
  this.drawWithContent {
    drawContent()
    val strokeWidth = width.toPx()
    drawRoundRect(
      color = color,
      cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
      style = Stroke(
        width = strokeWidth,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f)
      )
    )
  }

/**
 * Floating tactile bottom navigation capsule:
 * Recessed well bar floating above the bottom inset with a crisp raised active pill thumb.
 */
@Composable
fun FloatingPillBottomBar(
  selectedTab: MainTab,
  hasLiveClass: Boolean,
  onSelectTab: (MainTab) -> Unit,
  modifier: Modifier = Modifier
) {
  val ext = IndusTheme.colors
  val haptic = LocalHapticFeedback.current
  val items = listOf(
    NavPillItem(MainTab.TODAY, "Today", Icons.Filled.Today, Icons.Outlined.Today),
    NavPillItem(MainTab.WEEK, "Week", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    NavPillItem(MainTab.BROWSE, "Browse", Icons.Filled.GridView, Icons.Outlined.GridView),
    NavPillItem(MainTab.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
  )

  val reducedMotion = rememberReducedMotion()
  val barShape = TactileTokens.Pill

  Box(
    modifier = modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .padding(horizontal = 20.dp, vertical = 12.dp),
    contentAlignment = Alignment.Center
  ) {
    Box(
      modifier = Modifier
        .widthIn(max = 460.dp)
        .shadow(
          elevation = if (ext.isDark) 12.dp else 8.dp,
          shape = barShape,
          clip = false,
          ambientColor = ext.shadowInk.copy(alpha = if (ext.isDark) 0.55f else 0.12f),
          spotColor = ext.shadowInk.copy(alpha = if (ext.isDark) 0.72f else 0.18f)
        )
        .tactileWell(
          shape = barShape,
          fill = ext.overlay.copy(alpha = if (ext.isDark) 0.96f else 0.95f),
          borderColor = ext.hairlineStrong,
          innerDepth = false
        )
        .padding(4.dp)
    ) {
      val stackVertical = LocalDensity.current.fontScale >= 1.3f
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        items.forEach { item ->
          val active = item.tab == selectedTab
          val interactionSource = remember { MutableInteractionSource() }
          val tint by animateColorAsState(
            targetValue = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = tween(durationMillis = if (reducedMotion) 0 else TactileTokens.EnterMs),
            label = "nav_icon_tint"
          )
          val iconScale by animateFloatAsState(
            targetValue = if (active && !reducedMotion) 1.05f else 1f,
            animationSpec = if (reducedMotion) {
              spring(stiffness = Spring.StiffnessHigh)
            } else {
              spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
            },
            label = "nav_icon_scale"
          )

          val thumbMod = if (active) {
            Modifier.tactilePrimarySurface(
              shape = barShape,
              fill = MaterialTheme.colorScheme.primary,
              elevation = 2.5.dp
            )
          } else {
            Modifier.clip(barShape)
          }

          val itemModifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .heightIn(min = 44.dp)
            .tactilePressScale(interactionSource = interactionSource, pressedScale = TactileTokens.CompactPressScale)
            .then(thumbMod)
            .selectable(
              selected = active,
              interactionSource = interactionSource,
              indication = ripple(bounded = true),
              role = Role.Tab,
              onClick = {
                if (!active) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectTab(item.tab)
              }
            )
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .semantics { contentDescription = item.label }
            .testTag("nav_${item.tab.name.lowercase()}")

          if (stackVertical) {
            Column(
              modifier = itemModifier,
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center
            ) {
              Box {
                Icon(
                  imageVector = if (active) item.selectedIcon else item.unselectedIcon,
                  contentDescription = null,
                  tint = tint,
                  modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer {
                      scaleX = iconScale
                      scaleY = iconScale
                    }
                )
                if (item.tab == MainTab.TODAY && hasLiveClass && !active) {
                  Box(
                    modifier = Modifier
                      .size(6.dp)
                      .align(Alignment.TopEnd)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.primary)
                  )
                }
              }
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = item.label,
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = tint,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
              )
            }
          } else {
            Row(
              modifier = itemModifier,
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box {
                Icon(
                  imageVector = if (active) item.selectedIcon else item.unselectedIcon,
                  contentDescription = null,
                  tint = tint,
                  modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer {
                      scaleX = iconScale
                      scaleY = iconScale
                    }
                )
                if (item.tab == MainTab.TODAY && hasLiveClass && !active) {
                  Box(
                    modifier = Modifier
                      .size(6.dp)
                      .align(Alignment.TopEnd)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.primary)
                  )
                }
              }
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = item.label,
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Clip
              )
            }
          }
        }
      }
    }
  }
}

private data class NavPillItem(
  val tab: MainTab,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector
)
