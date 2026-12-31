package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.IndusTheme
import com.example.ui.theme.MonoCodeStyle
import kotlinx.coroutines.delay

@Composable
fun rememberShimmerBrush(): Brush {
  val ext = IndusTheme.colors
  val reducedMotion = rememberReducedMotion()
  if (reducedMotion) {
    return Brush.linearGradient(
      colors = listOf(ext.shimmerBase, ext.shimmerBase)
    )
  }
  val transition = rememberInfiniteTransition(label = "shimmer_sweep")
  val translateX by transition.animateFloat(
    initialValue = -300f,
    targetValue = 1100f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1150, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "shimmer_offset"
  )
  return Brush.linearGradient(
    colors = listOf(
      ext.shimmerBase,
      ext.shimmerHighlight,
      ext.shimmerBase
    ),
    start = Offset(translateX, 0f),
    end = Offset(translateX + 420f, 180f)
  )
}

@Composable
fun LivePulseDot(
  modifier: Modifier = Modifier,
  dotSize: Dp = 8.dp,
  color: Color = IndusTheme.colors.brandVermilion
) {
  val reducedMotion = rememberReducedMotion()
  Box(
    modifier = modifier.size(dotSize * 2.2f),
    contentAlignment = Alignment.Center
  ) {
    if (!reducedMotion) {
      val transition = rememberInfiniteTransition(label = "live_pulse")
      val ringScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 2.6f,
        animationSpec = infiniteRepeatable(
          animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Restart
        ),
        label = "pulse_scale"
      )
      val ringAlpha by transition.animateFloat(
        initialValue = 0.62f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
          animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
      )
      Box(
        modifier = Modifier
          .size(dotSize)
          .graphicsLayer {
            scaleX = ringScale
            scaleY = ringScale
            alpha = ringAlpha
          }
          .clip(CircleShape)
          .background(color)
      )
    }
    Box(
      modifier = Modifier
        .size(dotSize)
        .clip(CircleShape)
        .background(color)
    )
  }
}

@Composable
fun StaggeredEntrance(
  index: Int,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit
) {
  val reducedMotion = rememberReducedMotion()
  if (reducedMotion) {
    Box(modifier = modifier) { content() }
    return
  }
  var visible by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    val staggerMs = (index.coerceAtMost(8) * 38L)
    if (staggerMs > 0) delay(staggerMs)
    visible = true
  }

  val alpha by animateFloatAsState(
    targetValue = if (visible) 1f else 0f,
    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
    label = "stagger_alpha"
  )
  val offsetY by animateFloatAsState(
    targetValue = if (visible) 0f else 22f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioLowBouncy,
      stiffness = Spring.StiffnessMediumLow
    ),
    label = "stagger_offset"
  )

  Box(
    modifier = modifier.graphicsLayer {
      this.alpha = alpha
      translationY = offsetY
    }
  ) {
    content()
  }
}

@Composable
fun TimetableLoadingSkeleton(
  statusTitle: String,
  statusSubtitle: String,
  showBrandMark: Boolean = true,
  modifier: Modifier = Modifier
) {
  val ext = IndusTheme.colors
  val shimmer = rememberShimmerBrush()

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding()
      .navigationBarsPadding(),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 560.dp)
        .padding(horizontal = 24.dp)
    ) {
      // Screenshot-inspired editorial top header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 18.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = statusTitle,
          style = MaterialTheme.typography.headlineLarge,
          color = MaterialTheme.colorScheme.onBackground,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(16.dp))
        if (showBrandMark) {
          IndusBrandMark(
            containerSize = 42.dp,
            cornerRadius = 11.dp,
            showGlow = false,
            enableBreathing = false
          )
        } else {
          EditorialWireframeGlobe(
            progress = 0.65f,
            modifier = Modifier.size(40.dp)
          )
        }
      }

      HorizontalDivider(color = ext.hairlineStrong, thickness = TactileTokens.Hairline)

      // Eyebrow + recessed progress bar
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = statusSubtitle,
          style = MonoCodeStyle.copy(letterSpacing = 0.2.sp),
          color = ext.inkMuted,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
        LinearProgressIndicator(
          color = MaterialTheme.colorScheme.primary,
          trackColor = ext.well,
          modifier = Modifier
            .fillMaxWidth()
            .height(3.dp)
            .clip(TactileTokens.Pill)
        )
      }

      Spacer(modifier = Modifier.weight(1f))

      // Grouped raised skeleton panel
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 14.dp)
          .tactileRaised(shape = RoundedCornerShape(TactileTokens.RadiusCard), elevation = 2.5.dp)
      ) {
        repeat(4) { idx ->
          val rowAlpha = (1f - idx * 0.14f).coerceAtLeast(0.55f)
          if (idx > 0) {
            HorizontalDivider(color = ext.hairline, thickness = TactileTokens.Hairline)
          }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .graphicsLayer { alpha = rowAlpha }
              .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .border(1.dp, ext.controlBorder, CircleShape)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              SkeletonPill(
                width = when (idx) {
                  0 -> 178.dp
                  1 -> 152.dp
                  2 -> 192.dp
                  else -> 136.dp
                },
                height = 13.dp,
                brush = shimmer
              )
              SkeletonPill(
                width = if (idx % 2 == 0) 118.dp else 94.dp,
                height = 10.dp,
                brush = shimmer
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            SkeletonPill(width = 10.dp, height = 10.dp, brush = shimmer)
          }
        }
      }

      // Floating tactile nav capsule skeleton
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 6.dp, bottom = 14.dp)
          .tactileWell(
            shape = TactileTokens.Pill,
            fill = ext.overlay,
            borderColor = ext.hairlineStrong,
            innerDepth = false
          )
          .padding(4.dp)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .height(40.dp)
              .clip(TactileTokens.Pill)
              .background(shimmer)
          )
          repeat(3) {
            Box(
              modifier = Modifier
                .weight(1f)
                .height(10.dp)
                .padding(horizontal = 10.dp)
                .clip(TactileTokens.Pill)
                .background(shimmer)
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SkeletonPill(
  width: Dp,
  height: Dp,
  brush: Brush
) {
  Box(
    modifier = Modifier
      .width(width)
      .height(height)
      .clip(RoundedCornerShape(999.dp))
      .background(brush)
  )
}
