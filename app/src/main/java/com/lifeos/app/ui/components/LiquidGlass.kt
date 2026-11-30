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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lifeos.app.ui.theme.LifeOSElevation
import com.lifeos.app.ui.theme.LifeOSRadius
import com.lifeos.app.ui.theme.LifeOSSpacing
import com.lifeos.app.ui.theme.LocalGlassColors
import com.lifeos.app.ui.theme.LocalLifeOSSemanticColors
import com.lifeos.app.ui.theme.PrismIndigo
import com.lifeos.app.ui.theme.PrismSky
import com.lifeos.app.ui.theme.PrismSpectrum

/**
 * Clean native grouped surface modifier — replaces heavy frosted glass glows
 * with a crisp pure surface fill and subtle 0.5dp hairline border while keeping
 * every legacy `liquidGlass` call site 100% source-compatible.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(LifeOSRadius.xlarge),
    tint: Color? = null,
    interactive: Boolean = false,
    pressed: Boolean = false,
    elevation: Dp = 0.dp
): Modifier {
    val glass = LocalGlassColors.current
    return this
        .clip(shape)
        .drawBehind {
            val rimPath = Path().apply {
                addOutline(shape.createOutline(size, layoutDirection, this@drawBehind))
            }
            drawRect(color = glass.surface)
            if (tint != null && tint != Color.Unspecified && tint != glass.surface) {
                drawRect(color = tint.copy(alpha = if (pressed) 0.08f else 0.04f))
            }
            drawPath(
                path = rimPath,
                color = glass.border,
                style = Stroke(0.75.dp.toPx())
            )
        }
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    tint: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.985f else 1f,
        animationSpec = spring(stiffness = 800f, dampingRatio = 0.85f),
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
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = 900f),
        label = "chipPress"
    )
    val shape = RoundedCornerShape(LifeOSRadius.pill)
    val selectedFill = tint ?: MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(
                if (selected) selectedFill.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.surface
            )
            .drawBehind {
                val rimPath = Path().apply {
                    addOutline(shape.createOutline(size, layoutDirection, this@drawBehind))
                }
                drawPath(
                    path = rimPath,
                    color = if (selected) selectedFill.copy(alpha = 0.4f) else outlineColor,
                    style = Stroke(0.75.dp.toPx())
                )
            }
            .then(
                if (onClick != null) {
                    Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                } else Modifier
            )
            .defaultMinSize(minHeight = 38.dp)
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
    val shape = RoundedCornerShape(14.dp)
    val baseModifier = modifier
        .scale(scale)
        .clip(shape)
        .then(
            if (prominent) {
                Modifier.background(MaterialTheme.colorScheme.primary)
            } else {
                Modifier.liquidGlass(
                    shape = shape,
                    tint = MaterialTheme.colorScheme.primary,
                    interactive = true,
                    pressed = pressed
                )
            }
        )
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
        .defaultMinSize(minHeight = LifeOSSpacing.minTouchTarget)
        .padding(horizontal = 20.dp, vertical = 13.dp)
    Box(modifier = baseModifier, contentAlignment = Alignment.Center) {
        Text(
            text = text,
            color = if (prominent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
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
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.72f),
        label = "fabPress"
    )
    val shape = CircleShape
    val shadowBase = LocalLifeOSSemanticColors.current.shadow

    val visual = if (prominent) {
        Modifier
            .shadow(
                elevation = if (pressed) 4.dp else LifeOSElevation.raised,
                shape = shape,
                ambientColor = shadowBase.copy(alpha = 0.12f),
                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
            )
            .clip(shape)
            .background(MaterialTheme.colorScheme.primary)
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
            .size(54.dp)
            .then(visual)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (prominent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
    }
}

/**
 * Clean primary accent gradient used by legacy callers.
 */
fun prismBrush(horizontal: Boolean = false, alpha: Float = 1f): Brush {
    val stops = if (horizontal) listOf(PrismIndigo, PrismSky) else PrismSpectrum
    val faded = if (alpha >= 1f) stops else stops.map { it.copy(alpha = it.alpha * alpha) }
    return if (horizontal) Brush.horizontalGradient(faded) else Brush.linearGradient(faded)
}

/**
 * Clean solid native grouped canvas — removes muddy floating radial gradient
 * blobs so pure white grouped containers stand out sharply.
 */
@Composable
fun LifeOSAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        content = content
    )
}
