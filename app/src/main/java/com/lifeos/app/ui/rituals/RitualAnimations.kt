package com.lifeos.app.ui.rituals

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalFireDepartment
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lifeos.app.data.db.entities.HabitScheduleType
import com.lifeos.app.data.db.entities.HabitTrackingMode
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Curated Editorial Ink accent palette for habits (stored as ARGB Long in HabitEntity.colorArgb). */
val RITUAL_COLOR_SWATCHES: List<Pair<String, Long>> = listOf(
    "Forest Ink" to 0xFF1B3B34L,
    "Terracotta" to 0xFFB84A2EL,
    "Antique Ochre" to 0xFFB8862DL,
    "Botanical Sage" to 0xFF2D6A4FL,
    "Rain Slate" to 0xFF3D5A80L,
    "Plum Ink" to 0xFF6B4E71L,
    "Espresso" to 0xFF5C4033L,
    "Deep Teal" to 0xFF1E6070L
)

val RITUAL_EMOJI_CHOICES: List<String> = listOf(
    "💧", "📖", "🏃", "🧘", "✍️", "🌿", "☀️", "💪",
    "🥗", "😴", "🎸", "🧠", "🚶", "🧹", "📵", "🙏"
)

data class RitualTemplate(
    val name: String,
    val icon: String,
    val colorArgb: Long,
    val description: String,
    val trackingMode: HabitTrackingMode,
    val goalCount: Int = 1,
    val scheduleType: HabitScheduleType = HabitScheduleType.EVERY_DAY,
    val checklistSteps: List<String> = emptyList()
)

val RITUAL_STARTER_TEMPLATES: List<RitualTemplate> = listOf(
    RitualTemplate(
        name = "Hydrate",
        icon = "💧",
        colorArgb = 0xFF3D5A80L,
        description = "Drink 8 glasses of water",
        trackingMode = HabitTrackingMode.COUNT,
        goalCount = 8
    ),
    RitualTemplate(
        name = "Read 20 min",
        icon = "📖",
        colorArgb = 0xFF1B3B34L,
        description = "Unplug and read before sleep",
        trackingMode = HabitTrackingMode.TICK
    ),
    RitualTemplate(
        name = "Morning Flow",
        icon = "☀️",
        colorArgb = 0xFFB8862DL,
        description = "Three steady morning steps",
        trackingMode = HabitTrackingMode.CHECKLIST,
        checklistSteps = listOf("Make bed", "Drink warm water", "5-min stretch")
    ),
    RitualTemplate(
        name = "Daily Walk",
        icon = "🚶",
        colorArgb = 0xFF2D6A4FL,
        description = "Fresh air & sunlight outdoors",
        trackingMode = HabitTrackingMode.TICK
    ),
    RitualTemplate(
        name = "Stillness",
        icon = "🧘",
        colorArgb = 0xFF6B4E71L,
        description = "10 minutes of quiet breathing",
        trackingMode = HabitTrackingMode.TICK
    )
)

@Composable
fun ritualAccentColor(colorArgb: Long): Color =
    if (colorArgb != 0L) Color(colorArgb) else MaterialTheme.colorScheme.primary

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Animated radial momentum ring with spring sweep and rolling numeric percentage.
 */
@Composable
fun RitualProgressRing(
    percent: Int,
    size: Dp = 84.dp,
    strokeWidth: Dp = 8.dp,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
    modifier: Modifier = Modifier
) {
    val clamped = percent.coerceIn(0, 100)
    val animatedSweep by animateFloatAsState(
        targetValue = (clamped / 100f) * 360f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 180f
        ),
        label = "ritualRingSweep"
    )
    val secondaryAccent = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animatedSweep > 0.5f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(accentColor, secondaryAccent, accentColor)
                    ),
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        AnimatedContent(
            targetState = clamped,
            transitionSpec = {
                if (targetState >= initialState) {
                    (slideInVertically { it / 2 } + fadeIn()) togetherWith
                        (slideOutVertically { -it / 2 } + fadeOut())
                } else {
                    (slideInVertically { -it / 2 } + fadeIn()) togetherWith
                        (slideOutVertically { it / 2 } + fadeOut())
                }
            },
            label = "ritualPercentRoll"
        ) { value ->
            Text(
                text = "$value%",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = LifeOSMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * Tactile spring-bouncy check orb that bursts ink sparkles on Canvas when completed.
 */
@Composable
fun RitualCheckOrb(
    checked: Boolean,
    accent: Color,
    contentDescriptionText: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val burstProgress = remember { Animatable(1f) }

    LaunchedEffect(checked) {
        if (checked && !reducedMotion) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        } else {
            burstProgress.snapTo(1f)
        }
    }

    val orbScale by animateFloatAsState(
        targetValue = if (checked) 1.06f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "orbScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (checked) accent else Color.Transparent,
        animationSpec = tween(200),
        label = "orbBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) accent else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = tween(200),
        label = "orbBorder"
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Checkbox) {
                haptic.performHapticFeedback(
                    if (!checked) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                )
                onToggle()
            }
            .semantics { contentDescription = contentDescriptionText },
        contentAlignment = Alignment.Center
    ) {
        // Micro-particle ink burst on transition to checked
        val p = burstProgress.value
        if (p < 0.99f && checked) {
            Canvas(Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val ringRadius = (14.dp.toPx() + 12.dp.toPx() * p)
                val alpha = (1f - p).coerceIn(0f, 1f)
                drawCircle(
                    color = accent.copy(alpha = alpha * 0.45f),
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
                val sparkCount = 8
                for (i in 0 until sparkCount) {
                    val angle = (2.0 * PI * i / sparkCount)
                    val dist = 14.dp.toPx() + 10.dp.toPx() * p
                    val cx = center.x + (cos(angle) * dist).toFloat()
                    val cy = center.y + (sin(angle) * dist).toFloat()
                    drawCircle(
                        color = accent.copy(alpha = alpha),
                        radius = (2.4.dp.toPx() * (1f - p * 0.5f)),
                        center = Offset(cx, cy)
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .size(32.dp)
                .scale(orbScale),
            shape = CircleShape,
            color = bgColor,
            border = BorderStroke(2.dp, borderColor)
        ) {
            Box(contentAlignment = Alignment.Center) {
                AnimatedVisibility(
                    visible = checked,
                    enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                    exit = scaleOut() + fadeOut()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Animated streak badge that gently pulses when a streak reaches 3+ days/weeks.
 */
@Composable
fun RitualStreakBadge(
    streak: Int,
    unit: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    if (streak <= 0) return
    val reducedMotion = rememberReducedMotion()
    val flameScale = if (streak >= 3 && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "streakFlame")
        transition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "flamePulse"
        ).value
    } else 1f

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.LocalFireDepartment,
                contentDescription = null,
                tint = accent,
                modifier = Modifier
                    .size(13.dp)
                    .scale(flameScale)
            )
            Text(
                text = "$streak${unit.firstOrNull() ?: 'd'}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = LifeOSMonoFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = accent
            )
        }
    }
}

/**
 * Compact 7-day momentum strip shown at the foot of each habit card.
 */
@Composable
fun RitualMiniWeekStrip(
    daysDone: List<Boolean>,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        daysDone.forEachIndexed { index, done ->
            val dotColor by animateColorAsState(
                targetValue = if (done) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                animationSpec = tween(220),
                label = "miniDot_$index"
            )
            Box(
                modifier = Modifier
                    .size(width = if (done) 14.dp else 7.dp, height = 7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}

/**
 * Floating celebration banner + radial ink-petal burst when a user finishes 100% of the day
 * or crosses a streak milestone (3, 7, 14, 30, 100). Auto-dismisses gracefully.
 */
@Composable
fun RitualCelebrationOverlay(
    event: RitualCelebrationEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val burst = remember { Animatable(0f) }

    LaunchedEffect(event) {
        if (event != null) {
            if (!reducedMotion) {
                burst.snapTo(0f)
                burst.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
            }
            delay(2_200L)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(tween(220)) + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy), initialScale = 0.85f),
        exit = fadeOut(tween(260)) + scaleOut(targetScale = 0.92f),
        modifier = modifier
    ) {
        val active = event ?: return@AnimatedVisibility
        val colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.tertiary
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 48.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            if (!reducedMotion && burst.value < 0.99f) {
                val t = burst.value
                Canvas(
                    modifier = Modifier
                        .size(220.dp)
                        .align(Alignment.TopCenter)
                ) {
                    val center = Offset(size.width / 2f, size.height / 3f)
                    val count = 16
                    for (i in 0 until count) {
                        val angle = (2.0 * PI * i / count) + (t * 0.4)
                        val radius = 20.dp.toPx() + 85.dp.toPx() * t
                        val x = center.x + (cos(angle) * radius).toFloat()
                        val y = center.y + (sin(angle) * radius).toFloat() + (22.dp.toPx() * t * t)
                        val alpha = (1f - t).coerceIn(0f, 1f)
                        drawCircle(
                            color = colors[i % colors.size].copy(alpha = alpha),
                            radius = (4.dp.toPx() * (1f - t * 0.4f)),
                            center = Offset(x, y)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 8.dp,
                modifier = Modifier.clickable(onClick = onDismiss)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = active.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Text(
                            text = active.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }
    }
}
