package com.lifeos.app.ui.journal

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.lifeos.app.core.media.PlaybackState
import com.lifeos.app.core.media.formatAudioDuration
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.domain.model.DiaryAttachment
import com.lifeos.app.domain.model.DiaryMoods
import com.lifeos.app.ui.theme.FrauncesFamily
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * Editorial Archival Journal Entry Card.
 * Features stationery-tinted cotton leaf surface, left binding accent rule,
 * date folio column, mood pill, photo thumbnails, voice/place stamps, and bookmark toggle.
 */
@Composable
fun JournalEntryCard(
    entry: JournalEntryCardModel,
    onOpen: () -> Unit,
    onToggleFavorite: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalJournalPalette.current
    val leafColor = entry.stationery.surfaceColor(palette.isDark)
    val accentBarColor = if (entry.stationery == JournalStationery.COTTON) {
        palette.terracotta
    } else {
        entry.stationery.accent
    }
    val date = remember(entry.dateEpochDay) { LocalDate.ofEpochDay(entry.dateEpochDay) }
    val dayNumber = date.dayOfMonth.toString()
    val monthShort = date.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase()
    val weekdayShort = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
    val timeText = remember(entry.timeMinutes) { DateTimeUtils.formatMinutes(entry.timeMinutes) }
    val mood = remember(entry.moodKey) { DiaryMoods.fromStored(entry.moodKey) }

    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onOpen)
            .testTag("journal_entry_card_${entry.id}"),
        shape = RoundedCornerShape(20.dp),
        color = leafColor,
        border = BorderStroke(1.dp, palette.hairline),
        shadowElevation = if (palette.isDark) 0.dp else 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top hairline binding accent
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(accentBarColor.copy(alpha = 0.72f))
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header row: editorial date folio + mood + bookmark/menu actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Archival Date Folio Stamp
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.paperInset)
                                .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = dayNumber,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = FrauncesFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = monthShort,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = LifeOSMonoFamily,
                                        fontSize = 9.sp,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = palette.inkMuted
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "$weekdayShort · $timeText",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = LifeOSMonoFamily),
                                color = palette.inkSecondary,
                                maxLines = 1
                            )
                            if (mood != null) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(moodChipTint(mood.key, palette.isDark))
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(mood.emoji, fontSize = 12.sp)
                                    Text(
                                        text = mood.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.inkPrimary
                                    )
                                }
                            }
                        }
                    }

                    if (onToggleFavorite != null) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("journal_fav_${entry.id}")
                        ) {
                            Icon(
                                imageVector = if (entry.isFavorite) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (entry.isFavorite) "Remove bookmark" else "Bookmark page",
                                tint = if (entry.isFavorite) palette.terracotta else palette.inkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (onEdit != null || onDelete != null) {
                        Box {
                            IconButton(
                                onClick = { menuOpen = true },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Filled.MoreVert,
                                    contentDescription = "Page options",
                                    tint = palette.inkMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = menuOpen,
                                onDismissRequest = { menuOpen = false }
                            ) {
                                if (onEdit != null) {
                                    DropdownMenuItem(
                                        text = { Text("Edit page") },
                                        leadingIcon = { Icon(Icons.Filled.Edit, null) },
                                        onClick = {
                                            menuOpen = false
                                            onEdit()
                                        }
                                    )
                                }
                                if (onDelete != null) {
                                    DropdownMenuItem(
                                        text = { Text("Delete page", color = MaterialTheme.colorScheme.error) },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Filled.Delete,
                                                null,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        onClick = {
                                            menuOpen = false
                                            onDelete()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Title + Body Excerpt
                if (!entry.title.isNullOrBlank()) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = FrauncesFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = palette.inkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = entry.content,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    color = palette.inkSecondary,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )

                // Inline Photo Thumbnail Strip (real app-private images via Coil)
                if (entry.photos.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        entry.photos.take(4).forEach { photo ->
                            val file = remember(photo.filePath) { File(photo.filePath) }
                            if (file.exists()) {
                                AsyncImage(
                                    model = file,
                                    contentDescription = "Journal photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 88.dp, height = 72.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
                                )
                            }
                        }
                    }
                }

                // Metadata footer: voice memo chip, place stamp, tags, word count
                val hasMeta = entry.voiceNote != null || entry.place != null || entry.tags.isNotEmpty()
                if (hasMeta || entry.wordCount > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        entry.voiceNote?.let { vn ->
                            JournalMetaPill(
                                icon = Icons.Filled.GraphicEq,
                                text = formatAudioDuration(vn.durationMillis),
                                tint = palette.forestInk
                            )
                        }
                        entry.place?.let { place ->
                            val label = place.placeName.ifBlank {
                                String.format(Locale.US, "%.2f, %.2f", place.latitude, place.longitude)
                            }
                            JournalMetaPill(
                                icon = Icons.Filled.Place,
                                text = label,
                                tint = palette.terracotta
                            )
                        }
                        entry.tags.take(3).forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.paperInset)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                        if (entry.wordCount > 0) {
                            Text(
                                text = "${entry.wordCount} words",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                                color = palette.inkMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JournalMetaPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color
) {
    val palette = LocalJournalPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(palette.paperInset)
            .border(1.dp, palette.hairline, RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = palette.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Scrollable horizontal 30-day date strip with terracotta ink memory dots.
 */
@Composable
fun JournalDateRibbon(
    selectedDay: Long,
    todayEpochDay: Long,
    daysWithEntries: Set<Long>,
    onSelectDay: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalJournalPalette.current
    val days = remember(todayEpochDay) {
        ((todayEpochDay - 29L)..todayEpochDay).toList()
    }
    val listState = rememberLazyListState()

    LaunchedEffect(selectedDay, days) {
        val index = days.indexOf(selectedDay)
        if (index >= 0) {
            listState.animateScrollToItem((index - 2).coerceAtLeast(0))
        }
    }

    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(days, key = { it }) { epochDay ->
            val localDate = remember(epochDay) { LocalDate.ofEpochDay(epochDay) }
            val isSelected = epochDay == selectedDay
            val isToday = epochDay == todayEpochDay
            val hasEntry = epochDay in daysWithEntries

            val bgColor by animateColorAsState(
                targetValue = when {
                    isSelected -> palette.forestInk
                    isToday -> palette.paperInset
                    else -> palette.paperLeaf
                },
                label = "dayBg"
            )
            val textColor = if (isSelected) palette.onForestInk else palette.inkPrimary
            val subTextColor = if (isSelected) palette.onForestInk.copy(alpha = 0.78f) else palette.inkMuted

            Column(
                modifier = Modifier
                    .defaultMinSize(minWidth = 50.dp, minHeight = 64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(bgColor)
                    .border(
                        width = if (isToday && !isSelected) 1.5.dp else 1.dp,
                        color = when {
                            isSelected -> palette.forestInk
                            isToday -> palette.terracotta
                            else -> palette.hairline
                        },
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable(role = Role.Button) { onSelectDay(epochDay) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = localDate.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
                    style = MaterialTheme.typography.labelSmall,
                    color = subTextColor
                )
                Text(
                    text = localDate.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FrauncesFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = textColor
                )
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                !hasEntry -> Color.Transparent
                                isSelected -> palette.terracotta
                                else -> palette.terracotta
                            }
                        )
                )
            }
        }
    }
}

/**
 * Horizontal Mood Filter pill strip.
 */
@Composable
fun JournalMoodStrip(
    selectedMoodKey: String?,
    onSelectMood: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalJournalPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val allSelected = selectedMoodKey == null
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (allSelected) palette.forestInk else palette.paperLeaf,
            border = BorderStroke(1.dp, if (allSelected) palette.forestInk else palette.hairline),
            modifier = Modifier
                .defaultMinSize(minHeight = 38.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable(role = Role.Button) { onSelectMood(null) }
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "All moods",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (allSelected) palette.onForestInk else palette.inkSecondary
                )
            }
        }

        DiaryMoods.OPTIONS.forEach { mood ->
            val selected = selectedMoodKey.equals(mood.key, ignoreCase = true)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (selected) palette.forestInk else moodChipTint(mood.key, palette.isDark),
                border = BorderStroke(
                    1.dp,
                    if (selected) palette.forestInk else palette.hairline
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 38.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(role = Role.Button) { onSelectMood(mood.key) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(mood.emoji, fontSize = 14.sp)
                    Text(
                        text = mood.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) palette.onForestInk else palette.inkPrimary
                    )
                }
            }
        }
    }
}

/**
 * Shared inline voice memo playback card used in both Composer and Detail Reader.
 */
@Composable
fun JournalVoiceMemoCard(
    voiceNote: DiaryAttachment.VoiceNote,
    playbackState: PlaybackState,
    onTogglePlay: () -> Unit,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalJournalPalette.current
    val isPlaying = playbackState is PlaybackState.Playing && playbackState.filePath == voiceNote.filePath
    val statusText = when {
        playbackState is PlaybackState.MissingFile -> "Audio file missing"
        playbackState is PlaybackState.Failed -> "Could not play audio"
        isPlaying -> "Playing · ${formatAudioDuration(voiceNote.durationMillis)}"
        else -> "Voice memo · ${formatAudioDuration(voiceNote.durationMillis)}"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = palette.paperInset,
        border = BorderStroke(1.dp, palette.hairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isPlaying) palette.terracotta else palette.forestInk)
                    .clickable(role = Role.Button, onClick = onTogglePlay)
                    .testTag("journal_voice_play_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Stop voice memo" else "Play voice memo",
                    tint = if (isPlaying) palette.onTerracotta else palette.onForestInk,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.inkPrimary
                )
                Text(
                    text = if (isPlaying) "Tap stop to pause" else "Saved privately on device",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted
                )
            }

            if (onRemove != null) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Remove voice memo",
                        tint = palette.inkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun JournalDeleteDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Delete this page?",
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FrauncesFamily)
            )
        },
        text = {
            Text("This journal page and its attached photos or voice memo will be permanently removed from your device.")
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

internal fun formatJournalFullDate(epochDay: Long): String {
    val date = LocalDate.ofEpochDay(epochDay)
    return date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault()))
}
