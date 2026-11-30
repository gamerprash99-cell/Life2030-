package com.lifeos.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Curated user-selectable color palettes available in Settings → Appearance.
 * Every palette provides dedicated WCAG AA+ Light and Dark schemes.
 */
enum class AppThemePalette(
    val key: String,
    val label: String,
    val subtitle: String,
    val previewPrimary: Color,
    val previewSecondary: Color,
    val previewCanvasLight: Color,
    val previewCanvasDark: Color
) {
    SLATE_COBALT(
        key = "slate_cobalt",
        label = "Slate & Cobalt",
        subtitle = "Crisp alabaster & royal blue",
        previewPrimary = Color(0xFF1D4ED8),
        previewSecondary = Color(0xFF0284C7),
        previewCanvasLight = Color(0xFFF2F4F8),
        previewCanvasDark = Color(0xFF0B0F17)
    ),
    MONOCHROME_EMBER(
        key = "monochrome_ember",
        label = "Monochrome & Ember",
        subtitle = "Pure graphite & vermilion",
        previewPrimary = Color(0xFF111113),
        previewSecondary = Color(0xFFE11D48),
        previewCanvasLight = Color(0xFFF5F5F7),
        previewCanvasDark = Color(0xFF09090B)
    ),
    OCEAN_MINT(
        key = "ocean_mint",
        label = "Ocean & Sea Mint",
        subtitle = "Marine navy & fresh teal",
        previewPrimary = Color(0xFF0F3D5E),
        previewSecondary = Color(0xFF0D9488),
        previewCanvasLight = Color(0xFFF0F6F9),
        previewCanvasDark = Color(0xFF08121B)
    ),
    OBSIDIAN_GOLD(
        key = "obsidian_gold",
        label = "Obsidian & Gold",
        subtitle = "Refined charcoal & champagne",
        previewPrimary = Color(0xFF27272A),
        previewSecondary = Color(0xFFB8860B),
        previewCanvasLight = Color(0xFFF4F4F5),
        previewCanvasDark = Color(0xFF0C0C0E)
    );

    companion object {
        fun fromKey(key: String?): AppThemePalette {
            val normalized = key?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull {
                it.key.equals(normalized, ignoreCase = true) ||
                    it.name.equals(normalized, ignoreCase = true)
            } ?: SLATE_COBALT
        }
    }
}

val LocalAppThemePalette = staticCompositionLocalOf { AppThemePalette.SLATE_COBALT }

private fun lightSchemeFor(palette: AppThemePalette): ColorScheme = when (palette) {
    AppThemePalette.SLATE_COBALT -> lightColorScheme(
        primary = Color(0xFF1D4ED8),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDBEAFE),
        onPrimaryContainer = Color(0xFF1E3A8A),
        secondary = Color(0xFF0284C7),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE0F2FE),
        onSecondaryContainer = Color(0xFF0C4A6E),
        tertiary = Color(0xFFD97706),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFEF3C7),
        onTertiaryContainer = Color(0xFF78350F),
        background = Color(0xFFF2F4F8),
        onBackground = Color(0xFF0F172A),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF0F172A),
        surfaceVariant = Color(0xFFE9EEF5),
        onSurfaceVariant = Color(0xFF475569),
        surfaceContainerLow = Color(0xFFF8FAFC),
        surfaceContainerHighest = Color(0xFFE2E8F0),
        outline = Color(0xFF94A3B8),
        outlineVariant = Color(0xFFE2E8F0),
        error = Color(0xFFDC2626),
        onError = Color.White
    )

    AppThemePalette.MONOCHROME_EMBER -> lightColorScheme(
        primary = Color(0xFF18181B),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE4E4E7),
        onPrimaryContainer = Color(0xFF09090B),
        secondary = Color(0xFFE11D48),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFE4E6),
        onSecondaryContainer = Color(0xFF881337),
        tertiary = Color(0xFFEA580C),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFEDD5),
        onTertiaryContainer = Color(0xFF7C2D12),
        background = Color(0xFFF5F5F7),
        onBackground = Color(0xFF09090B),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF09090B),
        surfaceVariant = Color(0xFFECECEF),
        onSurfaceVariant = Color(0xFF52525B),
        surfaceContainerLow = Color(0xFFFAFAFB),
        surfaceContainerHighest = Color(0xFFE4E4E7),
        outline = Color(0xFFA1A1AA),
        outlineVariant = Color(0xFFE4E4E7),
        error = Color(0xFFDC2626),
        onError = Color.White
    )

    AppThemePalette.OCEAN_MINT -> lightColorScheme(
        primary = Color(0xFF0F4C81),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD7ECFA),
        onPrimaryContainer = Color(0xFF0A2E4D),
        secondary = Color(0xFF0D9488),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFCCFBF1),
        onSecondaryContainer = Color(0xFF134E4A),
        tertiary = Color(0xFF0284C7),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFE0F2FE),
        onTertiaryContainer = Color(0xFF0C4A6E),
        background = Color(0xFFF0F6F9),
        onBackground = Color(0xFF0C2233),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF0C2233),
        surfaceVariant = Color(0xFFE4EFF4),
        onSurfaceVariant = Color(0xFF476274),
        surfaceContainerLow = Color(0xFFF7FBFC),
        surfaceContainerHighest = Color(0xFFD9E7EE),
        outline = Color(0xFF8DA6B5),
        outlineVariant = Color(0xFFD8E6EE),
        error = Color(0xFFDC2626),
        onError = Color.White
    )

    AppThemePalette.OBSIDIAN_GOLD -> lightColorScheme(
        primary = Color(0xFF27272A),
        onPrimary = Color(0xFFFAFAFA),
        primaryContainer = Color(0xFFE7E5E4),
        onPrimaryContainer = Color(0xFF18181B),
        secondary = Color(0xFFB4831D),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFEF3C7),
        onSecondaryContainer = Color(0xFF6B4C0B),
        tertiary = Color(0xFF52525B),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFF4F4F5),
        onTertiaryContainer = Color(0xFF27272A),
        background = Color(0xFFF4F4F5),
        onBackground = Color(0xFF18181B),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF18181B),
        surfaceVariant = Color(0xFFEAEAEF),
        onSurfaceVariant = Color(0xFF52525B),
        surfaceContainerLow = Color(0xFFFAFAFB),
        surfaceContainerHighest = Color(0xFFE4E4E7),
        outline = Color(0xFFA1A1AA),
        outlineVariant = Color(0xFFE4E4E7),
        error = Color(0xFFDC2626),
        onError = Color.White
    )
}

private fun darkSchemeFor(palette: AppThemePalette): ColorScheme = when (palette) {
    AppThemePalette.SLATE_COBALT -> darkColorScheme(
        primary = Color(0xFF60A5FA),
        onPrimary = Color(0xFF0A1D3D),
        primaryContainer = Color(0xFF172B4D),
        onPrimaryContainer = Color(0xFFDBEAFE),
        secondary = Color(0xFF38BDF8),
        onSecondary = Color(0xFF082F49),
        secondaryContainer = Color(0xFF0E344B),
        onSecondaryContainer = Color(0xFFE0F2FE),
        tertiary = Color(0xFFFBBF24),
        onTertiary = Color(0xFF3B2203),
        tertiaryContainer = Color(0xFF422C08),
        onTertiaryContainer = Color(0xFFFEF3C7),
        background = Color(0xFF0B0F17),
        onBackground = Color(0xFFF1F5F9),
        surface = Color(0xFF151B26),
        onSurface = Color(0xFFF1F5F9),
        surfaceVariant = Color(0xFF1E2636),
        onSurfaceVariant = Color(0xFF94A3B8),
        surfaceContainerLow = Color(0xFF111620),
        surfaceContainerHighest = Color(0xFF252F42),
        outline = Color(0xFF475569),
        outlineVariant = Color(0xFF232D3F),
        error = Color(0xFFF87171),
        onError = Color(0xFF450A0A)
    )

    AppThemePalette.MONOCHROME_EMBER -> darkColorScheme(
        primary = Color(0xFFFAFAFA),
        onPrimary = Color(0xFF09090B),
        primaryContainer = Color(0xFF27272A),
        onPrimaryContainer = Color(0xFFFAFAFA),
        secondary = Color(0xFFFB7185),
        onSecondary = Color(0xFF4C0519),
        secondaryContainer = Color(0xFF4C0F1D),
        onSecondaryContainer = Color(0xFFFFE4E6),
        tertiary = Color(0xFFFB923C),
        onTertiary = Color(0xFF431407),
        tertiaryContainer = Color(0xFF431E0C),
        onTertiaryContainer = Color(0xFFFFEDD5),
        background = Color(0xFF09090B),
        onBackground = Color(0xFFFAFAFA),
        surface = Color(0xFF141417),
        onSurface = Color(0xFFFAFAFA),
        surfaceVariant = Color(0xFF202024),
        onSurfaceVariant = Color(0xFFA1A1AA),
        surfaceContainerLow = Color(0xFF101013),
        surfaceContainerHighest = Color(0xFF27272A),
        outline = Color(0xFF52525B),
        outlineVariant = Color(0xFF26262A),
        error = Color(0xFFF87171),
        onError = Color(0xFF450A0A)
    )

    AppThemePalette.OCEAN_MINT -> darkColorScheme(
        primary = Color(0xFF56CCF2),
        onPrimary = Color(0xFF062336),
        primaryContainer = Color(0xFF103550),
        onPrimaryContainer = Color(0xFFD7ECFA),
        secondary = Color(0xFF2DD4BF),
        onSecondary = Color(0xFF042F2E),
        secondaryContainer = Color(0xFF113F3C),
        onSecondaryContainer = Color(0xFFCCFBF1),
        tertiary = Color(0xFF38BDF8),
        onTertiary = Color(0xFF082F49),
        tertiaryContainer = Color(0xFF0F354D),
        onTertiaryContainer = Color(0xFFE0F2FE),
        background = Color(0xFF08121B),
        onBackground = Color(0xFFEBF4FA),
        surface = Color(0xFF111F2C),
        onSurface = Color(0xFFEBF4FA),
        surfaceVariant = Color(0xFF1A2C3D),
        onSurfaceVariant = Color(0xFF8EA7BA),
        surfaceContainerLow = Color(0xFF0D1823),
        surfaceContainerHighest = Color(0xFF22364A),
        outline = Color(0xFF3E576B),
        outlineVariant = Color(0xFF1F3244),
        error = Color(0xFFF87171),
        onError = Color(0xFF450A0A)
    )

    AppThemePalette.OBSIDIAN_GOLD -> darkColorScheme(
        primary = Color(0xFFE5C158),
        onPrimary = Color(0xFF291F05),
        primaryContainer = Color(0xFF3A2E10),
        onPrimaryContainer = Color(0xFFFEF3C7),
        secondary = Color(0xFFD4AF37),
        onSecondary = Color(0xFF261D04),
        secondaryContainer = Color(0xFF362B0E),
        onSecondaryContainer = Color(0xFFFEF3C7),
        tertiary = Color(0xFFA1A1AA),
        onTertiary = Color(0xFF18181B),
        tertiaryContainer = Color(0xFF27272A),
        onTertiaryContainer = Color(0xFFF4F4F5),
        background = Color(0xFF0C0C0E),
        onBackground = Color(0xFFF4F4F5),
        surface = Color(0xFF16161A),
        onSurface = Color(0xFFF4F4F5),
        surfaceVariant = Color(0xFF222228),
        onSurfaceVariant = Color(0xFFA1A1AA),
        surfaceContainerLow = Color(0xFF121215),
        surfaceContainerHighest = Color(0xFF2A2A32),
        outline = Color(0xFF52525B),
        outlineVariant = Color(0xFF27272E),
        error = Color(0xFFF87171),
        onError = Color(0xFF450A0A)
    )
}

@Immutable
data class GlassColors(
    val surface: Color,
    val border: Color,
    val topEdge: Color,
    val bottomEdge: Color,
    val sheen: Color,
    val innerShadow: Color
)

val LocalGlassColors = staticCompositionLocalOf {
    GlassColors(
        surface = GlassLight,
        border = GlassBorderLight,
        topEdge = GlassTopEdgeLight,
        bottomEdge = GlassBottomEdgeLight,
        sheen = GlassSheenLight,
        innerShadow = GlassInnerShadowLight
    )
}

@Immutable
data class AmbientGlowColors(val primary: Color, val secondary: Color, val tertiary: Color)

val LocalAmbientGlowColors = staticCompositionLocalOf {
    AmbientGlowColors(
        primary = Color.Transparent,
        secondary = Color.Transparent,
        tertiary = Color.Transparent
    )
}

@Immutable
data class LifeOSSemanticColors(
    val success: Color,
    val onSuccess: Color,
    val warning: Color,
    val onWarning: Color,
    val info: Color,
    val border: Color,
    val muted: Color,
    val gold: Color,
    val goldSoft: Color,
    val shadow: Color,
)

val LocalLifeOSSemanticColors = staticCompositionLocalOf {
    LifeOSSemanticColors(
        success = LifeOSSuccess,
        onSuccess = Color.White,
        warning = LifeOSWarning,
        onWarning = Color.White,
        info = LifeOSInfo,
        border = LifeOSBorderLight,
        muted = LifeOSTextMutedLight,
        gold = LifeOSGold,
        goldSoft = LifeOSGoldSoft,
        shadow = LifeOSShadow,
    )
}

@Composable
fun LifeOSTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    palette: AppThemePalette = AppThemePalette.SLATE_COBALT,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) darkSchemeFor(palette) else lightSchemeFor(palette)

    val glassColors = GlassColors(
        surface = colorScheme.surface,
        border = colorScheme.outlineVariant,
        topEdge = if (darkTheme) Color.White.copy(alpha = 0.08f) else Color.White,
        bottomEdge = if (darkTheme) Color.Black.copy(alpha = 0.3f) else colorScheme.outlineVariant,
        sheen = if (darkTheme) Color.White.copy(alpha = 0.04f) else Color.White.copy(alpha = 0.2f),
        innerShadow = if (darkTheme) Color.Black.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.04f)
    )

    val ambientGlowColors = AmbientGlowColors(
        primary = Color.Transparent,
        secondary = Color.Transparent,
        tertiary = Color.Transparent
    )

    val semanticColors = if (darkTheme) {
        LifeOSSemanticColors(
            success = Color(0xFF4ADE80),
            onSuccess = Color(0xFF052E16),
            warning = Color(0xFFFBBF24),
            onWarning = Color(0xFF3B2203),
            info = Color(0xFF38BDF8),
            border = colorScheme.outlineVariant,
            muted = colorScheme.onSurfaceVariant,
            gold = Color(0xFFFBBF24),
            goldSoft = Color(0x28FBBF24),
            shadow = Color.Black,
        )
    } else {
        LifeOSSemanticColors(
            success = Color(0xFF16A34A),
            onSuccess = Color.White,
            warning = Color(0xFFD97706),
            onWarning = Color.White,
            info = Color(0xFF0284C7),
            border = colorScheme.outlineVariant,
            muted = colorScheme.onSurfaceVariant,
            gold = Color(0xFFD97706),
            goldSoft = Color(0x24D97706),
            shadow = Color(0xFF0F172A),
        )
    }

    CompositionLocalProvider(
        LocalAppThemePalette provides palette,
        LocalGlassColors provides glassColors,
        LocalAmbientGlowColors provides ambientGlowColors,
        LocalLifeOSSemanticColors provides semanticColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LifeOSTypography,
            shapes = LifeOSShapes,
            content = content
        )
    }
}
