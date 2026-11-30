package com.lifeos.app.ui.journal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.R
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.ui.components.LiveWeatherPill
import com.lifeos.app.ui.theme.FrauncesFamily
import com.lifeos.app.ui.theme.LifeOSMonoFamily

/**
 * Brand-new Archival Folio Journal Home built from zero.
 */
@Composable
fun JournalHomeScreen(
    onBack: () -> Unit,
    onOpenEntry: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenInsights: () -> Unit
) {
    val locator = LocalServiceLocator.current
    val viewModel: JournalViewModel = viewModel(
        factory = LambdaViewModelFactory {
            JournalViewModel(
                diaryRepository = locator.diaryRepository,
                getDiaryInsightsUseCase = locator.getDiaryInsightsUseCase
            )
        }
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalJournalPalette.current

    // In-place full-window composer branch
    val composerTarget = state.activeComposer
    if (composerTarget != null) {
        JournalComposerScreen(
            target = composerTarget,
            onDismiss = { didSave -> viewModel.closeComposer(didSave = didSave) }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Editorial Masthead Header
            item(key = "journal_header") {
                JournalMastheadHeader(
                    streakDays = state.streakDays,
                    totalEntries = state.allEntries.size,
                    onBack = onBack,
                    onOpenSearch = onOpenSearch,
                    onOpenCalendar = onOpenCalendar,
                    onOpenInsights = onOpenInsights
                )
            }

            // 2. Real-Time Key-Free Weather Pill
            item(key = "journal_weather") {
                LiveWeatherPill(
                    containerColor = palette.paperLeaf,
                    borderColor = palette.hairline,
                    inkColor = palette.inkPrimary,
                    mutedInkColor = palette.inkSecondary,
                    accentColor = palette.terracotta,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .testTag("journal_weather_pill")
                )
            }

            // 3. Segmented Feed Switcher (All Pages · By Day · Starred)
            item(key = "journal_mode_tabs") {
                JournalFeedModeBar(
                    selectedMode = state.feedMode,
                    onSelectMode = viewModel::selectFeedMode,
                    showTodayJump = state.feedMode == JournalFeedMode.DAY && state.selectedDay != state.todayEpochDay,
                    onJumpToToday = viewModel::jumpToToday
                )
            }

            // 4. Collapsible 30-day Date Ribbon when in By Day mode
            item(key = "journal_date_ribbon") {
                AnimatedVisibility(visible = state.feedMode == JournalFeedMode.DAY) {
                    JournalDateRibbon(
                        selectedDay = state.selectedDay,
                        todayEpochDay = state.todayEpochDay,
                        daysWithEntries = state.daysWithEntries,
                        onSelectDay = viewModel::selectDay
                    )
                }
            }

            // 5. Daily Reflective Writing Prompt Card
            item(key = "journal_prompt_card") {
                JournalPromptCard(
                    prompt = state.reflectionPrompt.text,
                    onWriteWithPrompt = { viewModel.openNewEntry(prompt = state.reflectionPrompt.text) },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            // 6. Mood Filter Strip (only shown when entries exist)
            if (state.allEntries.isNotEmpty()) {
                item(key = "journal_mood_strip") {
                    JournalMoodStrip(
                        selectedMoodKey = state.selectedMoodKey,
                        onSelectMood = viewModel::toggleMoodFilter
                    )
                }
            }

            // 7. Entries Feed or Illustrated Empty State
            if (state.isLoaded && state.visibleEntries.isEmpty()) {
                item(key = "journal_empty") {
                    JournalIllustratedEmptyState(
                        isTrulyEmpty = state.allEntries.isEmpty(),
                        feedMode = state.feedMode,
                        selectedDay = state.selectedDay,
                        hasMoodFilter = state.selectedMoodKey != null,
                        onClearFilter = {
                            viewModel.toggleMoodFilter(null)
                            if (state.feedMode != JournalFeedMode.ALL) {
                                viewModel.selectFeedMode(JournalFeedMode.ALL)
                            }
                        },
                        onCreateEntry = { viewModel.openNewEntry() },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                    )
                }
            } else {
                // Summary ribbon
                item(key = "journal_count_ribbon") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val heading = when (state.feedMode) {
                            JournalFeedMode.ALL -> "Archive (${state.visibleEntries.size})"
                            JournalFeedMode.DAY -> formatJournalFullDate(state.selectedDay)
                            JournalFeedMode.FAVORITES -> "Bookmarked (${state.visibleEntries.size})"
                        }
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.inkSecondary
                        )
                        if (state.totalWords > 0) {
                            Text(
                                text = "${state.totalWords} words total",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                                color = palette.inkMuted
                            )
                        }
                    }
                }

                items(
                    items = state.visibleEntries,
                    key = { it.id }
                ) { entry ->
                    JournalEntryCard(
                        entry = entry,
                        onOpen = { onOpenEntry(entry.id) },
                        onToggleFavorite = { viewModel.toggleFavorite(entry.id) },
                        onEdit = { viewModel.openEditEntry(entry.id) },
                        onDelete = { viewModel.requestDelete(entry.id) },
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }
        }

        // Tactile Terracotta Wax-Seal FAB
        ExtendedFloatingActionButton(
            onClick = { viewModel.openNewEntry() },
            containerColor = palette.terracotta,
            contentColor = palette.onTerracotta,
            shape = RoundedCornerShape(18.dp),
            icon = { Icon(Icons.Filled.Create, contentDescription = null) },
            text = { Text("New Page", fontWeight = FontWeight.SemiBold) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
                .testTag("journal_new_entry_fab")
        )
    }

    if (state.pendingDeleteId != null) {
        JournalDeleteDialog(
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete
        )
    }
}

@Composable
private fun JournalMastheadHeader(
    streakDays: Int,
    totalEntries: Int,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenInsights: () -> Unit
) {
    val palette = LocalJournalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 12.dp, top = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(48.dp)
                .testTag("journal_back_button")
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = palette.inkPrimary
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Journal",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = FrauncesFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.inkPrimary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (totalEntries == 1) "1 page" else "$totalEntries pages",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                    color = palette.inkMuted
                )
                if (streakDays > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = palette.terracotta,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${streakDays}d streak",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = LifeOSMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.terracotta
                        )
                    }
                }
            }
        }

        IconButton(
            onClick = onOpenSearch,
            modifier = Modifier
                .size(48.dp)
                .testTag("journal_search_button")
        ) {
            Icon(Icons.Filled.Search, contentDescription = "Search journal", tint = palette.inkPrimary)
        }
        IconButton(
            onClick = onOpenCalendar,
            modifier = Modifier
                .size(48.dp)
                .testTag("journal_calendar_button")
        ) {
            Icon(Icons.Filled.CalendarMonth, contentDescription = "Calendar archive", tint = palette.inkPrimary)
        }
        IconButton(
            onClick = onOpenInsights,
            modifier = Modifier
                .size(48.dp)
                .testTag("journal_insights_button")
        ) {
            Icon(Icons.Filled.Insights, contentDescription = "Journal insights", tint = palette.inkPrimary)
        }
    }
}

@Composable
private fun JournalFeedModeBar(
    selectedMode: JournalFeedMode,
    onSelectMode: (JournalFeedMode) -> Unit,
    showTodayJump: Boolean,
    onJumpToToday: () -> Unit
) {
    val palette = LocalJournalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(14.dp),
            color = palette.paperInset,
            border = BorderStroke(1.dp, palette.hairline)
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                JournalFeedMode.entries.forEach { mode ->
                    val active = mode == selectedMode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) palette.forestInk else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable(role = Role.Tab) { onSelectMode(mode) }
                            .padding(vertical = 8.dp)
                            .testTag("journal_mode_${mode.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) palette.onForestInk else palette.inkSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (showTodayJump) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.terracotta,
                modifier = Modifier
                    .defaultMinSize(minHeight = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onJumpToToday)
                    .testTag("journal_today_jump")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Today",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onTerracotta,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun JournalPromptCard(
    prompt: String,
    onWriteWithPrompt: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalJournalPalette.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onWriteWithPrompt)
            .testTag("journal_prompt_card"),
        shape = RoundedCornerShape(18.dp),
        color = palette.paperLeaf,
        border = BorderStroke(1.dp, palette.hairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.paperInset),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = palette.ochre,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "TODAY'S REFLECTION PROMPT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = LifeOSMonoFamily,
                        letterSpacing = 0.8.sp,
                        fontSize = 10.sp
                    ),
                    color = palette.ochre
                )
                Text(
                    text = prompt,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FrauncesFamily,
                        fontWeight = FontWeight.Medium
                    ),
                    color = palette.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "Write",
                style = MaterialTheme.typography.labelMedium,
                color = palette.terracotta,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun JournalIllustratedEmptyState(
    isTrulyEmpty: Boolean,
    feedMode: JournalFeedMode,
    selectedDay: Long,
    hasMoodFilter: Boolean,
    onClearFilter: () -> Unit,
    onCreateEntry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalJournalPalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = palette.paperLeaf,
        border = BorderStroke(1.dp, palette.hairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_journal_folio_art),
                contentDescription = "Open journal notebook with fountain pen and pressed leaf",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, palette.hairline, RoundedCornerShape(16.dp))
            )

            val headline = when {
                isTrulyEmpty -> "A fresh cotton leaf awaits"
                hasMoodFilter -> "No pages match this mood"
                feedMode == JournalFeedMode.FAVORITES -> "No bookmarked pages yet"
                else -> "Quiet page on ${formatJournalFullDate(selectedDay)}"
            }
            val body = when {
                isTrulyEmpty -> "Write freely with custom stationery, photos, voice memos, and live sky weather — stored privately on your device."
                hasMoodFilter -> "Try switching moods or clear the filter to view all your pages."
                feedMode == JournalFeedMode.FAVORITES -> "Tap the bookmark icon on any memory to keep it pinned here."
                else -> "Capture a thought, moment, or voice note for this day."
            }

            Text(
                text = headline,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = FrauncesFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.inkPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(4.dp))

            if (hasMoodFilter || (feedMode == JournalFeedMode.FAVORITES && !isTrulyEmpty)) {
                Button(
                    onClick = onClearFilter,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.forestInk,
                        contentColor = palette.onForestInk
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("View All Pages", fontWeight = FontWeight.SemiBold)
                }
            } else {
                Button(
                    onClick = onCreateEntry,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.forestInk,
                        contentColor = palette.onForestInk
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("journal_empty_start_button")
                ) {
                    Icon(Icons.Filled.Create, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Begin Writing", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
