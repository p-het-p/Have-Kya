@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// Single bundled variable typeface (res/font/sf_pro.ttf)
// fvar axes verified: opsz 17..28 (default 28), wght 1..1000 (default 400), wdth 30..150 (default 100)
// Apple HIG optical sizing rule:
// - Text (opsz 17): 19 sp and smaller
// - Display (opsz 28): 20 sp and larger
val SfProTextFamily = FontFamily(
  Font(
    resId = R.font.sf_pro,
    weight = FontWeight.Normal,
    variationSettings = FontVariation.Settings(
      FontVariation.weight(400),
      FontVariation.Setting("opsz", 17f),
      FontVariation.width(100f)
    )
  ),
  Font(
    resId = R.font.sf_pro,
    weight = FontWeight.Medium,
    variationSettings = FontVariation.Settings(
      FontVariation.weight(500),
      FontVariation.Setting("opsz", 17f),
      FontVariation.width(100f)
    )
  ),
  Font(
    resId = R.font.sf_pro,
    weight = FontWeight.SemiBold,
    variationSettings = FontVariation.Settings(
      FontVariation.weight(600),
      FontVariation.Setting("opsz", 17f),
      FontVariation.width(100f)
    )
  ),
  Font(
    resId = R.font.sf_pro,
    weight = FontWeight.Bold,
    variationSettings = FontVariation.Settings(
      FontVariation.weight(700),
      FontVariation.Setting("opsz", 17f),
      FontVariation.width(100f)
    )
  )
)

val SfProDisplayFamily = FontFamily(
  Font(
    resId = R.font.sf_pro,
    weight = FontWeight.Normal,
    variationSettings = FontVariation.Settings(
      FontVariation.weight(400),
      FontVariation.Setting("opsz", 28f),
      FontVariation.width(100f)
    )
  ),
  Font(
    resId = R.font.sf_pro,
    weight = FontWeight.Medium,
    variationSettings = FontVariation.Settings(
      FontVariation.weight(500),
      FontVariation.Setting("opsz", 28f),
      FontVariation.width(100f)
    )
  ),
  Font(
    resId = R.font.sf_pro,
    weight = FontWeight.SemiBold,
    variationSettings = FontVariation.Settings(
      FontVariation.weight(600),
      FontVariation.Setting("opsz", 28f),
      FontVariation.width(100f)
    )
  ),
  Font(
    resId = R.font.sf_pro,
    weight = FontWeight.Bold,
    variationSettings = FontVariation.Settings(
      FontVariation.weight(700),
      FontVariation.Setting("opsz", 28f),
      FontVariation.width(100f)
    )
  )
)

private val OpticalPlatformStyle = PlatformTextStyle(includeFontPadding = false)

/**
 * Apple Human Interface Guidelines (iOS Default / Large) type scale mapped to Material 3 slots.
 * All styles use the single bundled SF Pro variable typeface with optical sizing and a 12 sp floor.
 *
 * Large Title (34/41 Bold)   -> displaySmall
 * Title 1     (28/34 Bold)   -> headlineLarge
 * Title 2     (22/28 Bold)   -> headlineMedium
 * Title 3     (20/25 Semi)   -> titleLarge
 * Headline    (17/22 Semi)   -> titleMedium
 * Body        (17/22 Reg)    -> bodyLarge
 * Callout     (16/21 Semi)   -> labelLarge
 * Subhead     (15/20 Reg)    -> bodyMedium / titleSmall (Medium)
 * Footnote    (13/18 Reg)    -> bodySmall
 * Caption 1   (12/16 Med)    -> labelMedium
 * Caption 2   (12/16 Med)    -> labelSmall
 */
val AppTypography = Typography(
  displaySmall = TextStyle(
    fontFamily = SfProDisplayFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 34.sp,
    lineHeight = 41.sp,
    letterSpacing = 0.37.sp,
    platformStyle = OpticalPlatformStyle
  ),
  headlineLarge = TextStyle(
    fontFamily = SfProDisplayFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 28.sp,
    lineHeight = 34.sp,
    letterSpacing = 0.36.sp,
    platformStyle = OpticalPlatformStyle
  ),
  headlineMedium = TextStyle(
    fontFamily = SfProDisplayFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 22.sp,
    lineHeight = 28.sp,
    letterSpacing = (-0.26).sp,
    platformStyle = OpticalPlatformStyle
  ),
  titleLarge = TextStyle(
    fontFamily = SfProDisplayFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 20.sp,
    lineHeight = 25.sp,
    letterSpacing = (-0.45).sp,
    platformStyle = OpticalPlatformStyle
  ),
  titleMedium = TextStyle(
    fontFamily = SfProTextFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 17.sp,
    lineHeight = 22.sp,
    letterSpacing = (-0.43).sp,
    platformStyle = OpticalPlatformStyle
  ),
  titleSmall = TextStyle(
    fontFamily = SfProTextFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 15.sp,
    lineHeight = 20.sp,
    letterSpacing = (-0.23).sp,
    platformStyle = OpticalPlatformStyle
  ),
  bodyLarge = TextStyle(
    fontFamily = SfProTextFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 17.sp,
    lineHeight = 22.sp,
    letterSpacing = (-0.43).sp,
    platformStyle = OpticalPlatformStyle
  ),
  bodyMedium = TextStyle(
    fontFamily = SfProTextFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 20.sp,
    letterSpacing = (-0.23).sp,
    platformStyle = OpticalPlatformStyle
  ),
  bodySmall = TextStyle(
    fontFamily = SfProTextFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    letterSpacing = (-0.08).sp,
    platformStyle = OpticalPlatformStyle
  ),
  labelLarge = TextStyle(
    fontFamily = SfProTextFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 15.sp,
    lineHeight = 20.sp,
    letterSpacing = (-0.23).sp,
    platformStyle = OpticalPlatformStyle
  ),
  labelMedium = TextStyle(
    fontFamily = SfProTextFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.sp,
    platformStyle = OpticalPlatformStyle
  ),
  labelSmall = TextStyle(
    fontFamily = SfProTextFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.04.sp,
    fontFeatureSettings = "tnum",
    platformStyle = OpticalPlatformStyle
  )
)

// Tabular numeral styles powered by the same single SF Pro typeface (Caption 1 & Caption 2)
val MonoTimeStyle = TextStyle(
  fontFamily = SfProTextFamily,
  fontWeight = FontWeight.Medium,
  fontSize = 12.sp,
  lineHeight = 16.sp,
  letterSpacing = 0.sp,
  fontFeatureSettings = "tnum",
  platformStyle = OpticalPlatformStyle
)

val MonoCodeStyle = TextStyle(
  fontFamily = SfProTextFamily,
  fontWeight = FontWeight.Medium,
  fontSize = 12.sp,
  lineHeight = 16.sp,
  letterSpacing = 0.04.sp,
  fontFeatureSettings = "tnum",
  platformStyle = OpticalPlatformStyle
)

val RoomCodeStyle = TextStyle(
  fontFamily = SfProTextFamily,
  fontWeight = FontWeight.SemiBold,
  fontSize = 14.sp,
  lineHeight = 19.sp,
  letterSpacing = (-0.08).sp,
  fontFeatureSettings = "tnum",
  platformStyle = OpticalPlatformStyle
)

val TabularNumberStyle = TextStyle(
  fontFamily = SfProTextFamily,
  fontWeight = FontWeight.SemiBold,
  fontFeatureSettings = "tnum",
  platformStyle = OpticalPlatformStyle
)
