package com.lifeos.app.ui.applock

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lifeos.app.core.util.SettingsStore
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import com.lifeos.app.ui.theme.LocalLifeOSSemanticColors
import kotlin.math.roundToInt

/**
 * Brand-new animated editorial crest for the LifeOS App Lock vault.
 * Pulses softly while waiting, turns success-green on unlock, and flashes terracotta on error.
 */
@Composable
fun VaultLockCrest(
    isUnlocked: Boolean = false,
    isError: Boolean = false,
    isLockedOut: Boolean = false,
    modifier: Modifier = Modifier
) {
    val semantic = LocalLifeOSSemanticColors.current
    val pulseTransition = rememberInfiniteTransition(label = "vaultPulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "vaultRingScale"
    )
    val ringColor by animateColorAsState(
        targetValue = when {
            isUnlocked -> semantic.success
            isError || isLockedOut -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.primary
        },
        animationSpec = tween(260),
        label = "vaultRingColor"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (isUnlocked) 1.15f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "vaultIconScale"
    )

    Box(
        modifier = modifier.size(84.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val baseRadius = size.minDimension * 0.42f
            drawCircle(
                color = ringColor.copy(alpha = 0.12f),
                radius = baseRadius * pulse,
                center = Offset(size.width / 2f, size.height / 2f)
            )
            drawCircle(
                color = ringColor.copy(alpha = 0.28f),
                radius = baseRadius * 0.84f,
                center = Offset(size.width / 2f, size.height / 2f),
                style = Stroke(width = 1.5.dp.toPx())
            )
        }
        Surface(
            modifier = Modifier
                .size(56.dp)
                .scale(iconScale),
            shape = CircleShape,
            color = ringColor.copy(alpha = 0.14f),
            border = BorderStroke(1.25.dp, ringColor.copy(alpha = 0.5f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = when {
                        isUnlocked -> Icons.Filled.Check
                        isError -> Icons.Outlined.LockOpen
                        else -> Icons.Filled.Lock
                    },
                    contentDescription = if (isUnlocked) "Unlocked" else "Locked",
                    tint = ringColor,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

/**
 * 4 animated PIN dots with tactile pop-in spring scale and horizontal error shake.
 */
@Composable
fun VaultPinDots(
    filledCount: Int,
    shakeTrigger: Int,
    isError: Boolean,
    isSuccess: Boolean = false,
    length: Int = SettingsStore.PIN_LENGTH,
    modifier: Modifier = Modifier
) {
    val semantic = LocalLifeOSSemanticColors.current
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            val amplitudes = listOf(-18f, 18f, -14f, 14f, -8f, 8f, 0f)
            for (target in amplitudes) {
                shakeOffset.animateTo(target, tween(38))
            }
        }
    }

    Row(
        modifier = modifier
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            .semantics { contentDescription = "$filledCount of $length PIN digits entered" }
            .testTag("vault_pin_dots"),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(length) { index ->
            val filled = index < filledCount
            val scale by animateFloatAsState(
                targetValue = if (filled) 1.2f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessHigh
                ),
                label = "pinDotScale_$index"
            )
            val fillColor by animateColorAsState(
                targetValue = when {
                    isSuccess -> semantic.success
                    isError -> MaterialTheme.colorScheme.error
                    filled -> MaterialTheme.colorScheme.primary
                    else -> Color.Transparent
                },
                animationSpec = tween(160),
                label = "pinDotColor_$index"
            )
            val borderColor by animateColorAsState(
                targetValue = when {
                    isSuccess -> semantic.success
                    isError -> MaterialTheme.colorScheme.error
                    filled -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outlineVariant
                },
                animationSpec = tween(160),
                label = "pinDotBorder_$index"
            )

            Surface(
                modifier = Modifier
                    .size(16.dp)
                    .scale(scale),
                shape = CircleShape,
                color = fillColor,
                border = BorderStroke(2.dp, borderColor)
            ) {}
        }
    }
}

/**
 * Architectural 3x4 PIN keypad with spring press animation and tactile haptics.
 */
@Composable
fun VaultKeypad(
    enabled: Boolean,
    canBackspace: Boolean,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = remember {
        listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9")
        )
    }

    Column(
        modifier = modifier
            .widthIn(max = 312.dp)
            .fillMaxWidth()
            .testTag("vault_keypad"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                row.forEach { digit ->
                    VaultDigitKey(
                        label = digit,
                        enabled = enabled,
                        onClick = { onDigit(digit[0]) },
                        modifier = Modifier.testTag("vault_key_$digit")
                    )
                }
            }
        }

        // Bottom row: Clear · 0 · Backspace
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            VaultActionKey(
                enabled = enabled && canBackspace,
                contentDescription = "Clear PIN",
                onClick = onClear,
                modifier = Modifier.testTag("vault_key_clear")
            ) {
                Text(
                    text = "CLR",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = LifeOSMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    ),
                    color = if (enabled && canBackspace) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    }
                )
            }

            VaultDigitKey(
                label = "0",
                enabled = enabled,
                onClick = { onDigit('0') },
                modifier = Modifier.testTag("vault_key_0")
            )

            VaultActionKey(
                enabled = enabled && canBackspace,
                contentDescription = "Delete last digit",
                onClick = onBackspace,
                modifier = Modifier.testTag("vault_key_backspace")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Backspace",
                    tint = if (enabled && canBackspace) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    },
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun VaultDigitKey(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "keyScale_$label"
    )

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = if (pressed && enabled) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (pressed && enabled) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
            }
        ),
        shadowElevation = if (pressed) 0.dp else 1.dp,
        modifier = modifier
            .size(72.dp)
            .scale(scale)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = LifeOSMonoFamily,
                    fontWeight = FontWeight.Medium
                ),
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                }
            )
        }
    }
}

@Composable
private fun VaultActionKey(
    enabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "actionKeyScale"
    )

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = Color.Transparent,
        modifier = modifier
            .size(72.dp)
            .height(72.dp)
            .scale(scale)
            .semantics { this.contentDescription = contentDescription }
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

/** Formats remaining lockout milliseconds as MM:SS or Xs. */
fun formatLockoutCountdown(millis: Long): String {
    val totalSeconds = ((millis + 999L) / 1000L).coerceAtLeast(1L)
    val mins = totalSeconds / 60L
    val secs = totalSeconds % 60L
    return if (mins > 0L) "%d:%02d".format(mins, secs) else "${secs}s"
}
