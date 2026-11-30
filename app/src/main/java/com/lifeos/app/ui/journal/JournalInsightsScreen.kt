package com.lifeos.app.ui.journal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.domain.intelligence.DiaryInsights
import com.lifeos.app.domain.intelligence.MoodTrendPoint
import com.lifeos.app.domain.intelligence.WritingStreak
import com.lifeos.app.domain.usecase.GetDiaryInsightsUseCase
import com.lifeos.app.ui.theme.FrauncesFamily
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

data class JournalInsightsUiState(
    val isLoading: Boolean = true,
    val insights: DiaryInsights? = null,
    val streak: WritingStreak? = null
)

class JournalInsightsViewModel(
    private val getDiaryInsightsUseCase: GetDiaryInsightsUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(JournalInsightsUiState())
    val state: StateFlow<JournalInsightsUiState> = _state.asStateFlow()

    init {
        reload()
    }

    fun reload() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            val result = getDiaryInsightsUseCase()
            _state.value = JournalInsightsUiState(
                isLoading = false,
                insights = result.insights,
                streak = result.streak
            )
        }
    }
}

@Composable
fun JournalInsightsScreen(
    onBack: () -> Unit
) {
    val locator = LocalServiceLocator.current
    val viewModel: JournalInsightsViewModel = viewModel(
        factory = LambdaViewModelFactory {
            JournalInsightsViewModel(locator.getDiaryInsightsUseCase)
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalJournalPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.inkPrimary)
            }
            Text(
                text = "Journal Reflections",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = FrauncesFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.inkPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = viewModel::reload,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh insights", tint = palette.inkPrimary)
            }
        }

        if (state.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.forestInk)
            }
            return
        }

        val insights = state.insights ?: return
        val streak = state.streak ?: WritingStreak(0, 0, false)
        val stats = insights.statistics

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Writing Streak Card
            item(key = "streak_hero") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.forestInk,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "WRITING RHYTHM",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = LifeOSMonoFamily,
                                    letterSpacing = 1.sp
                                ),
                                color = palette.onForestInk.copy(alpha = 0.72f)
                            )
                            Text(
                                text = "${streak.currentLength} ${if (streak.currentLength == 1) "day" else "days"}",
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = FrauncesFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = palette.onForestInk
                            )
                            Text(
                                text = "Best streak: ${streak.longestLength} days · ${stats.wordCount} words written",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onForestInk.copy(alpha = 0.85f)
                            )
                        }
                        Icon(
                            Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = palette.ochre,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
            }

            // 2x2 Metric Grid
            item(key = "metric_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InsightMetricTile(
                            label = "Total Pages",
                            value = stats.entryCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        InsightMetricTile(
                            label = "Active Days",
                            value = stats.activeDayCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InsightMetricTile(
                            label = "Avg Words / Page",
                            value = stats.averageWordsPerEntry?.toString() ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                        InsightMetricTile(
                            label = "Bookmarked",
                            value = stats.favoriteCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Mood Distribution Bars
            if (insights.mood.distribution.isNotEmpty()) {
                item(key = "mood_distribution") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = palette.paperLeaf,
                        border = BorderStroke(1.dp, palette.hairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Mood Balance",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FrauncesFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = palette.inkPrimary
                            )
                            insights.mood.distribution.take(6).forEach { share ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${share.emoji} ${share.label}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.inkPrimary
                                        )
                                        Text(
                                            text = "${(share.share * 100f).roundToInt()}% (${share.count})",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                                            color = palette.inkMuted
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(palette.paperInset)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(share.share.coerceIn(0.04f, 1f))
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(palette.terracotta)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 14-Day Mood Sparkline
            if (insights.mood.recentPoints.any { it.entryCount > 0 }) {
                item(key = "mood_sparkline") {
                    MoodValenceSparklineCard(points = insights.mood.recentPoints)
                }
            }

            // Weekly Rhythm (Mon-Sun)
            if (stats.entriesByWeekday.isNotEmpty()) {
                item(key = "weekly_rhythm") {
                    val maxCount = (stats.entriesByWeekday.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = palette.paperLeaf,
                        border = BorderStroke(1.dp, palette.hairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Pages by Day of Week",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FrauncesFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = palette.inkPrimary
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                stats.entriesByWeekday.forEach { bucket ->
                                    val fraction = (bucket.count.toFloat() / maxCount.toFloat()).coerceIn(0.06f, 1f)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Bottom,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = if (bucket.count > 0) bucket.count.toString() else "",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                                            color = palette.inkMuted
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .height((64f * fraction).dp)
                                                .fillMaxWidth(0.55f)
                                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                                .background(if (bucket.count > 0) palette.forestInk else palette.paperInset)
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = bucket.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.inkSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recurring Themes & Tags
            if (!insights.patterns.isEmpty) {
                item(key = "themes") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = palette.paperLeaf,
                        border = BorderStroke(1.dp, palette.hairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Recurring Themes",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FrauncesFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = palette.inkPrimary
                            )
                            val chips = (insights.patterns.topTags.map { "#${it.word}" } +
                                insights.patterns.recurringKeywords.map { it.word }).distinct().take(12)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                chips.forEach { label ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = palette.paperInset,
                                        border = BorderStroke(1.dp, palette.hairline)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.inkPrimary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Local Privacy Note
            item(key = "privacy_note") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.paperInset,
                    border = BorderStroke(1.dp, palette.hairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = palette.forestInk, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Every journal page and reflection statistic is computed privately on your device inside an encrypted local database.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalJournalPalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = palette.paperLeaf,
        border = BorderStroke(1.dp, palette.hairline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = FrauncesFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.inkPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = palette.inkMuted
            )
        }
    }
}

@Composable
private fun MoodValenceSparklineCard(
    points: List<MoodTrendPoint>
) {
    val palette = LocalJournalPalette.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.paperLeaf,
        border = BorderStroke(1.dp, palette.hairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Recent Mood Pulse",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FrauncesFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.inkPrimary
            )
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                val midY = size.height / 2f
                drawLine(
                    color = palette.hairline,
                    start = Offset(0f, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = 1.dp.toPx()
                )
                val active = points.mapIndexedNotNull { index, point ->
                    if (point.entryCount > 0) index to point else null
                }
                if (active.isEmpty()) return@Canvas

                val stepX = if (points.size > 1) size.width / (points.size - 1) else size.width / 2f
                val path = Path()
                active.forEachIndexed { idx, (slot, point) ->
                    val x = slot * stepX
                    val y = midY - (point.valence.coerceIn(-1f, 1f) * (size.height * 0.38f))
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                if (active.size > 1) {
                    drawPath(
                        path = path,
                        color = palette.terracotta,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                active.forEach { (slot, point) ->
                    val x = slot * stepX
                    val y = midY - (point.valence.coerceIn(-1f, 1f) * (size.height * 0.38f))
                    drawCircle(
                        color = if (point.valence >= 0f) palette.positiveAccent else palette.negativeAccent,
                        radius = 4.dp.toPx(),
                        center = Offset(x, y)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Earlier", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                Text("Today", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
            }
        }
    }
}
