package com.lifeos.app.ui.journal

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.lifeos.app.ui.theme.DiaryHandwriting
import com.lifeos.app.ui.theme.FrauncesFamily
import com.lifeos.app.ui.theme.PlusJakartaFamily

/**
 * Brand-new Editorial Book & Fountain Ink design system for the rebuilt Journal module.
 * Adapts seamlessly to both Archival Cotton Paper (light) and Obsidian Folio (dark).
 */
@Immutable
data class JournalPalette(
    val isDark: Boolean,
    val canvas: Color,
    val paperLeaf: Color,
    val paperInset: Color,
    val hairline: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val forestInk: Color,
    val onForestInk: Color,
    val terracotta: Color,
    val onTerracotta: Color,
    val ochre: Color,
    val ruledLine: Color,
    val marginRule: Color,
    val positiveAccent: Color,
    val negativeAccent: Color,
    val neutralAccent: Color
)

private val LightJournalPalette = JournalPalette(
    isDark = false,
    canvas = Color(0xFFF7F2E8),
    paperLeaf = Color(0xFFFFFDF9),
    paperInset = Color(0xFFEFE8DA),
    hairline = Color(0xFFDDD3C2),
    inkPrimary = Color(0xFF1C1917),
    inkSecondary = Color(0xFF575049),
    inkMuted = Color(0xFF857B70),
    forestInk = Color(0xFF1B3B34),
    onForestInk = Color(0xFFFFFDF9),
    terracotta = Color(0xFFB84A2E),
    onTerracotta = Color(0xFFFFFDF9),
    ochre = Color(0xFFB8862D),
    ruledLine = Color(0xFFE6DEC9),
    marginRule = Color(0xFFD68D78),
    positiveAccent = Color(0xFF2D6A4F),
    negativeAccent = Color(0xFFB84A2E),
    neutralAccent = Color(0xFF6B6258)
)

private val DarkJournalPalette = JournalPalette(
    isDark = true,
    canvas = Color(0xFF121110),
    paperLeaf = Color(0xFF1C1A18),
    paperInset = Color(0xFF262320),
    hairline = Color(0xFF38332E),
    inkPrimary = Color(0xFFF2ECE1),
    inkSecondary = Color(0xFFC2B9AD),
    inkMuted = Color(0xFF8F867B),
    forestInk = Color(0xFF74C9AE),
    onForestInk = Color(0xFF0E211C),
    terracotta = Color(0xFFEA8B6D),
    onTerracotta = Color(0xFF2B120A),
    ochre = Color(0xFFE3BA66),
    ruledLine = Color(0xFF2E2A26),
    marginRule = Color(0xFF704639),
    positiveAccent = Color(0xFF74C9AE),
    negativeAccent = Color(0xFFEA8B6D),
    neutralAccent = Color(0xFFA89F94)
)

val LocalJournalPalette = staticCompositionLocalOf { LightJournalPalette }

/** Paper surface pattern in the writing studio. */
enum class JournalPaperPattern(val label: String) {
    RULED("Ruled"),
    DOTTED("Dot Grid"),
    PLAIN("Blank")
}

/** Typography style selectable in the writing studio. */
enum class JournalFontStyle(val label: String, val family: FontFamily) {
    EDITORIAL("Editorial", FrauncesFamily),
    CLEAN("Clean Sans", PlusJakartaFamily),
    HANDWRITTEN("Handwritten", DiaryHandwriting)
}

/** Per-entry stationery tint persisted via DiaryAttachment.ThemeStyle(key). */
enum class JournalStationery(
    val key: String,
    val label: String,
    val lightPaper: Color,
    val darkPaper: Color,
    val accent: Color
) {
    COTTON("journal_cotton", "Cotton", Color(0xFFFFFDF9), Color(0xFF1C1A18), Color(0xFF1B3B34)),
    PARCHMENT("journal_parchment", "Parchment", Color(0xFFFAF1DF), Color(0xFF241F17), Color(0xFFB8862D)),
    SAGE("journal_sage", "Sage Leaf", Color(0xFFEEF5F0), Color(0xFF16211C), Color(0xFF2D6A4F)),
    TERRACOTTA("journal_terracotta", "Clay Blush", Color(0xFFFAF0EB), Color(0xFF251A17), Color(0xFFB84A2E)),
    SLATE("journal_slate", "Rain Slate", Color(0xFFEEF2F6), Color(0xFF181D24), Color(0xFF3D5A80)),
    LAVENDER("journal_lavender", "Dusk Mist", Color(0xFFF3EFF7), Color(0xFF201C26), Color(0xFF6B5B8D));

    fun surfaceColor(isDark: Boolean): Color = if (isDark) darkPaper else lightPaper

    companion object {
        fun fromKey(key: String?): JournalStationery =
            entries.firstOrNull { it.key == key } ?: COTTON
    }
}

/** Mood chip background tint that adapts cleanly to light and dark themes. */
fun moodChipTint(moodKey: String?, isDark: Boolean): Color {
    val lower = moodKey.orEmpty().lowercase()
    return if (isDark) {
        when {
            "happy" in lower -> Color(0xFF332B1A)
            "calm" in lower -> Color(0xFF1A2D25)
            "excited" in lower -> Color(0xFF331F28)
            "sad" in lower -> Color(0xFF1C2633)
            "tired" in lower -> Color(0xFF292522)
            "anxious" in lower || "stressed" in lower || "angry" in lower -> Color(0xFF351F1B)
            else -> Color(0xFF262320)
        }
    } else {
        when {
            "happy" in lower -> Color(0xFFFCF0D4)
            "calm" in lower -> Color(0xFFDDF1E6)
            "excited" in lower -> Color(0xFFF6E0E7)
            "sad" in lower -> Color(0xFFDFE8F4)
            "tired" in lower -> Color(0xFFECE6DD)
            "anxious" in lower || "stressed" in lower || "angry" in lower -> Color(0xFFFAE2DA)
            else -> Color(0xFFEFE8DA)
        }
    }
}

@Composable
fun JournalTheme(
    darkTheme: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f,
    content: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val semantic = com.lifeos.app.ui.theme.LocalLifeOSSemanticColors.current
    val palette = JournalPalette(
        isDark = darkTheme,
        canvas = scheme.background,
        paperLeaf = scheme.surface,
        paperInset = scheme.surfaceVariant,
        hairline = scheme.outlineVariant,
        inkPrimary = scheme.onSurface,
        inkSecondary = scheme.onSurfaceVariant,
        inkMuted = scheme.onSurfaceVariant.copy(alpha = 0.72f),
        forestInk = scheme.primary,
        onForestInk = scheme.onPrimary,
        terracotta = scheme.primary,
        onTerracotta = scheme.onPrimary,
        ochre = scheme.tertiary,
        ruledLine = scheme.outlineVariant.copy(alpha = if (darkTheme) 0.55f else 0.85f),
        marginRule = scheme.primary.copy(alpha = if (darkTheme) 0.35f else 0.25f),
        positiveAccent = semantic.success,
        negativeAccent = scheme.error,
        neutralAccent = scheme.onSurfaceVariant
    )
    CompositionLocalProvider(LocalJournalPalette provides palette, content = content)
}

/** Draws subtle editorial ruled lines or dot grid directly onto the writing surface. */
fun Modifier.journalPaperPattern(
    pattern: JournalPaperPattern,
    lineColor: Color,
    marginColor: Color
): Modifier = drawBehind {
    when (pattern) {
        JournalPaperPattern.PLAIN -> Unit
        JournalPaperPattern.RULED -> {
            val spacingPx = 30.dp.toPx()
            val marginX = 28.dp.toPx()
            drawLine(
                color = marginColor.copy(alpha = 0.28f),
                start = Offset(marginX, 0f),
                end = Offset(marginX, size.height),
                strokeWidth = 1.dp.toPx()
            )
            var y = spacingPx
            while (y < size.height) {
                drawLine(
                    color = lineColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
                y += spacingPx
            }
        }
        JournalPaperPattern.DOTTED -> {
            val spacingPx = 22.dp.toPx()
            val radius = 1.25.dp.toPx()
            var y = spacingPx
            while (y < size.height) {
                var x = spacingPx
                while (x < size.width) {
                    drawCircle(
                        color = lineColor.copy(alpha = 0.9f),
                        radius = radius,
                        center = Offset(x, y)
                    )
                    x += spacingPx
                }
                y += spacingPx
            }
        }
    }
}
