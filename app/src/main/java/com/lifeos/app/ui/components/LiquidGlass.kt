package com.lifeos.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lifeos.app.ui.theme.LifeOSElevation
import com.lifeos.app.ui.theme.LifeOSRadius
import com.lifeos.app.ui.theme.LifeOSSpacing
import com.lifeos.app.ui.theme.LocalAmbientGlowColors
import com.lifeos.app.ui.theme.LocalGlassColors
import com.lifeos.app.ui.theme.LocalLifeOSSemanticColors
import com.lifeos.app.ui.theme.PrismCoral
import com.lifeos.app.ui.theme.PrismIndigo
import com.lifeos.app.ui.theme.PrismSky
import com.lifeos.app.ui.theme.PrismSpectrum

/**
 * Editorial Paper & Warm Ink Tactile Surface — crisp elevated cotton-paper card
 * with a refined directional hairline border, soft warm ambient lift, and a
 * whisper of accent ink wash. Keeps all legacy `liquidGlass` call-site
 * signatures intact across every LifeOS screen.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(LifeOSRadius.xlarge),
    tint: Color? = null,
    interactive: Boolean = false,
    pressed: Boolean = false,
    elevation: Dp = 3.dp
): Modifier {
    val glass = LocalGlassColors.current
    val shadowBase = LocalLifeOSSemanticColors.current.shadow
    val lift = if (pressed) 1f else 0f
    return this
        .shadow(
            elevation = if (pressed) (elevation * 0.65f).coerceAtLeast(1.dp) else elevation,
            shape = shape,
            ambientColor = shadowBase.copy(alpha = 0.07f + 0.02f * lift),
            spotColor = shadowBase.copy(alpha = 0.13f + 0.04f * lift)
        )
        .clip(shape)
        .drawBehind {
            val w = size.width
            val h = size.height
            val rimPath = Path().apply {
                addOutline(shape.createOutline(size, layoutDirection, this@drawBehind))
            }

            // 1. Archival paper card fill with gentle top edge daylight
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lerp(glass.surface, Color.White, 0.03f + 0.015f * lift),
                        glass.surface
                    ),
                    startY = 0f,
                    endY = h
                ),
                topLeft = Offset.Zero,
                size = Size(w, h)
            )

            // 2. Delicate editorial ink tint wash when accented
            if (tint != null) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            tint.copy(alpha = 0.05f + 0.035f * lift),
                            tint.copy(alpha = 0.012f + 0.015f * lift)
                        ),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    ),
                    topLeft = Offset.Zero,
                    size = Size(w, h)
                )
            }

            // 3. Crisp stationery 1dp directional hairline
            drawPath(
                path = rimPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        glass.topEdge.copy(alpha = (glass.topEdge.alpha * 0.72f).coerceAtMost(1f)),
                        glass.border,
                        glass.border.copy(alpha = (glass.border.alpha * 1.25f).coerceAtMost(1f))
                    ),
                    startY = 0f,
                    endY = h
                ),
                style = Stroke(1.dp.toPx())
            )
        }
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(LifeOSRadius.xlarge),
    tint: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.975f else 1f,
        animationSpec = spring(stiffness = 800f, dampingRatio = 0.8f),
        label = "liquidPressScale"
    )
    Box(
        modifier = modifier
            .then(if (onClick != null) Modifier.scale(scale) else Modifier)
            .liquidGlass(shape = shape, tint = tint, interactive = onClick != null, pressed = pressed)
            .then(
                if (onClick != null) {
                    Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                } else Modifier
            )
            .padding(contentPadding)
    ) { content() }
}

@Composable
fun LiquidGlassChip(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    tint: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(stiffness = 900f),
        label = "chipPress"
    )
    val shape = RoundedCornerShape(LifeOSRadius.pill)
    Box(
        modifier = modifier
            .scale(scale)
            .liquidGlass(
                shape = shape,
                tint = selectRich(selected, tint),
                interactive = onClick != null,
                pressed = pressed,
                elevation = if (selected) 3.dp else 1.dp
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                } else Modifier
            )
            .defaultMinSize(minHeight = 40.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) { content() }
}

@Composable
fun LiquidGlassButton(
    text: String,
    modifier: Modifier = Modifier,
    prominent: Boolean = true,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = 800f, dampingRatio = 0.8f),
        label = "buttonPress"
    )
    val shape = RoundedCornerShape(LifeOSRadius.pill)
    val baseModifier = modifier
        .scale(scale)
        .then(
            if (prominent) {
                Modifier
                    .shadow(
                        elevation = if (pressed) 12.dp else 8.dp,
                        shape = shape,
                        ambientColor = PrismIndigo.copy(alpha = 0.25f),
                        spotColor = PrismSky.copy(alpha = 0.22f)
                    )
                    .clip(shape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                lerp(PrismIndigo, Color.White, 0.08f * if (pressed) 1f else 0f),
                                lerp(PrismSky, Color.White, 0.08f * if (pressed) 1f else 0f)
                            )
                        )
                    )
            } else {
                Modifier.liquidGlass(
                    shape = shape,
                    tint = MaterialTheme.colorScheme.primary,
                    interactive = true,
                    pressed = pressed,
                    elevation = 2.dp
                )
            }
        )
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
        .defaultMinSize(minHeight = LifeOSSpacing.minTouchTarget)
        .padding(horizontal = 22.dp, vertical = 14.dp)
    Box(modifier = baseModifier, contentAlignment = Alignment.Center) {
        Text(
            text,
            color = if (prominent) Color.White else MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
fun LiquidGlassFab(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    prominent: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.72f),
        label = "fabPress"
    )
    val shape = CircleShape
    val shadowBase = LocalLifeOSSemanticColors.current.shadow

    val visual = if (prominent) {
        Modifier
            .shadow(
                elevation = if (pressed) LifeOSElevation.floating else LifeOSElevation.raised,
                shape = shape,
                ambientColor = shadowBase.copy(alpha = 0.16f),
                spotColor = PrismIndigo.copy(alpha = 0.30f)
            )
            .clip(shape)
            .background(prismBrush())
            .drawBehind {
                val rimPath = Path().apply {
                    addOutline(shape.createOutline(size, layoutDirection, this@drawBehind))
                }
                drawPath(rimPath, Color.White.copy(alpha = 0.22f), style = Stroke(1.2.dp.toPx()))
            }
    } else {
        Modifier.liquidGlass(
            shape = shape,
            tint = MaterialTheme.colorScheme.primary,
            interactive = true,
            pressed = pressed
        )
    }

    Box(
        modifier = modifier
            .scale(scale)
            .size(58.dp)
            .then(visual)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription,
            tint = if (prominent) Color.White else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(25.dp)
        )
    }
}

@Composable
private fun selectRich(selected: Boolean, tint: Color?): Color? {
    if (tint == null) return if (selected) MaterialTheme.colorScheme.primary else null
    return if (selected) tint else tint.copy(alpha = 0.4f)
}

/**
 * Signature Atelier Botanical gradient: Deep Botanical Pine -> Moss Emerald -> Burnished Terracotta.
 * Every stop maintains WCAG AA+ contrast beneath crisp white labels and icons.
 */
fun prismBrush(horizontal: Boolean = false, alpha: Float = 1f): Brush {
    val stops = if (horizontal) listOf(PrismIndigo, PrismSky) else PrismSpectrum
    val faded = if (alpha >= 1f) stops else stops.map { it.copy(alpha = it.alpha * alpha) }
    return if (horizontal) Brush.horizontalGradient(faded) else Brush.linearGradient(faded)
}

/**
 * Calm atmospheric backdrop behind every screen — warm sunlit alabaster (or deep obsidian pine)
 * washed with three delicate organic radial halos of eucalyptus, terracotta sun, and gold mist.
 */
@Composable
fun LifeOSAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val glow = LocalAmbientGlowColors.current
    val baseTop = scheme.background
    val baseBottom = lerp(scheme.background, scheme.surfaceVariant, 0.35f)

    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = listOf(baseTop, baseBottom)))
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    // Soft botanical pine aura, upper-left
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0f to glow.primary,
                                1f to glow.primary.copy(alpha = 0f)
                            ),
                            center = Offset(w * 0.08f, h * 0.04f),
                            radius = w * 0.85f
                        ),
                        radius = w * 0.85f,
                        center = Offset(w * 0.08f, h * 0.04f)
                    )
                    // Warm terracotta sun haze, upper-right
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0f to glow.secondary,
                                1f to glow.secondary.copy(alpha = 0f)
                            ),
                            center = Offset(w * 0.96f, h * 0.14f),
                            radius = w * 0.72f
                        ),
                        radius = w * 0.72f,
                        center = Offset(w * 0.96f, h * 0.14f)
                    )
                    // Antique gold glow, lower-center
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0f to glow.tertiary,
                                1f to glow.tertiary.copy(alpha = 0f)
                            ),
                            center = Offset(w * 0.45f, h * 1.02f),
                            radius = h * 0.60f
                        ),
                        radius = h * 0.60f,
                        center = Offset(w * 0.45f, h * 1.02f)
                    )
                }
        )
        content()
    }
}
