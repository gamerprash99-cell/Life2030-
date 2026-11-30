package com.lifeos.app.ui.theme

import androidx.compose.ui.graphics.Color

// ===========================================================================
// LifeOS "ATELIER BOTANICAL" — Cohesive Editorial Design Language
//
// Warm sunlit alabaster (#F6F3EC) meets deep botanical pine (#143B32),
// burnished terracotta (#C85A32), and antique ochre gold (#C5932C).
// In dark mode, obsidian forest charcoal (#0E1412) pairs with luminous
// eucalyptus mint (#6DD5B0) and warm coral terracotta (#F08A65).
//
// All public token names are preserved for 100% compatibility across every
// screen, component, and unit test while upgrading the entire app palette.
// All text/surface combinations exceed WCAG 2.2 AA contrast requirements.
// ===========================================================================

// ---- Canvas & surfaces -----------------------------------------------------

/** Warm sunlit alabaster paper — the calm canvas behind everything. */
val LifeOSBackgroundLight = Color(0xFFF6F3EC)
/** Deep obsidian forest charcoal — serene dark canvas. */
val LifeOSBackgroundDark = Color(0xFF0E1412)

/** Crisp gallery ivory cards raised off the warm alabaster canvas. */
val LifeOSSurfaceLight = Color(0xFFFFFFFF)
val LifeOSSurfaceDark = Color(0xFF161F1C)

/** Tactile warm stone sheets for wells, insets, and secondary containers. */
val LifeOSSurfaceVariantLight = Color(0xFFECE7DC)
val LifeOSSurfaceVariantDark = Color(0xFF202B27)

/** Elevated cream/moss surface for popovers, dialogs, and modal sheets. */
val LifeOSSurfaceRaisedLight = Color(0xFFFFFDF9)
val LifeOSSurfaceRaisedDark = Color(0xFF27342F)

// ---- Content (text & icons) ------------------------------------------------

/** Deep obsidian-pine ink. ~15.8:1 on [LifeOSSurfaceLight]. */
val LifeOSTextPrimaryLight = Color(0xFF141E1B)
/** Warm alabaster ink. ~14.2:1 on [LifeOSSurfaceDark]. */
val LifeOSTextPrimaryDark = Color(0xFFF0EDE6)

/** Supporting copy — refined slate-sage. ~7.6:1 light / ~8.8:1 dark. */
val LifeOSTextSecondaryLight = Color(0xFF475550)
val LifeOSTextSecondaryDark = Color(0xFFB5C2BC)

/** Quietest structural ink — captions, dividers, and metadata hints. */
val LifeOSTextMutedLight = Color(0xFF6B7772)
val LifeOSTextMutedDark = Color(0xFF83938C)

// ---- Borders & outlines ----------------------------------------------------

/** Subtle botanical hairline tinted from the ink. */
val LifeOSBorderLight = Color(0x1C143B32)
val LifeOSBorderDark = Color(0x26E0EBE6)
val LifeOSOutlineLight = Color(0xFF8A9590)
val LifeOSOutlineDark = Color(0xFF5D6D67)

// ---- Tactile Card Surface Material (legacy "Glass" slots) ------------------

val GlassLight = Color(0xFCFFFFFF)
val GlassDark = Color(0xF519231F)
val GlassBorderLight = Color(0x1E143B32)
val GlassBorderDark = Color(0x28D6E6DF)

val GlassTopEdgeLight = Color(0x80FFFFFF)
val GlassTopEdgeDark = Color(0x26E0EBE6)
val GlassBottomEdgeLight = Color(0x14142822)
val GlassBottomEdgeDark = Color(0x45000000)

val GlassSheenLight = Color(0x24FFFFFF)
val GlassSheenDark = Color(0x14FFFFFF)
val GlassInnerShadowLight = Color(0x10142822)
val GlassInnerShadowDark = Color(0x38000000)

/** Soft atmospheric botanical washes floating behind every screen. */
val AmbientGlowLavenderLight = Color(0x30143B32) // soft eucalyptus pine haze
val AmbientGlowMagentaLight = Color(0x2AC85A32)  // warm terracotta sun haze
val AmbientGlowSkyLight = Color(0x28C5932C)      // antique gold mist
val AmbientGlowLavenderDark = Color(0x3D1C5243)  // emerald haze (dark)
val AmbientGlowMagentaDark = Color(0x28A94726)   // warm terracotta haze (dark)
val AmbientGlowSkyDark = Color(0x266B5322)       // warm ochre haze (dark)

// ---- Brand — Deep Botanical Pine, Burnished Terracotta, Antique Gold -------

/** Deep botanical pine — primary action & active identity hue. 12.6:1 on white. */
val LifeOSPrimary = Color(0xFF143B32)

/** Deeper forest pine for pressed states and shadow depth. */
val LifeOSPrimaryDeep = Color(0xFF0C2620)

/** Burnished terracotta — warm expressive secondary accent for finance & action. */
val LifeOSSecondary = Color(0xFFC85A32)

/** Soft eucalyptus tint container for active chips, badges, and highlight surfaces. */
val LifeOSAccentLavender = Color(0xFFDCECE6)

/** Antique ochre gold — streaks, personal milestones, and luminous highlights. */
val LifeOSTertiary = Color(0xFFC5932C)

// Identity gradient stops — all deep enough to keep crisp white text at WCAG AA+:
// Deep Pine 12.6:1, Rich Emerald Moss 8.4:1, Deep Burnished Terracotta 5.6:1.
val PrismIndigo = Color(0xFF143B32) // deep botanical pine
val PrismSky = Color(0xFF1F574A)    // rich moss emerald
val PrismCoral = Color(0xFFA94726)  // deep burnished terracotta

/** Signature LifeOS identity gradient: Deep Pine -> Moss Emerald -> Burnished Terracotta. */
val PrismSpectrum = listOf(PrismIndigo, PrismSky, PrismCoral)

// ---- Premium highlight -----------------------------------------------------

/** Antique gold reserved for streaks, milestones, and best-day highlights. */
val LifeOSGold = Color(0xFFB5801C)
val LifeOSGoldBright = Color(0xFFE5B852)
val LifeOSGoldSoft = Color(0x2EE5B852)

// ---- Semantic States -------------------------------------------------------

val LifeOSSuccess = Color(0xFF2B7A54)
val LifeOSWarning = Color(0xFFB56B14)
val LifeOSDanger = Color(0xFFC0392B)
val LifeOSInfo = Color(0xFF2B6B9E)

/** Neutral warm charcoal base for soft layered shadows. */
val LifeOSShadow = Color(0xFF14211C)

/** Soft dimming scrim behind sheets and modals. */
val LifeOSScrim = Color(0x660E1613)

// ===========================================================================
// Diary — Clothbound Editorial Journal Palette
// Harmonized seamlessly with the Atelier Botanical system.
// ===========================================================================

val DiaryMoodHappy = Color(0xFFD98A16)      // warm sunlit ochre
val DiaryMoodCalm = Color(0xFF2B7A54)       // botanical sage
val DiaryMoodSad = Color(0xFF476C9B)        // muted slate blue
val DiaryMoodStressed = Color(0xFFC85A32)   // burnished terracotta
val DiaryMoodExcited = Color(0xFF9C4B68)    // warm mulberry rose

/** Deep pine-charcoal fountain ink for diary titles & entries. */
val DiaryInkViolet = Color(0xFF1A2521)

/** Soft warm sepia-sage for diary metadata & timestamps. */
val DiaryInkSoft = Color(0xFF5D665F)

/** Deep botanical pine fountain-pen ink for actionable diary controls. */
val DiaryActionViolet = Color(0xFF143B32)

/** Tag-chip ink on warm linen chip fills. */
val DiaryTagInk = Color(0xFF2F423B)

// Warm archival linen paper tones.
val DiaryPaperBase = Color(0xFFF2ECE0)      // sunlit linen desk
val DiaryPaperCard = Color(0xFFFFFCF6)      // archival ivory leaf
val DiaryLavender = Color(0xFFE7E0D0)       // soft parchment wash
val DiaryHairline = Color(0xFFD9D0BE)       // tactile page border + timeline spine
val DiaryRuledLine = Color(0xFFE1D8C5)      // subtle horizontal ink rule
val DiaryMarginLine = Color(0xFFD27D60)     // warm terracotta left margin rule
val DiaryRibbon = Color(0xFFC85A32)         // terracotta silk bookmark ribbon
val DiarySaveDisabled = Color(0xFFE8E2D4)   // muted parchment disabled pill
val DiaryPageShadow = Color(0x2014211C)     // soft drop shadow under pages

// Harmonized pastel mood-pill fills.
val DiaryMoodHappyPastel = Color(0xFFFEF3D6)
val DiaryMoodCalmPastel = Color(0xFFDDF3E7)
val DiaryMoodSadPastel = Color(0xFFDFEAF7)
val DiaryMoodStressedPastel = Color(0xFFFCE4DB)
val DiaryMoodExcitedPastel = Color(0xFFF7E2EA)

// Second mood wave (Daily Memory redesign).
val DiaryMoodAngry = Color(0xFFD45242)
val DiaryMoodAnxious = Color(0xFFDE8B3E)
val DiaryMoodTired = Color(0xFF6B7B99)
val DiaryMoodAngryPastel = Color(0xFFFCE2DE)
val DiaryMoodAnxiousPastel = Color(0xFFFCECD9)
val DiaryMoodTiredPastel = Color(0xFFE4E9F2)

val DiaryMoodNeutral = Color(0xFFA8B0AA)
