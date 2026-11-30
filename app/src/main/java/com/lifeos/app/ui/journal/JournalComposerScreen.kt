package com.lifeos.app.ui.journal

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import androidx.compose.runtime.rememberCoroutineScope
import com.lifeos.app.core.ai.DiaryCopilotSuggestion
import com.lifeos.app.core.ai.SmartCommand
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.media.DevicePhotoImporter
import com.lifeos.app.core.media.DiaryAudioPlayer
import com.lifeos.app.core.media.DiaryAudioRecorder
import com.lifeos.app.core.media.RecordingState
import com.lifeos.app.core.media.formatAudioDuration
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.core.util.PermissionManager
import com.lifeos.app.domain.model.DiaryMoods
import com.lifeos.app.domain.model.DiaryWeather
import com.lifeos.app.ui.components.rememberReminderPermissionHost
import com.lifeos.app.ui.components.weatherIconForCondition
import com.lifeos.app.ui.navigation.ComposerWindowOwner
import com.lifeos.app.ui.theme.FrauncesFamily
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Brand-new distraction-free Journal Writing Studio built from zero.
 */
@Composable
fun JournalComposerScreen(
    target: ActiveComposerTarget,
    onDismiss: (didSave: Boolean) -> Unit
) {
    ComposerWindowOwner()

    val context = LocalContext.current
    val locator = LocalServiceLocator.current
    val palette = LocalJournalPalette.current

    val vmKey = remember(target) {
        when (target) {
            is ActiveComposerTarget.NewEntry -> "journal_new_${target.epochDay}_${target.initialPrompt.hashCode()}"
            is ActiveComposerTarget.EditEntry -> "journal_edit_${target.entryId}"
        }
    }

    val viewModel: JournalComposerViewModel = viewModel(
        key = vmKey,
        factory = LambdaViewModelFactory {
            JournalComposerViewModel(
                diaryRepository = locator.diaryRepository,
                photoImporter = DevicePhotoImporter(locator.appContext),
                audioRecorder = DiaryAudioRecorder(locator.appContext),
                audioPlayback = DiaryAudioPlayer(),
                locationProvider = locator.deviceLocationProvider,
                weatherRepository = locator.weatherRepository,
                initialEntryId = (target as? ActiveComposerTarget.EditEntry)?.entryId,
                initialEpochDay = (target as? ActiveComposerTarget.NewEntry)?.epochDay
                    ?: DateTimeUtils.today().toEpochDay(),
                initialPrompt = (target as? ActiveComposerTarget.NewEntry)?.initialPrompt
            )
        }
    )

    val state by viewModel.state.collectAsStateWithLifecycle()
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onDismiss(true)
    }

    DisposableEffect(Unit) {
        onDispose {
            if (!state.isSaved) {
                viewModel.cancelVoiceRecording()
            }
        }
    }

    val requestClose: () -> Unit = {
        if (state.hasUnsavedChanges && !state.isSaved) {
            showDiscardDialog = true
        } else {
            viewModel.discardUnsavedMedia()
            onDismiss(false)
        }
    }

    BackHandler(onBack = requestClose)

    // Zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.importPhoto(uri)
    }

    // Microphone permission requested only when tapping Voice
    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.startVoiceRecording()
    }

    // Location permission requested only when tapping Place
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (granted) viewModel.attachCurrentLocation()
    }

    val paperBg = state.stationery.surfaceColor(palette.isDark)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(paperBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // 1. Studio Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = requestClose,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("composer_close_button")
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Close editor", tint = palette.inkPrimary)
            }

            // Date & Time interactive stamps
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val dateLabel = remember(state.dateEpochDay) {
                    LocalDate.ofEpochDay(state.dateEpochDay)
                        .format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
                }
                val timeLabel = remember(state.timeMinutes) {
                    DateTimeUtils.formatMinutes(state.timeMinutes)
                }

                StudioDateChip(
                    icon = Icons.Filled.CalendarToday,
                    label = dateLabel,
                    onClick = { showDatePicker = true },
                    testTag = "composer_date_chip"
                )
                StudioDateChip(
                    icon = Icons.Filled.Schedule,
                    label = timeLabel,
                    onClick = { showTimePicker = true },
                    testTag = "composer_time_chip"
                )
            }

            Button(
                onClick = viewModel::save,
                enabled = state.canSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.forestInk,
                    contentColor = palette.onForestInk,
                    disabledContainerColor = palette.paperInset,
                    disabledContentColor = palette.inkMuted
                ),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 42.dp)
                    .padding(end = 6.dp)
                    .testTag("composer_save_button")
            ) {
                if (state.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = palette.onForestInk
                    )
                } else {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }
        }

        HorizontalDivider(color = palette.hairline)

        // Error banner if any
        AnimatedVisibility(visible = state.errorMessage != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = state.errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = viewModel::clearError) {
                        Text("Dismiss")
                    }
                }
            }
        }

        // 2. Scrollable Writing Canvas
        if (state.isLoading) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.forestInk)
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .journalPaperPattern(
                        pattern = state.paperPattern,
                        lineColor = palette.ruledLine,
                        marginColor = palette.marginRule
                    )
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Mood Selector Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DiaryMoods.OPTIONS.forEach { mood ->
                        val selected = state.moodKey.equals(mood.key, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) palette.forestInk else moodChipTint(mood.key, palette.isDark),
                            border = BorderStroke(1.dp, if (selected) palette.forestInk else palette.hairline),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(role = Role.Button) { viewModel.onMoodSelect(mood.key) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(mood.emoji, fontSize = 14.sp)
                                Text(
                                    text = mood.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) palette.onForestInk else palette.inkPrimary
                                )
                            }
                        }
                    }
                }

                // Title Field
                BasicTextField(
                    value = state.title,
                    onValueChange = viewModel::onTitleChange,
                    textStyle = TextStyle(
                        fontFamily = FrauncesFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        lineHeight = 32.sp,
                        color = palette.inkPrimary
                    ),
                    cursorBrush = SolidColor(palette.terracotta),
                    decorationBox = { inner ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (state.title.isEmpty()) {
                                Text(
                                    text = "Page title (optional)",
                                    style = TextStyle(
                                        fontFamily = FrauncesFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 24.sp,
                                        lineHeight = 32.sp,
                                        color = palette.inkMuted.copy(alpha = 0.65f)
                                    )
                                )
                            }
                            inner()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("composer_title_input")
                )

                // Main Body Editor
                BasicTextField(
                    value = state.content,
                    onValueChange = viewModel::onContentChange,
                    textStyle = TextStyle(
                        fontFamily = state.fontStyle.family,
                        fontWeight = FontWeight.Normal,
                        fontSize = if (state.fontStyle == JournalFontStyle.HANDWRITTEN) 18.sp else 16.sp,
                        lineHeight = 30.sp,
                        color = palette.inkPrimary
                    ),
                    cursorBrush = SolidColor(palette.terracotta),
                    decorationBox = { inner ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 200.dp)
                        ) {
                            if (state.content.isEmpty()) {
                                Text(
                                    text = "Write what stays with you today…",
                                    style = TextStyle(
                                        fontFamily = state.fontStyle.family,
                                        fontSize = if (state.fontStyle == JournalFontStyle.HANDWRITTEN) 18.sp else 16.sp,
                                        lineHeight = 30.sp,
                                        color = palette.inkMuted.copy(alpha = 0.7f)
                                    )
                                )
                            }
                            inner()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("composer_body_input")
                )

                // Live Word Count + Reading Time + Character Counter
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildString {
                            append(if (state.wordCount == 1) "1 word" else "${state.wordCount} words")
                            if (state.readingMinutes > 0) append(" · ${state.readingMinutes} min read")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                        color = palette.inkMuted
                    )
                    Text(
                        text = "${state.content.length} / ${JournalComposerViewModel.MAX_CONTENT_LENGTH}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                        color = palette.inkMuted
                    )
                }

                // Active Tags Row
                if (state.tags.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.tags.forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.paperInset,
                                border = BorderStroke(1.dp, palette.hairline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "#$tag",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.inkPrimary
                                    )
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Remove tag $tag",
                                        tint = palette.inkMuted,
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable { viewModel.removeTag(tag) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Voice Recorder Banner (while recording)
                val recording = state.recordingState
                if (recording is RecordingState.Recording) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.terracotta.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, palette.terracotta)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(palette.terracotta)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Recording voice memo · ${formatAudioDuration(recording.elapsedMillis)}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = LifeOSMonoFamily),
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = "Level ${(recording.amplitude / 327).coerceIn(0, 100)}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkSecondary
                                )
                            }
                            TextButton(onClick = viewModel::cancelVoiceRecording) {
                                Text("Cancel", color = palette.inkSecondary)
                            }
                            Button(
                                onClick = viewModel::stopVoiceRecording,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.terracotta,
                                    contentColor = palette.onTerracotta
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Stop, contentDescription = "Stop recording", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Save")
                            }
                        }
                    }
                }

                // Saved Voice Memo Attachment
                state.voiceNote?.let { vn ->
                    JournalVoiceMemoCard(
                        voiceNote = vn,
                        playbackState = state.playbackState,
                        onTogglePlay = viewModel::toggleVoicePlayback,
                        onRemove = viewModel::removeVoiceNote
                    )
                }

                // Attached Place + Live Open-Meteo Weather Stamp
                if (state.place != null || state.locationStatus is JournalLocationStatus.Loading || state.locationStatus is JournalLocationStatus.Error) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.paperInset,
                        border = BorderStroke(1.dp, palette.hairline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            when (val locStatus = state.locationStatus) {
                                JournalLocationStatus.Loading -> {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = palette.terracotta
                                    )
                                    Text(
                                        text = "Finding your place & live weather…",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.inkSecondary
                                    )
                                }
                                is JournalLocationStatus.Error -> {
                                    Icon(Icons.Filled.Place, null, tint = palette.terracotta, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = locStatus.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.inkSecondary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                JournalLocationStatus.Idle -> {
                                    val place = state.place
                                    if (place != null) {
                                        Icon(Icons.Filled.Place, null, tint = palette.terracotta, modifier = Modifier.size(18.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = place.placeName.ifBlank {
                                                    String.format(Locale.US, "%.3f, %.3f", place.latitude, place.longitude)
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                color = palette.inkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val w = state.weather
                                            if (w is DiaryWeather.Available) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        weatherIconForCondition(w.condition),
                                                        contentDescription = null,
                                                        tint = palette.ochre,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = "${w.temperatureCelsius.roundToInt()}°C · ${w.condition}",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                                                        color = palette.inkSecondary
                                                    )
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = viewModel::removeLocation,
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = "Remove place", tint = palette.inkMuted, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Attached Photos Gallery
                if (state.photos.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        state.photos.forEach { photo ->
                            Box(modifier = Modifier.size(104.dp)) {
                                AsyncImage(
                                    model = File(photo.filePath),
                                    contentDescription = "Attached photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(1.dp, palette.hairline, RoundedCornerShape(14.dp))
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(palette.inkPrimary.copy(alpha = 0.78f))
                                        .clickable { viewModel.removePhoto(photo.filePath) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Remove photo",
                                        tint = palette.paperLeaf,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Contextual Studio Drawer (Paper & Font / Tags / Quick Inserts)
        AnimatedVisibility(visible = state.openSheet != JournalStudioSheet.NONE) {
            Surface(
                color = palette.paperLeaf,
                border = BorderStroke(1.dp, palette.hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                when (state.openSheet) {
                    JournalStudioSheet.STUDIO_STYLE -> StudioStyleDrawer(
                        stationery = state.stationery,
                        paperPattern = state.paperPattern,
                        fontStyle = state.fontStyle,
                        onSelectStationery = viewModel::onStationerySelect,
                        onSelectPattern = viewModel::onPaperPatternSelect,
                        onSelectFont = viewModel::onFontStyleSelect
                    )
                    JournalStudioSheet.TAGS -> StudioTagsDrawer(
                        onAddTag = viewModel::addTag
                    )
                    JournalStudioSheet.INSERT_BLOCK -> StudioInsertDrawer(
                        onInsert = viewModel::insertBlockSnippet
                    )
                    JournalStudioSheet.AI_COPILOT -> StudioAiCopilotDrawer(
                        title = state.title,
                        content = state.content,
                        moodKey = state.moodKey,
                        existingTags = state.tags,
                        onAddTag = viewModel::addTag,
                        onInsertText = viewModel::insertBlockSnippet
                    )
                    JournalStudioSheet.NONE -> Unit
                }
            }
        }

        // 4. Docked Functional Studio Toolbar (ZERO dead buttons!)
        HorizontalDivider(color = palette.hairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.paperLeaf)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioToolbarIcon(
                icon = Icons.Filled.AutoAwesome,
                label = "AI Help",
                selected = state.openSheet == JournalStudioSheet.AI_COPILOT,
                onClick = { viewModel.toggleSheet(JournalStudioSheet.AI_COPILOT) },
                testTag = "studio_tool_ai"
            )
            StudioToolbarIcon(
                icon = Icons.Filled.PhotoLibrary,
                label = "Photo",
                selected = false,
                onClick = {
                    viewModel.dismissSheet()
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                testTag = "studio_tool_photo"
            )
            StudioToolbarIcon(
                icon = Icons.Filled.Mic,
                label = "Voice",
                selected = state.recordingState is RecordingState.Recording,
                onClick = {
                    viewModel.dismissSheet()
                    if (state.recordingState is RecordingState.Recording) {
                        viewModel.stopVoiceRecording()
                    } else if (PermissionManager.hasPermission(context, Manifest.permission.RECORD_AUDIO)) {
                        viewModel.startVoiceRecording()
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                testTag = "studio_tool_voice"
            )
            StudioToolbarIcon(
                icon = Icons.Filled.Place,
                label = "Place",
                selected = state.place != null,
                onClick = {
                    viewModel.dismissSheet()
                    val hasLoc = PermissionManager.hasPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ||
                        PermissionManager.hasPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                    if (hasLoc) {
                        viewModel.attachCurrentLocation()
                    } else {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            )
                        )
                    }
                },
                testTag = "studio_tool_place"
            )
            StudioToolbarIcon(
                icon = Icons.Filled.Tag,
                label = "Tags",
                selected = state.openSheet == JournalStudioSheet.TAGS,
                onClick = { viewModel.toggleSheet(JournalStudioSheet.TAGS) },
                testTag = "studio_tool_tags"
            )
            StudioToolbarIcon(
                icon = Icons.Filled.FormatListBulleted,
                label = "Insert",
                selected = state.openSheet == JournalStudioSheet.INSERT_BLOCK,
                onClick = { viewModel.toggleSheet(JournalStudioSheet.INSERT_BLOCK) },
                testTag = "studio_tool_insert"
            )
            StudioToolbarIcon(
                icon = Icons.Filled.Palette,
                label = "Paper",
                selected = state.openSheet == JournalStudioSheet.STUDIO_STYLE,
                onClick = { viewModel.toggleSheet(JournalStudioSheet.STUDIO_STYLE) },
                testTag = "studio_tool_paper"
            )
        }
    }

    // Discard Confirmation Dialog
    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard unsaved page?") },
            text = { Text("Your edits on this page have not been saved yet.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        viewModel.discardUnsavedMedia()
                        onDismiss(false)
                    }
                ) {
                    Text("Discard", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Keep writing")
                }
            }
        )
    }

    // Material 3 Date Picker
    if (showDatePicker) {
        val initialMillis = remember(state.dateEpochDay) {
            LocalDate.ofEpochDay(state.dateEpochDay)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            viewModel.onDateChange(picked.toEpochDay())
                        }
                        showDatePicker = false
                    }
                ) { Text("Set Date") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    // Material 3 Time Picker
    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = (state.timeMinutes / 60).coerceIn(0, 23),
            initialMinute = (state.timeMinutes % 60).coerceIn(0, 59)
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Entry Time") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.onTimeChange(timeState.hour * 60 + timeState.minute)
                        showTimePicker = false
                    }
                ) { Text("Set Time") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StudioDateChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalJournalPalette.current
    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.paperInset)
            .border(1.dp, palette.hairline, RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = palette.inkSecondary, modifier = Modifier.size(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
            color = palette.inkPrimary
        )
    }
}

@Composable
private fun StudioToolbarIcon(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalJournalPalette.current
    Column(
        modifier = Modifier
            .defaultMinSize(minWidth = 52.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) palette.paperInset else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) palette.terracotta else palette.inkPrimary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (selected) palette.terracotta else palette.inkMuted
        )
    }
}

@Composable
private fun StudioStyleDrawer(
    stationery: JournalStationery,
    paperPattern: JournalPaperPattern,
    fontStyle: JournalFontStyle,
    onSelectStationery: (JournalStationery) -> Unit,
    onSelectPattern: (JournalPaperPattern) -> Unit,
    onSelectFont: (JournalFontStyle) -> Unit
) {
    val palette = LocalJournalPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("STATIONERY LEAF", style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily), color = palette.inkMuted)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            JournalStationery.entries.forEach { preset ->
                val selected = preset == stationery
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable { onSelectStationery(preset) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(preset.surfaceColor(palette.isDark))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) palette.terracotta else palette.hairline,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(Icons.Filled.Check, null, tint = palette.terracotta, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(preset.label, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            JournalPaperPattern.entries.forEach { pat ->
                val active = pat == paperPattern
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectPattern(pat) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) palette.forestInk else palette.paperInset
                ) {
                    Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text(
                            pat.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) palette.onForestInk else palette.inkPrimary
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            JournalFontStyle.entries.forEach { font ->
                val active = font == fontStyle
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectFont(font) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) palette.forestInk else palette.paperInset
                ) {
                    Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text(
                            font.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = font.family),
                            color = if (active) palette.onForestInk else palette.inkPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioTagsDrawer(
    onAddTag: (String) -> Unit
) {
    val palette = LocalJournalPalette.current
    var draft by remember { mutableStateOf("") }
    val suggestions = listOf("gratitude", "work", "family", "travel", "health", "ideas", "reflection")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Add a tag…") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (draft.isNotBlank()) {
                        onAddTag(draft)
                        draft = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.forestInk,
                    contentColor = palette.onForestInk
                )
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add tag")
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.forEach { tag ->
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.paperInset,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onAddTag(tag) }
                ) {
                    Text(
                        text = "+ #$tag",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioInsertDrawer(
    onInsert: (String) -> Unit
) {
    val palette = LocalJournalPalette.current
    val nowTime = remember { DateTimeUtils.formatMinutes(DateTimeUtils.nowMinutesOfDay()) }
    val snippets = listOf(
        "• Bullet item" to "• ",
        "☐ Checklist" to "☐ ",
        "1. Numbered" to "1. ",
        "Gratitude x3" to "Grateful today for:\n• \n• \n• ",
        "Divider" to "──────────\n",
        "Time stamp" to "[$nowTime] "
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("QUICK INSERTS", style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily), color = palette.inkMuted)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            snippets.forEach { (label, snippet) ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.paperInset,
                    border = BorderStroke(1.dp, palette.hairline),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onInsert(snippet) }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudioAiCopilotDrawer(
    title: String,
    content: String,
    moodKey: String?,
    existingTags: List<String>,
    onAddTag: (String) -> Unit,
    onInsertText: (String) -> Unit
) {
    val locator = LocalServiceLocator.current
    val palette = LocalJournalPalette.current
    val scope = rememberCoroutineScope()
    val reminderPermissionHost = rememberReminderPermissionHost()

    var loading by remember { mutableStateOf(false) }
    var suggestion by remember { mutableStateOf<DiaryCopilotSuggestion?>(null) }
    var addedTaskTitles by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(Unit) {
        loading = true
        suggestion = locator.hybridAiCompanionService.analyzeDiaryDraft(
            title = title,
            body = content,
            moodKey = moodKey
        )
        loading = false
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (suggestion?.isOfflineFallback == true) Icons.Filled.CloudOff else Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = palette.forestInk,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (suggestion?.isOfflineFallback == true) "AI Co-Pilot · Offline" else "AI Diary Co-Pilot",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.inkPrimary
                )
            }
            TextButton(
                onClick = {
                    scope.launch {
                        loading = true
                        suggestion = locator.hybridAiCompanionService.analyzeDiaryDraft(
                            title = title,
                            body = content,
                            moodKey = moodKey
                        )
                        loading = false
                    }
                },
                enabled = !loading
            ) {
                Text("Refresh", style = MaterialTheme.typography.labelMedium, color = palette.forestInk)
            }
        }

        if (loading) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(vertical = 6.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = palette.forestInk
                )
                Text(
                    text = "Reading your draft for hashtags, prompts & reminders…",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkSecondary
                )
            }
        } else {
            val res = suggestion
            if (res != null) {
                if (res.hashtags.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Tap to add #hashtags",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkMuted
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            res.hashtags.forEach { tag ->
                                val alreadyAdded = existingTags.any { it.equals(tag, ignoreCase = true) }
                                Surface(
                                    onClick = { if (!alreadyAdded) onAddTag(tag) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (alreadyAdded) palette.forestInk.copy(alpha = 0.14f) else palette.paperInset,
                                    border = BorderStroke(
                                        1.dp,
                                        if (alreadyAdded) palette.forestInk else palette.hairline
                                    )
                                ) {
                                    Text(
                                        text = if (alreadyAdded) "✓ #$tag" else "+ #$tag",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (alreadyAdded) palette.forestInk else palette.inkPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (res.reflectionPrompt.isNotBlank()) {
                    Surface(
                        onClick = { onInsertText("${res.reflectionPrompt}\n") },
                        shape = RoundedCornerShape(12.dp),
                        color = palette.paperInset,
                        border = BorderStroke(1.dp, palette.hairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Reflection prompt · tap to insert",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.forestInk
                            )
                            Text(
                                text = res.reflectionPrompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkPrimary
                            )
                        }
                    }
                }

                if (res.continuationSuggestion.isNotBlank()) {
                    Surface(
                        onClick = { onInsertText(res.continuationSuggestion) },
                        shape = RoundedCornerShape(12.dp),
                        color = palette.paperInset,
                        border = BorderStroke(1.dp, palette.hairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Writing starter · tap to continue",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.forestInk
                            )
                            Text(
                                text = res.continuationSuggestion,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkPrimary
                            )
                        }
                    }
                }

                if (res.extractedTasks.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Reminders spotted in your entry",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkMuted
                        )
                        res.extractedTasks.forEach { taskCmd ->
                            val saved = taskCmd.title in addedTaskTitles
                            Surface(
                                onClick = {
                                    if (!saved) {
                                        val createAction = {
                                            scope.launch {
                                                locator.taskRepository.createTask(
                                                    title = taskCmd.title,
                                                    description = "From journal entry",
                                                    dueDateEpochDay = taskCmd.dueDateEpochDay,
                                                    dueTimeMinutes = taskCmd.dueTimeMinutes,
                                                    priority = taskCmd.priority,
                                                    category = taskCmd.category,
                                                    reminderEpochMillis = taskCmd.reminderEpochMillis,
                                                    reminderRepeatType = taskCmd.reminderRepeatType,
                                                    repeatRule = taskCmd.repeatRule
                                                )
                                                addedTaskTitles = addedTaskTitles + taskCmd.title
                                            }
                                            Unit
                                        }
                                        if (taskCmd.reminderEpochMillis != null) {
                                            reminderPermissionHost.runProtectedOrContinue(createAction)
                                        } else {
                                            createAction()
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (saved) palette.forestInk.copy(alpha = 0.12f) else palette.paperInset,
                                border = BorderStroke(1.dp, if (saved) palette.forestInk else palette.hairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (saved) Icons.Filled.Check else Icons.Filled.Alarm,
                                        contentDescription = null,
                                        tint = palette.forestInk,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = taskCmd.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (saved) "Saved to Tasks & Reminders" else taskCmd.summaryLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.inkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
