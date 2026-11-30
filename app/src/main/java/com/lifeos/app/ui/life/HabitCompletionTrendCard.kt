package com.lifeos.app.ui.life

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.lifeos.app.R
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.domain.usecase.HabitTrendDay
import com.lifeos.app.domain.usecase.HabitTrendSummary
import com.lifeos.app.ui.components.LifeOSDivider
import com.lifeos.app.ui.components.LifeOSIconBadge
import com.lifeos.app.ui.components.LifeOSPill
import com.lifeos.app.ui.components.LifeOSSurface
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import com.lifeos.app.ui.theme.LifeOSRadius
import com.lifeos.app.ui.theme.LifeOSSpacing
import com.lifeos.app.ui.theme.LocalLifeOSSemanticColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private enum class HabitTrendChartMode {
    AREA,
    BARS
}

private val SHORT_MONTH_DAY_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())

/**
 * Interactive 30-day Habit Completion Trends visualization card rendered at the
 * top of the Life Timeline screen.
 *
 * Built natively with Jetpack Compose Canvas (smooth Bezier area spline, 7-day
 * rolling average overlay, bar-chart mode, dashed Cartesian gridlines, and
 * touch/drag scrubbing tooltip) to match LifeOS's Atelier Botanical design system.
 */
@Composable
fun HabitCompletionTrendCard(
    summary: HabitTrendSummary,
    todayEpochDay: Long,
    modifier: Modifier = Modifier
) {
    var chartMode by remember { mutableStateOf(HabitTrendChartMode.AREA) }
    var expanded by remember { mutableStateOf(true) }
    var selectedIndex by remember(summary.days.size) { mutableStateOf<Int?>(null) }

    val semantic = LocalLifeOSSemanticColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    val dateSpanLabel = remember(summary.days) {
        if (summary.days.isEmpty()) {
            ""
        } else {
            val first = LocalDate.ofEpochDay(summary.days.first().epochDay)
            val last = LocalDate.ofEpochDay(summary.days.last().epochDay)
            "${first.format(SHORT_MONTH_DAY_FORMATTER)} – ${last.format(SHORT_MONTH_DAY_FORMATTER)}"
        }
    }

    LifeOSSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("habit_trend_card")
            .animateContentSize(),
        tint = primaryColor,
        contentPadding = PaddingValues(LifeOSSpacing.lg)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(LifeOSSpacing.md)) {
            // Header row: title, date span, delta pill, collapse control
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LifeOSSpacing.sm)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(primaryColor)
                        )
                        Text(
                            text = stringResource(R.string.timeline_habit_trends_eyebrow),
                            style = MaterialTheme.typography.labelSmall,
                            color = primaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = stringResource(R.string.timeline_habit_trends_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (dateSpanLabel.isNotEmpty()) {
                        Text(
                            text = dateSpanLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (summary.hasHabits) {
                    TrendDeltaBadge(deltaPercent = summary.trendDeltaPercent)
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier
                        .size(LifeOSSpacing.minTouchTarget)
                        .testTag("habit_trend_toggle_expand")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = stringResource(
                            if (expanded) R.string.timeline_habit_trends_collapse
                            else R.string.timeline_habit_trends_expand
                        ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                if (!summary.hasHabits) {
                    HabitTrendEmptyState()
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(LifeOSSpacing.md)) {
                        // Legend + Area/Bars chart mode selector
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(LifeOSSpacing.md)
                            ) {
                                ChartLegendItem(
                                    color = primaryColor,
                                    label = stringResource(R.string.timeline_habit_trends_legend_daily)
                                )
                                ChartLegendItem(
                                    color = secondaryColor,
                                    label = stringResource(R.string.timeline_habit_trends_legend_rolling),
                                    dashed = true
                                )
                            }

                            ChartModeToggle(
                                mode = chartMode,
                                onModeChange = { chartMode = it }
                            )
                        }

                        // Interactive chart canvas + Recharts-style floating tooltip
                        HabitTrendChartCanvas(
                            days = summary.days,
                            todayEpochDay = todayEpochDay,
                            mode = chartMode,
                            selectedIndex = selectedIndex,
                            onSelectIndex = { selectedIndex = it },
                            accessibilitySummary = stringResource(
                                R.string.timeline_habit_trends_a11y,
                                summary.averageCompletionPercent,
                                summary.totalCompletions,
                                summary.activeDaysCount
                            )
                        )

                        if (!summary.hasAnyCompletions) {
                            Text(
                                text = stringResource(R.string.timeline_habit_trends_no_completions_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        LifeOSDivider()

                        // 3-column summary metrics strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TrendSummaryStat(
                                value = "${summary.averageCompletionPercent}%",
                                label = stringResource(R.string.timeline_habit_trends_stat_avg),
                                accentColor = primaryColor,
                                modifier = Modifier.weight(1f)
                            )
                            TrendSummaryStat(
                                value = summary.totalCompletions.toString(),
                                label = stringResource(R.string.timeline_habit_trends_stat_checkins),
                                accentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            TrendSummaryStat(
                                value = "${summary.activeDaysCount}/${summary.days.size}",
                                label = stringResource(R.string.timeline_habit_trends_stat_active_days),
                                accentColor = semantic.success,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendDeltaBadge(deltaPercent: Int?) {
    val semantic = LocalLifeOSSemanticColors.current
    val (label, tint, icon) = when {
        deltaPercent == null -> Triple(
            stringResource(R.string.timeline_habit_trends_delta_30d),
            MaterialTheme.colorScheme.primary,
            Icons.AutoMirrored.Filled.TrendingFlat
        )
        deltaPercent > 0 -> Triple(
            "+${deltaPercent}%",
            semantic.success,
            Icons.AutoMirrored.Filled.TrendingUp
        )
        deltaPercent < 0 -> Triple(
            "${deltaPercent}%",
            MaterialTheme.colorScheme.secondary,
            Icons.AutoMirrored.Filled.TrendingDown
        )
        else -> Triple(
            stringResource(R.string.timeline_habit_trends_delta_steady),
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.AutoMirrored.Filled.TrendingFlat
        )
    }
    LifeOSPill(text = label, tint = tint, icon = icon)
}

@Composable
private fun ChartLegendItem(
    color: Color,
    label: String,
    dashed: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (dashed) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(
                    Modifier
                        .width(5.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(color)
                )
                Box(
                    Modifier
                        .width(5.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(color)
                )
            }
        } else {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ChartModeToggle(
    mode: HabitTrendChartMode,
    onModeChange: (HabitTrendChartMode) -> Unit
) {
    val shape = RoundedCornerShape(LifeOSRadius.pill)
    val borderColor = LocalLifeOSSemanticColors.current.border
    Row(
        modifier = Modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .border(1.dp, borderColor, shape)
            .padding(2.dp)
            .testTag("habit_trend_mode_toggle"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ChartModeButton(
            selected = mode == HabitTrendChartMode.AREA,
            icon = Icons.AutoMirrored.Filled.ShowChart,
            contentDescription = stringResource(R.string.timeline_habit_trends_mode_area),
            onClick = { onModeChange(HabitTrendChartMode.AREA) },
            modifier = Modifier.testTag("habit_trend_mode_area")
        )
        ChartModeButton(
            selected = mode == HabitTrendChartMode.BARS,
            icon = Icons.Filled.BarChart,
            contentDescription = stringResource(R.string.timeline_habit_trends_mode_bars),
            onClick = { onModeChange(HabitTrendChartMode.BARS) },
            modifier = Modifier.testTag("habit_trend_mode_bars")
        )
    }
}

@Composable
private fun ChartModeButton(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 40.dp)
            .clip(RoundedCornerShape(LifeOSRadius.pill))
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun HabitTrendChartCanvas(
    days: List<HabitTrendDay>,
    todayEpochDay: Long,
    mode: HabitTrendChartMode,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit,
    accessibilitySummary: String
) {
    if (days.isEmpty()) return

    val revealProgress = remember { Animatable(0f) }
    LaunchedEffect(days, mode) {
        revealProgress.snapTo(0f)
        revealProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
        )
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    val yAxisWidth = 34.dp
    val chartHeight = 168.dp
    val density = LocalDensity.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = accessibilitySummary },
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Tooltip bar or subtle scrub hint
        val activeDay = selectedIndex?.let { days.getOrNull(it) }
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val totalWidthPx = with(density) { maxWidth.toPx() }
            val yAxisWidthPx = with(density) { yAxisWidth.toPx() }
            val plotWidthPx = (totalWidthPx - yAxisWidthPx).coerceAtLeast(1f)

            Column(modifier = Modifier.fillMaxWidth()) {
                // Interactive Chart Plot Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chartHeight)
                ) {
                    // Y-Axis tick labels (100%, 50%, 0%)
                    Column(
                        modifier = Modifier
                            .width(yAxisWidth)
                            .height(chartHeight)
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.Start
                    ) {
                        listOf("100%", "50%", "0%").forEach { tick ->
                            Text(
                                text = tick,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                                color = labelColor
                            )
                        }
                    }

                    // Plot Canvas (takes remaining width right of Y-axis)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = yAxisWidth)
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("habit_trend_chart_canvas")
                                .pointerInput(days.size) {
                                    detectTapGestures { offset ->
                                        val idx = indexForX(offset.x, size.width.toFloat(), days.size)
                                        onSelectIndex(if (selectedIndex == idx) null else idx)
                                    }
                                }
                                .pointerInput(days.size) {
                                    detectHorizontalDragGestures(
                                        onDragStart = { offset ->
                                            onSelectIndex(indexForX(offset.x, size.width.toFloat(), days.size))
                                        },
                                        onHorizontalDrag = { change, _ ->
                                            change.consume()
                                            onSelectIndex(
                                                indexForX(change.position.x, size.width.toFloat(), days.size)
                                            )
                                        }
                                    )
                                }
                        ) {
                            val topPad = 14.dp.toPx()
                            val bottomPad = 10.dp.toPx()
                            val horizontalPad = 6.dp.toPx()
                            val plotWidth = (size.width - horizontalPad * 2f).coerceAtLeast(1f)
                            val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                            val baselineY = topPad + plotHeight

                            // 1. Dashed horizontal Cartesian gridlines (0%, 50%, 100%)
                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                            listOf(0f, 0.5f, 1f).forEach { fraction ->
                                val y = topPad + plotHeight * (1f - fraction)
                                drawLine(
                                    color = gridColor,
                                    start = Offset(horizontalPad, y),
                                    end = Offset(size.width - horizontalPad, y),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = if (fraction == 0f) null else dashEffect
                                )
                            }

                            val count = days.size
                            val stepX = if (count > 1) plotWidth / (count - 1).toFloat() else 0f

                            fun xFor(index: Int): Float =
                                if (count == 1) horizontalPad + plotWidth / 2f
                                else horizontalPad + index * stepX

                            fun yFor(rate: Float): Float =
                                topPad + plotHeight * (1f - rate.coerceIn(0f, 1f))

                            val dailyPoints = days.mapIndexed { i, day ->
                                Offset(xFor(i), yFor(day.completionRate))
                            }
                            val rollingPoints = days.mapIndexed { i, day ->
                                Offset(xFor(i), yFor(day.rolling7DayRate))
                            }

                            // Animate horizontal reveal clip from left to right
                            clipRect(
                                left = 0f,
                                top = 0f,
                                right = size.width * revealProgress.value,
                                bottom = size.height
                            ) {
                                when (mode) {
                                    HabitTrendChartMode.AREA -> {
                                        val linePath = buildSmoothPath(dailyPoints)
                                        val areaPath = Path().apply {
                                            addPath(linePath)
                                            lineTo(dailyPoints.last().x, baselineY)
                                            lineTo(dailyPoints.first().x, baselineY)
                                            close()
                                        }
                                        drawPath(
                                            path = areaPath,
                                            brush = Brush.verticalGradient(
                                                colors = listOf(
                                                    primaryColor.copy(alpha = 0.30f),
                                                    primaryColor.copy(alpha = 0.02f)
                                                ),
                                                startY = topPad,
                                                endY = baselineY
                                            )
                                        )
                                        drawPath(
                                            path = linePath,
                                            color = primaryColor,
                                            style = Stroke(
                                                width = 2.5.dp.toPx(),
                                                cap = StrokeCap.Round,
                                                join = StrokeJoin.Round
                                            )
                                        )
                                    }

                                    HabitTrendChartMode.BARS -> {
                                        val slotWidth = plotWidth / count.toFloat()
                                        val barWidth = (slotWidth * 0.62f).coerceIn(3.dp.toPx(), 10.dp.toPx())
                                        val corner = CornerRadius(barWidth / 2f, barWidth / 2f)

                                        days.forEachIndexed { i, day ->
                                            val cx = horizontalPad + (i + 0.5f) * slotWidth
                                            val left = cx - barWidth / 2f
                                            // Subtle full-height track
                                            drawRoundRect(
                                                color = trackColor,
                                                topLeft = Offset(left, topPad),
                                                size = Size(barWidth, plotHeight),
                                                cornerRadius = corner
                                            )
                                            if (day.completionRate > 0f) {
                                                val barHeight = (plotHeight * day.completionRate)
                                                    .coerceAtLeast(barWidth)
                                                val isSelected = selectedIndex == i
                                                val barColor = when {
                                                    isSelected -> secondaryColor
                                                    day.completionRate >= 0.99f -> primaryColor
                                                    else -> primaryColor.copy(alpha = 0.68f)
                                                }
                                                drawRoundRect(
                                                    color = barColor,
                                                    topLeft = Offset(left, baselineY - barHeight),
                                                    size = Size(barWidth, barHeight),
                                                    cornerRadius = corner
                                                )
                                            }
                                        }
                                    }
                                }

                                // 7-day rolling average overlay (Recharts ComposedChart trend line)
                                if (rollingPoints.size >= 2) {
                                    val rollingPath = buildSmoothPath(rollingPoints)
                                    drawPath(
                                        path = rollingPath,
                                        color = secondaryColor.copy(alpha = 0.85f),
                                        style = Stroke(
                                            width = 1.75.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
                                        )
                                    )
                                }
                            }

                            // Active selection crosshair + glowing node marker
                            selectedIndex?.takeIf { it in days.indices }?.let { idx ->
                                val pointX = if (mode == HabitTrendChartMode.BARS) {
                                    val slotWidth = plotWidth / count.toFloat()
                                    horizontalPad + (idx + 0.5f) * slotWidth
                                } else {
                                    dailyPoints[idx].x
                                }
                                val pointY = dailyPoints[idx].y

                                drawLine(
                                    color = secondaryColor.copy(alpha = 0.55f),
                                    start = Offset(pointX, topPad),
                                    end = Offset(pointX, baselineY),
                                    strokeWidth = 1.25.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                                )
                                drawCircle(
                                    color = secondaryColor.copy(alpha = 0.22f),
                                    radius = 10.dp.toPx(),
                                    center = Offset(pointX, pointY)
                                )
                                drawCircle(
                                    color = surfaceColor,
                                    radius = 5.5.dp.toPx(),
                                    center = Offset(pointX, pointY)
                                )
                                drawCircle(
                                    color = secondaryColor,
                                    radius = 3.5.dp.toPx(),
                                    center = Offset(pointX, pointY)
                                )
                            }
                        }

                        // Floating Recharts-style Tooltip anchored above the scrubbed day
                        if (activeDay != null && selectedIndex != null) {
                            val tooltipWidthDp = 162.dp
                            val tooltipWidthPx = with(density) { tooltipWidthDp.toPx() }
                            val fraction = if (days.size > 1) {
                                selectedIndex.toFloat() / (days.size - 1).toFloat()
                            } else 0.5f
                            val desiredLeftPx = fraction * plotWidthPx - tooltipWidthPx / 2f
                            val clampedLeftPx = desiredLeftPx
                                .coerceIn(0f, (plotWidthPx - tooltipWidthPx).coerceAtLeast(0f))

                            HabitTrendTooltip(
                                day = activeDay,
                                todayEpochDay = todayEpochDay,
                                modifier = Modifier
                                    .width(tooltipWidthDp)
                                    .offset { IntOffset(clampedLeftPx.roundToInt(), 0) }
                                    .testTag("habit_trend_tooltip")
                            )
                        }
                    }
                }

                // X-Axis date labels (evenly distributed across 30 days)
                val xAxisIndices = remember(days.size) {
                    if (days.size <= 4) {
                        days.indices.toList()
                    } else {
                        listOf(0, days.lastIndex / 3, (days.lastIndex * 2) / 3, days.lastIndex)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = yAxisWidth),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    xAxisIndices.forEach { idx ->
                        val epochDay = days[idx].epochDay
                        val label = if (epochDay == todayEpochDay) {
                            stringResource(R.string.timeline_habit_trends_today)
                        } else {
                            LocalDate.ofEpochDay(epochDay).format(SHORT_MONTH_DAY_FORMATTER)
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedIndex == idx) secondaryColor else labelColor,
                            fontWeight = if (selectedIndex == idx) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitTrendTooltip(
    day: HabitTrendDay,
    todayEpochDay: Long,
    modifier: Modifier = Modifier
) {
    val date = LocalDate.ofEpochDay(day.epochDay)
    val dateHeader = when (day.epochDay) {
        todayEpochDay -> stringResource(R.string.timeline_habit_trends_today)
        todayEpochDay - 1 -> stringResource(R.string.timeline_habit_trends_yesterday)
        else -> "${date.format(SHORT_MONTH_DAY_FORMATTER)} · ${DateTimeUtils.shortDayName(date)}"
    }
    val shape = RoundedCornerShape(LifeOSRadius.medium)
    val borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)

    Column(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = dateHeader,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${day.completionPercent}%",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = LifeOSMonoFamily),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (day.scheduledCount > 0) {
                    stringResource(
                        R.string.timeline_habit_trends_tooltip_ratio,
                        day.completedCount,
                        day.scheduledCount
                    )
                } else {
                    stringResource(R.string.timeline_habit_trends_tooltip_rest_day)
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = stringResource(R.string.timeline_habit_trends_tooltip_avg, day.rolling7DayPercent),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TrendSummaryStat(
    value: String,
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = LifeOSMonoFamily),
            fontWeight = FontWeight.SemiBold,
            color = accentColor,
            maxLines = 1
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HabitTrendEmptyState() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = LifeOSSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LifeOSSpacing.md)
    ) {
        LifeOSIconBadge(
            icon = Icons.Filled.Spa,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            size = 44.dp
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = stringResource(R.string.timeline_habit_trends_empty_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.timeline_habit_trends_empty_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun indexForX(x: Float, width: Float, count: Int): Int {
    if (count <= 1 || width <= 0f) return 0
    val clamped = (x / width).coerceIn(0f, 1f)
    return (clamped * (count - 1)).roundToInt().coerceIn(0, count - 1)
}

/**
 * Builds a smooth monotonic cubic Bezier spline through [points] without
 * overshooting above 100% or dipping below 0%.
 */
private fun buildSmoothPath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    if (points.size == 1) return path
    for (i in 0 until points.lastIndex) {
        val current = points[i]
        val next = points[i + 1]
        val midX = (current.x + next.x) / 2f
        path.cubicTo(
            midX, current.y,
            midX, next.y,
            next.x, next.y
        )
    }
    return path
}
