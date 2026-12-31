package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// OKLCH-Derived Apple HIG Brand Seed Tokens (Coral-Orange h=34°, harmonized with MON 31 icon)
val BrandVermilion = Color(0xFFE96143)          // oklch(0.660 0.175 34) — soft coral-orange dot & glow
val BrandBurntOrange = Color(0xFFBE3F22)        // oklch(0.545 0.168 34) — WCAG AA primary interactive
val BrandGradientTop = Color(0xFFF36F4E)        // oklch(0.695 0.170 35) — icon badge gradient top
val BrandGradientBottom = Color(0xFFDE442A)     // oklch(0.605 0.195 32) — icon badge gradient bottom
val IconBackgroundPeach = Color(0xFFFFD3C7)     // Soft peach background of Asset 1 app icon

// Light Mode — Whisper-Warm Alabaster Canvas & Pure White Inset Grouped Cards (WCAG AA/AAA)
// Neutral ramp: h≈55–60°, ultra-low chroma (0.003–0.010)
val LightBackground = Color(0xFFF6F3F1)             // oklch(0.966 0.004 60)
val LightSurface = Color(0xFFF6F3F1)
val LightSurfaceContainerLowest = Color(0xFFFCFAF8) // oklch(0.985 0.003 60)
val LightSurfaceContainerLow = Color(0xFFFFFFFF)    // Pure white lifted container
val LightSurfaceContainer = Color(0xFFFFFFFF)       // Crisp white Inset Grouped cards (surfaceVariant)
val LightSurfaceContainerHigh = Color(0xFFEEEAE7)   // oklch(0.938 0.006 58) — muted recess pills
val LightSurfaceContainerHighest = Color(0xFFE4DEDB)// oklch(0.905 0.008 56) — strong muted fill

val LightOutline = Color(0xFFDDD8D4)                // oklch(0.885 0.008 55) — hairline rim
val LightOutlineVariant = Color(0xFFC5BEB9)         // oklch(0.805 0.010 55) — decorative divider
val LightControlBorder = Color(0xFF8C8480)          // >= 3.3:1 on #F6F3F1 for radio/control rings
val LightOnSurface = Color(0xFF181412)              // oklch(0.195 0.008 50) — 18.30:1 on white
val LightOnSurfaceVariant = Color(0xFF534D4A)       // oklch(0.425 0.010 50) — 8.31:1 on white
val LightInkMuted = Color(0xFF6C6663)               // oklch(0.515 0.009 50) — 5.65:1 on white

val LightPrimary = Color(0xFFBE3F22)                // oklch(0.545 0.168 34) — 5.35:1 vs white
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFFFE6DF)       // oklch(0.945 0.030 36)
val LightOnPrimaryContainer = Color(0xFF5D1607)     // oklch(0.320 0.105 34) — 11.14:1 on container

val LightSecondary = Color(0xFF5F544E)              // oklch(0.455 0.018 50) — warm graphite
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFEDE7E4)     // oklch(0.932 0.008 55)
val LightOnSecondaryContainer = Color(0xFF231E1B)   // oklch(0.240 0.010 50)

// Distinct OKLCH Semantic Statuses (Light)
val LightEmerald = Color(0xFF006E35)                // oklch(0.470 0.125 152) — 5.60:1 on bg, 6.40:1 on card
val LightEmeraldContainer = Color(0xFFE0F5E5)       // oklch(0.950 0.030 152)
val LightEmeraldBorder = Color(0xFFAAD8B5)          // oklch(0.840 0.068 152)

val LightTertiary = Color(0xFF8D5200)               // oklch(0.495 0.120 68) — Amber 5.56:1 on bg
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFFFEFD5)      // oklch(0.958 0.038 78)
val LightOnTertiaryContainer = Color(0xFF3A1F00)
val LightAmberBorder = Color(0xFFEDCDA1)            // oklch(0.865 0.068 75)

val LightError = Color(0xFFAC1E37)                  // oklch(0.485 0.175 18) — Crimson 6.00:1 on bg
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFE8E8)         // oklch(0.952 0.028 18)
val LightOnErrorContainer = Color(0xFF470815)
val LightErrorBorder = Color(0xFFF7BFBF)            // oklch(0.855 0.065 18)

val LightDotMatrix = Color(0xFFE0DBD8)              // oklch(0.895 0.007 56)
val LightFloatingPillBg = Color(0xF2FBFAF9)         // Frosted alabaster floating chrome
val LightFloatingPillActive = Color(0xFFFFE6DF)
val LightShimmerBase = Color(0xFFEAE7E5)            // oklch(0.930 0.005 58)
val LightShimmerHighlight = Color(0xFFFFFFFF)

// Dark Mode — Near-Black OLED Neutral Base & Elevated Charcoal Cards (WCAG AA/AAA)
// Neutral ramp: h≈55°, ultra-low chroma (0.003–0.008) to avoid brown cast and halation
val DarkBackground = Color(0xFF09090A)              // Near-black OLED neutral
val DarkSurface = Color(0xFF09090A)
val DarkSurfaceContainerLowest = Color(0xFF050506)
val DarkSurfaceContainerLow = Color(0xFF100E0D)     // oklch(0.165 0.004 55)
val DarkSurfaceContainer = Color(0xFF191715)        // oklch(0.205 0.004 55) — elevated charcoal card
val DarkSurfaceContainerHigh = Color(0xFF252221)    // oklch(0.255 0.005 55) — muted recess pills
val DarkSurfaceContainerHighest = Color(0xFF322E2C) // oklch(0.305 0.006 55) — strong muted fill

val DarkOutline = Color(0xFF322E2C)                 // oklch(0.305 0.006 55) — hairline rim
val DarkOutlineVariant = Color(0xFF4A4542)          // oklch(0.395 0.008 55) — decorative divider
val DarkControlBorder = Color(0xFF706A66)           // >= 3.3:1 on #191715 / 3.8:1 on #09090A for control rings
val DarkOnSurface = Color(0xFFF2EFED)               // oklch(0.955 0.004 60) — 15.62:1 on card
val DarkOnSurfaceVariant = Color(0xFFB3AEAB)        // oklch(0.755 0.007 55) — 8.14:1 on card
val DarkInkMuted = Color(0xFF8B8784)                // oklch(0.625 0.007 55) — 5.02:1 on card

val DarkPrimary = Color(0xFFF57F65)                 // oklch(0.725 0.150 34) — 7.33:1 vs #250602
val DarkOnPrimary = Color(0xFF250602)               // oklch(0.180 0.055 34)
val DarkPrimaryContainer = Color(0xFF4A1D13)        // oklch(0.295 0.072 34)
val DarkOnPrimaryContainer = Color(0xFFFFDDD3)      // oklch(0.925 0.042 36) — 11.20:1 on container

val DarkSecondary = Color(0xFFC0B9B5)               // oklch(0.790 0.010 55)
val DarkOnSecondary = Color(0xFF231E1B)
val DarkSecondaryContainer = Color(0xFF282422)      // oklch(0.265 0.006 55)
val DarkOnSecondaryContainer = Color(0xFFEBE7E4)    // oklch(0.930 0.006 55)

// Distinct OKLCH Semantic Statuses (Dark)
val DarkEmerald = Color(0xFF72CB8C)                 // oklch(0.770 0.125 152) — 8.08:1 on bg, 9.05:1 on card
val DarkEmeraldContainer = Color(0xFF0C2715)        // oklch(0.245 0.048 152)
val DarkEmeraldBorder = Color(0xFF275134)           // oklch(0.395 0.068 152)

val DarkTertiary = Color(0xFFEDB45B)                // oklch(0.805 0.125 76) — Amber 8.30:1 on bg
val DarkOnTertiary = Color(0xFF2D1900)
val DarkTertiaryContainer = Color(0xFF352004)       // oklch(0.265 0.052 72)
val DarkOnTertiaryContainer = Color(0xFFFFDFB0)
val DarkAmberBorder = Color(0xFF664410)             // oklch(0.415 0.080 72)

val DarkError = Color(0xFFF87981)                   // oklch(0.725 0.155 18) — Crimson 6.27:1 on bg
val DarkOnError = Color(0xFF3A070F)
val DarkErrorContainer = Color(0xFF3C1115)          // oklch(0.250 0.068 18)
val DarkOnErrorContainer = Color(0xFFFFDADF)
val DarkErrorBorder = Color(0xFF7B2F35)             // oklch(0.415 0.105 18)

val DarkDotMatrix = Color(0xFF1C1A19)               // oklch(0.220 0.004 55)
val DarkFloatingPillBg = Color(0xEB191715)          // Frosted charcoal floating chrome
val DarkFloatingPillActive = Color(0xFF4A1D13)
val DarkShimmerBase = Color(0xFF1B1918)
val DarkShimmerHighlight = Color(0xFF2C2928)

// Tactile Design 5-Plane Surface & Hairline Tokens (Light)
val LightGround = Color(0xFFF3F1EE)                 // Subtle warm neutral ground so raised white pops
val LightPanel = Color(0xFFFAF8F6)                  // Quiet structural panel
val LightRaised = Color(0xFFFFFFFF)                 // Crisp white tactile object
val LightWell = Color(0xFFEBE8E4)                   // Recessed input/track well
val LightOverlay = Color(0xFFFCFBFA)                // Elevated sheet/modal/popover
val LightHairline = Color(0x1A181412)               // 0.5dp quiet ring/divider (10% ink)
val LightHairlineStrong = Color(0x2B181412)         // 0.5dp firmer ring (17% ink)
val LightTopHighlight = Color(0xCCFFFFFF)           // Subtle specular top bevel
val LightInnerShadow = Color(0x14181412)            // Recessed well top shadow
val LightShadowInk = Color(0xFF14110F)              // Tight crisp neutral drop shadow ink

// Tactile Design 5-Plane Surface & Hairline Tokens (Dark)
val DarkGround = Color(0xFF0A0A0B)                  // Quiet near-black ground
val DarkPanel = Color(0xFF121112)                   // Panel 1 step lighter
val DarkRaised = Color(0xFF1D1B1A)                  // Raised object 2 steps lighter
val DarkWell = Color(0xFF060607)                    // Recessed input/track well
val DarkOverlay = Color(0xFF171616)                 // Elevated sheet/modal/popover
val DarkHairline = Color(0x1AFFFFFF)                // 0.5dp solid subtle white outline (10%)
val DarkHairlineStrong = Color(0x2BFFFFFF)          // 0.5dp firmer outline (17%)
val DarkTopHighlight = Color(0x18FFFFFF)            // Subtle top specular rim
val DarkInnerShadow = Color(0x66000000)             // Recessed well top shadow
val DarkShadowInk = Color(0xFF000000)               // Tight pure black drop shadow ink

