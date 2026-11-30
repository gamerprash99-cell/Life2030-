package com.lifeos.app.ui.journal

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.media.DiaryAudioPlayer
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.domain.model.DiaryMoods
import com.lifeos.app.domain.model.DiaryWeather
import com.lifeos.app.ui.components.weatherIconForCondition
import com.lifeos.app.ui.theme.FrauncesFamily
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Brand-new Archival Book Page Reader screen built from zero.
 */
@Composable
fun JournalDetailScreen(
    entryId: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val locator = LocalServiceLocator.current
    val palette = LocalJournalPalette.current
    val scope = rememberCoroutineScope()

    val entity by remember(entryId) {
        locator.diaryRepository.observeById(entryId)
    }.collectAsStateWithLifecycle(initialValue = null)

    var hasObservedInitial by remember(entryId) { mutableStateOf(false) }
    LaunchedEffect(entity) {
        if (entity != null) hasObservedInitial = true
    }

    var isEditing by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val audioPlayer = remember { DiaryAudioPlayer() }
    val playbackState by audioPlayer.state.collectAsStateWithLifecycle()
    DisposableEffect(audioPlayer) {
        onDispose { audioPlayer.release() }
    }

    if (isEditing) {
        JournalComposerScreen(
            target = ActiveComposerTarget.EditEntry(entryId),
            onDismiss = { isEditing = false }
        )
        return
    }

    val currentEntity = entity
    if (currentEntity == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.canvas),
            contentAlignment = Alignment.Center
        ) {
            if (!hasObservedInitial) {
                CircularProgressIndicator(color = palette.forestInk)
            } else {
                Text(
                    text = "This page is no longer available.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.inkSecondary
                )
            }
        }
        return
    }

    val model = remember(currentEntity) { currentEntity.toJournalCardModel() }
    val mood = remember(model.moodKey) { DiaryMoods.fromStored(model.moodKey) }
    val pageBg = model.stationery.surfaceColor(palette.isDark)

    var liveWeather by remember(model.place) {
        mutableStateOf<DiaryWeather>(DiaryWeather.Unavailable(DiaryWeather.UnavailableReason.NO_LOCATION))
    }
    LaunchedEffect(model.place) {
        val place = model.place ?: return@LaunchedEffect
        liveWeather = locator.weatherRepository.weatherFor(place)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBg)
    ) {
        // Editorial Reader Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("journal_detail_back")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.inkPrimary)
            }

            Spacer(Modifier.weight(1f))

            IconButton(
                onClick = {
                    scope.launch { locator.diaryRepository.toggleFavorite(entryId) }
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("journal_detail_favorite")
            ) {
                Icon(
                    imageVector = if (model.isFavorite) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = if (model.isFavorite) "Remove bookmark" else "Bookmark page",
                    tint = if (model.isFavorite) palette.terracotta else palette.inkPrimary
                )
            }

            IconButton(
                onClick = {
                    val shareBody = buildString {
                        appendLine(formatJournalFullDate(model.dateEpochDay))
                        model.title?.let { appendLine(it); appendLine() }
                        append(model.content)
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareBody)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share journal page"))
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("journal_detail_share")
            ) {
                Icon(Icons.Filled.Share, contentDescription = "Share page", tint = palette.inkPrimary)
            }

            IconButton(
                onClick = { isEditing = true },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("journal_detail_edit")
            ) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit page", tint = palette.forestInk)
            }

            IconButton(
                onClick = { showDeleteDialog = true },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("journal_detail_delete")
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete page", tint = MaterialTheme.colorScheme.error)
            }
        }

        HorizontalDivider(color = palette.hairline)

        // Page Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Date Folio + Mood Badge
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${formatJournalFullDate(model.dateEpochDay)} · ${DateTimeUtils.formatMinutes(model.timeMinutes)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = LifeOSMonoFamily),
                    color = palette.terracotta
                )

                if (mood != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = moodChipTint(mood.key, palette.isDark),
                        border = BorderStroke(1.dp, palette.hairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(mood.emoji, fontSize = 16.sp)
                            Text(
                                text = mood.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.inkPrimary
                            )
                        }
                    }
                }
            }

            // Title
            model.title?.let { title ->
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FrauncesFamily,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 34.sp
                    ),
                    color = palette.inkPrimary
                )
            }

            // Photo Gallery
            if (model.photos.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    model.photos.forEach { photo ->
                        val file = remember(photo.filePath) { File(photo.filePath) }
                        if (file.exists()) {
                            AsyncImage(
                                model = file,
                                contentDescription = "Journal photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 240.dp, height = 180.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(1.dp, palette.hairline, RoundedCornerShape(18.dp))
                            )
                        }
                    }
                }
            }

            // Body Text
            Text(
                text = model.content,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.5.sp,
                    lineHeight = 29.sp
                ),
                color = palette.inkPrimary
            )

            // Inline Voice Memo Player
            model.voiceNote?.let { vn ->
                JournalVoiceMemoCard(
                    voiceNote = vn,
                    playbackState = playbackState,
                    onTogglePlay = { audioPlayer.toggle(vn.filePath) }
                )
            }

            // Place + Real-Time Open-Meteo Weather Card
            model.place?.let { place ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.paperInset,
                    border = BorderStroke(1.dp, palette.hairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Place, null, tint = palette.terracotta, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = place.placeName.ifBlank {
                                    String.format(Locale.US, "%.3f, %.3f", place.latitude, place.longitude)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.inkPrimary
                            )
                            val weather = liveWeather
                            if (weather is DiaryWeather.Available) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        weatherIconForCondition(weather.condition),
                                        contentDescription = null,
                                        tint = palette.ochre,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${weather.temperatureCelsius.roundToInt()}°C · ${weather.condition}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                                        color = palette.inkSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Tags Row
            if (model.tags.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    model.tags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.paperInset,
                            border = BorderStroke(1.dp, palette.hairline)
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.inkSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.hairline)

            // Editorial Word Count Footer
            val readMin = ((model.wordCount + 199) / 200).coerceAtLeast(1)
            Text(
                text = "${model.wordCount} words · $readMin min read · Stored locally on device",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                color = palette.inkMuted
            )

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDeleteDialog) {
        JournalDeleteDialog(
            onConfirm = {
                showDeleteDialog = false
                scope.launch {
                    audioPlayer.stop()
                    locator.diaryRepository.delete(entryId)
                    onBack()
                }
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}
