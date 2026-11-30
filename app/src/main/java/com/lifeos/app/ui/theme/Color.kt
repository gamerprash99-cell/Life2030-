package com.lifeos.app.ui.theme

import androidx.compose.ui.graphics.Color

// ===========================================================================
// LifeOS "EDITORIAL PAPER & WARM INK" — Unified Stationery Design Language
//
// Light: Archival Cotton Paper (#F7F2E8) meets Crisp Cotton Leaves (#FFFDF9),
// Warm Espresso Ink (#1C1917), Deep Ink Forest (#1B3B34), Burnt Terracotta
// Wax Seal (#B84A2E), and Antique Ochre (#B8862D).
//
// Dark: Warm Charcoal Folio (#121110) meets Warm Graphite Paper (#1C1A18),
// Warm Linen Ink (#F2ECE1), Luminous Eucalyptus Sage (#74C9AE), Soft
// Terracotta (#EA8B6D), and Warm Gold (#E3BA66).
//
// All public token names are preserved for 100% compatibility across every
// screen, component, and unit test while upgrading the entire app palette.
// All text/surface combinations exceed WCAG 2.2 AA contrast requirements.
// ===========================================================================

// ---- Canvas & surfaces -----------------------------------------------------

/** Archival cotton paper — the calm tactile canvas behind every screen. */
val LifeOSBackgroundLight = Color(0xFFF7F2E8)
/** Warm charcoal folio — serene editorial dark canvas. */
val LifeOSBackgroundDark = Color(0xFF121110)

/** Crisp cotton-paper leaf cards raised subtly off the canvas. */
val LifeOSSurfaceLight = Color(0xFFFFFDF9)
val LifeOSSurfaceDark = Color(0xFF1C1A18)

/** Warm linen inset wells for secondary containers, tracks, and chips. */
val LifeOSSurfaceVariantLight = Color(0xFFEFE9DC)
val LifeOSSurfaceVariantDark = Color(0xFF272420)

/** Elevated ivory/graphite surface for popovers, dialogs, and modal sheets. */
val LifeOSSurfaceRaisedLight = Color(0xFFFFFEFB)
val LifeOSSurfaceRaisedDark = Color(0xFF302C27)

// ---- Content (text & icons) ------------------------------------------------

/** Warm espresso fountain ink. ~16.8:1 on [LifeOSSurfaceLight]. */
val LifeOSTextPrimaryLight = Color(0xFF1C1917)
/** Warm archival linen ink. ~15.4:1 on [LifeOSSurfaceDark]. */
val LifeOSTextPrimaryDark = Color(0xFFF2ECE1)

/** Supporting copy — warm umber-slate. ~7.4:1 light / ~9.2:1 dark. */
val LifeOSTextSecondaryLight = Color(0xFF575049)
val LifeOSTextSecondaryDark = Color(0xFFC2B9AC)

/** Quietest structural ink — captions, dividers, and metadata hints. */
val LifeOSTextMutedLight = Color(0xFF787067)
val LifeOSTextMutedDark = Color(0xFF8E8579)

// ---- Borders & outlines ----------------------------------------------------

/** Crisp stationery hairline tinted from warm espresso ink. */
val LifeOSBorderLight = Color(0x221C1917)
val LifeOSBorderDark = Color(0x28F2ECE1)
val LifeOSOutlineLight = Color(0xFF968D82)
val LifeOSOutlineDark = Color(0xFF665F57)

// ---- Tactile Paper Surface Material (legacy "Glass" slots) -----------------

val GlassLight = Color(0xFCFFFDF9)
val GlassDark = Color(0xF81C1A18)
val GlassBorderLight = Color(0x241C1917)
val GlassBorderDark = Color(0x2AEBE3D5)

val GlassTopEdgeLight = Color(0xCCFFFFFF)
val GlassTopEdgeDark = Color(0x26F2ECE1)
val GlassBottomEdgeLight = Color(0x181C1917)
val GlassBottomEdgeDark = Color(0x4D000000)

val GlassSheenLight = Color(0x28FFFFFF)
val GlassSheenDark = Color(0x12FFFFFF)
val GlassInnerShadowLight = Color(0x101C1917)
val GlassInnerShadowDark = Color(0x3D000000)

/** Delicate sunlit paper washes floating behind every screen. */
val AmbientGlowLavenderLight = Color(0x221B3B34) // soft ink forest mist
val AmbientGlowMagentaLight = Color(0x22B84A2E)  // warm terracotta sun wash
val AmbientGlowSkyLight = Color(0x24B8862D)      // antique ochre haze
val AmbientGlowLavenderDark = Color(0x2E24574A)  // deep forest aura (dark)
val AmbientGlowMagentaDark = Color(0x249E4026)   // warm ember wash (dark)
val AmbientGlowSkyDark = Color(0x2270531F)       // antique brass haze (dark)

// ---- Brand — Deep Ink Forest, Burnt Terracotta Wax Seal, Antique Ochre -----

/** Deep ink forest — primary action & active editorial identity. 12.1:1 on paper. */
val LifeOSPrimary = Color(0xFF1B3B34)

/** Deeper forest ink for pressed states and grounded depth. */
val LifeOSPrimaryDeep = Color(0xFF102722)

/** Burnt terracotta wax seal — expressive secondary accent for highlights & action. */
val LifeOSSecondary = Color(0xFFB84A2E)

/** Soft eucalyptus linen container for active chips, badges, and selected states. */
val LifeOSAccentLavender = Color(0xFFDFECE7)

/** Antique ochre — streaks, weather sun, milestones, and warm metallic accents. */
val LifeOSTertiary = Color(0xFFB8862D)

// Identity gradient stops — deep editorial inks maintaining WCAG AA+ under white:
val PrismIndigo = Color(0xFF1B3B34) // deep ink forest
val PrismSky = Color(0xFF28554A)    // botanical spruce
val PrismCoral = Color(0xFFA64126)  // burnt terracotta seal

/** Signature LifeOS editorial ink gradient. */
val PrismSpectrum = listOf(PrismIndigo, PrismSky, PrismCoral)

// ---- Premium highlight -----------------------------------------------------

/** Antique ochre gold reserved for streaks, weather warmth, and milestones. */
val LifeOSGold = Color(0xFFB07D22)
val LifeOSGoldBright = Color(0xFFE3BA66)
val LifeOSGoldSoft = Color(0x2CE3BA66)

// ---- Semantic States -------------------------------------------------------

val LifeOSSuccess = Color(0xFF2D7652)
val LifeOSWarning = Color(0xFFB86C18)
val LifeOSDanger = Color(0xFFB8332A)
val LifeOSInfo = Color(0xFF2E648F)

/** Warm espresso shadow base for soft stationery lift. */
val LifeOSShadow = Color(0xFF1C1713)

/** Soft dimming scrim behind sheets and modals. */
val LifeOSScrim = Color(0x6B12100E)

// ===========================================================================
// Diary — Editorial Paper & Warm Ink Journal Palette
// ===========================================================================

val DiaryMoodHappy = Color(0xFFD18617)      // sunlit ochre
val DiaryMoodCalm = Color(0xFF2D7652)       // botanical sage
val DiaryMoodSad = Color(0xFF476994)        // fountain slate blue
val DiaryMoodStressed = Color(0xFFB84A2E)   // burnt terracotta
val DiaryMoodExcited = Color(0xFF9C4762)    // vintage mulberry rose

/** Warm espresso fountain ink for diary titles & entries. */
val DiaryInkViolet = Color(0xFF1C1917)

/** Warm sepia-umber for diary metadata, timestamps, and captions. */
val DiaryInkSoft = Color(0xFF635B52)

/** Deep ink forest for actionable diary controls. */
val DiaryActionViolet = Color(0xFF1B3B34)

/** Tag-chip ink on warm parchment chip fills. */
val DiaryTagInk = Color(0xFF2E3834)

// Archival cotton paper tones.
val DiaryPaperBase = Color(0xFFF7F2E8)      // archival cotton paper desk
val DiaryPaperCard = Color(0xFFFFFDF9)      // crisp cotton journal leaf
val DiaryLavender = Color(0xFFEFE8DA)       // warm parchment wash
val DiaryHairline = Color(0xFFDDD3C2)       // crisp stationery border + spine
val DiaryRuledLine = Color(0xFFE4DAC8)      // subtle horizontal ink rule
val DiaryMarginLine = Color(0xFFCE7C64)     // terracotta left margin rule
val DiaryRibbon = Color(0xFFB84A2E)         // burnt terracotta bookmark ribbon
val DiarySaveDisabled = Color(0xFFE8E1D3)   // muted parchment disabled pill
val DiaryPageShadow = Color(0x221C1713)     // warm paper shadow

// Harmonized editorial mood-pill fills.
val DiaryMoodHappyPastel = Color(0xFFFCF0D4)
val DiaryMoodCalmPastel = Color(0xFFDDF1E6)
val DiaryMoodSadPastel = Color(0xFFDFE8F4)
val DiaryMoodStressedPastel = Color(0xFFFAE2DA)
val DiaryMoodExcitedPastel = Color(0xFFF6E0E7)

// Extended mood wave (Daily Memory palette).
val DiaryMoodAngry = Color(0xFFC74636)
val DiaryMoodAnxious = Color(0xFFD48232)
val DiaryMoodTired = Color(0xFF64738E)
val DiaryMoodAngryPastel = Color(0xFFFBE0DC)
val DiaryMoodAnxiousPastel = Color(0xFFFCEAD6)
val DiaryMoodTiredPastel = Color(0xFFE3E7F0)

val DiaryMoodNeutral = Color(0xFFA39B91)
