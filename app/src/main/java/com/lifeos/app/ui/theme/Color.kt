package com.lifeos.app.ui.theme

import androidx.compose.ui.graphics.Color

// ===========================================================================
// LifeOS "CRISP SLATE & COBALT" — Native Grouped-List Design Language
//
// Default Light: Cool Alabaster grouped canvas (#F2F4F8), Pure White cards
// (#FFFFFF), High-Contrast Slate Ink (#0F172A), Royal Cobalt (#1D4ED8),
// Vivid Indigo-Sky (#0284C7), and Crisp Amber (#D97706).
//
// Default Dark: Deep Midnight Canvas (#0B0F17), Elevated Slate Card (#151B26),
// Crisp Cloud Ink (#F1F5F9), Luminous Cobalt (#60A5FA), and Ice Cyan (#38BDF8).
//
// All public token names are preserved for 100% compatibility across every
// screen, component, and unit test while upgrading the entire app palette.
// ===========================================================================

// ---- Canvas & surfaces -----------------------------------------------------

/** Cool alabaster grouped canvas — crisp contrast behind pure white cards. */
val LifeOSBackgroundLight = Color(0xFFF2F4F8)
/** Deep midnight navy-slate dark canvas. */
val LifeOSBackgroundDark = Color(0xFF0B0F17)

/** Pure white grouped card surface (light) & elevated slate surface (dark). */
val LifeOSSurfaceLight = Color(0xFFFFFFFF)
val LifeOSSurfaceDark = Color(0xFF151B26)

/** Subtle cool slate wells for segmented controls, inputs, and chips. */
val LifeOSSurfaceVariantLight = Color(0xFFE9EEF5)
val LifeOSSurfaceVariantDark = Color(0xFF1E2636)

/** Elevated surface for modal sheets and popovers. */
val LifeOSSurfaceRaisedLight = Color(0xFFFFFFFF)
val LifeOSSurfaceRaisedDark = Color(0xFF232C3D)

// ---- Content (text & icons) ------------------------------------------------

/** Deep slate ink. ~17.5:1 on white. */
val LifeOSTextPrimaryLight = Color(0xFF0F172A)
/** Crisp cloud ink. ~15.8:1 on dark surface. */
val LifeOSTextPrimaryDark = Color(0xFFF1F5F9)

/** Secondary supporting slate copy. */
val LifeOSTextSecondaryLight = Color(0xFF475569)
val LifeOSTextSecondaryDark = Color(0xFF94A3B8)

/** Quietest structural ink — captions, dividers, and metadata hints. */
val LifeOSTextMutedLight = Color(0xFF64748B)
val LifeOSTextMutedDark = Color(0xFF64748B)

// ---- Borders & outlines ----------------------------------------------------

/** Crisp hairline separators inspired by native iOS grouped lists. */
val LifeOSBorderLight = Color(0x160F172A)
val LifeOSBorderDark = Color(0x1FF1F5F9)
val LifeOSOutlineLight = Color(0xFF94A3B8)
val LifeOSOutlineDark = Color(0xFF334155)

// ---- Surface Material slots (legacy "Glass" names preserved) ---------------

val GlassLight = Color(0xFFFFFFFF)
val GlassDark = Color(0xFF151B26)
val GlassBorderLight = Color(0x140F172A)
val GlassBorderDark = Color(0x1FF1F5F9)

val GlassTopEdgeLight = Color(0xFFFFFFFF)
val GlassTopEdgeDark = Color(0x1AF1F5F9)
val GlassBottomEdgeLight = Color(0x120F172A)
val GlassBottomEdgeDark = Color(0x40000000)

val GlassSheenLight = Color(0x12FFFFFF)
val GlassSheenDark = Color(0x0AFFFFFF)
val GlassInnerShadowLight = Color(0x080F172A)
val GlassInnerShadowDark = Color(0x30000000)

/** Kept transparent/subtle for legacy ambient-glow slots (clean canvas preferred). */
val AmbientGlowLavenderLight = Color(0x00000000)
val AmbientGlowMagentaLight = Color(0x00000000)
val AmbientGlowSkyLight = Color(0x00000000)
val AmbientGlowLavenderDark = Color(0x00000000)
val AmbientGlowMagentaDark = Color(0x00000000)
val AmbientGlowSkyDark = Color(0x00000000)

// ---- Brand — Royal Cobalt, Sky Indigo, Crisp Amber -------------------------

/** Royal cobalt — primary action & active identity. */
val LifeOSPrimary = Color(0xFF1D4ED8)

/** Deeper cobalt for pressed states. */
val LifeOSPrimaryDeep = Color(0xFF1E40AF)

/** Crisp sky-blue accent for secondary actions and subtle badges. */
val LifeOSSecondary = Color(0xFF0284C7)

/** Soft ice-blue container for selected pills and active states. */
val LifeOSAccentLavender = Color(0xFFDBEAFE)

/** Refined warm amber for streaks and milestones. */
val LifeOSTertiary = Color(0xFFD97706)

// Identity gradient stops — cobalt spectrum maintaining WCAG AA+ under white:
val PrismIndigo = Color(0xFF1D4ED8) // royal cobalt
val PrismSky = Color(0xFF2563EB)    // vivid blue
val PrismCoral = Color(0xFF0284C7)  // crisp sky

/** Signature cobalt gradient. */
val PrismSpectrum = listOf(PrismIndigo, PrismSky, PrismCoral)

// ---- Highlight & Semantic States -------------------------------------------

val LifeOSGold = Color(0xFFD97706)
val LifeOSGoldBright = Color(0xFFFBBF24)
val LifeOSGoldSoft = Color(0x28FBBF24)

val LifeOSSuccess = Color(0xFF16A34A)
val LifeOSWarning = Color(0xFFD97706)
val LifeOSDanger = Color(0xFFDC2626)
val LifeOSInfo = Color(0xFF0284C7)

val LifeOSShadow = Color(0xFF0F172A)
val LifeOSScrim = Color(0x660B0F17)

// ===========================================================================
// Diary — Harmonized Slate & Cobalt Journal Palette Tokens
// ===========================================================================

val DiaryMoodHappy = Color(0xFFD97706)
val DiaryMoodCalm = Color(0xFF16A34A)
val DiaryMoodSad = Color(0xFF2563EB)
val DiaryMoodStressed = Color(0xFFDC2626)
val DiaryMoodExcited = Color(0xFF9333EA)

val DiaryInkViolet = Color(0xFF0F172A)
val DiaryInkSoft = Color(0xFF475569)
val DiaryActionViolet = Color(0xFF1D4ED8)
val DiaryTagInk = Color(0xFF1E3A8A)

val DiaryPaperBase = Color(0xFFF2F4F8)
val DiaryPaperCard = Color(0xFFFFFFFF)
val DiaryLavender = Color(0xFFE9EEF5)
val DiaryHairline = Color(0xFFE2E8F0)
val DiaryRuledLine = Color(0xFFE2E8F0)
val DiaryMarginLine = Color(0xFF93C5FD)
val DiaryRibbon = Color(0xFF1D4ED8)
val DiarySaveDisabled = Color(0xFFE2E8F0)
val DiaryPageShadow = Color(0x1A0F172A)

val DiaryMoodHappyPastel = Color(0xFFFEF3C7)
val DiaryMoodCalmPastel = Color(0xFFDCFCE7)
val DiaryMoodSadPastel = Color(0xFFDBEAFE)
val DiaryMoodStressedPastel = Color(0xFFFEE2E2)
val DiaryMoodExcitedPastel = Color(0xFFF3E8FF)

val DiaryMoodAngry = Color(0xFFDC2626)
val DiaryMoodAnxious = Color(0xFFD97706)
val DiaryMoodTired = Color(0xFF64748B)
val DiaryMoodAngryPastel = Color(0xFFFEE2E2)
val DiaryMoodAnxiousPastel = Color(0xFFFEF3C7)
val DiaryMoodTiredPastel = Color(0xFFE2E8F0)

val DiaryMoodNeutral = Color(0xFF94A3B8)
