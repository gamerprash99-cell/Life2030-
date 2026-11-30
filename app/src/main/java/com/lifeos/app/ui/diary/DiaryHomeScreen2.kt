package com.lifeos.app.ui.diary

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.R
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.media.DevicePhotoImporter
import com.lifeos.app.core.media.DiaryAudioPlayer
import com.lifeos.app.core.media.DiaryAudioRecorder
import com.lifeos.app.core.media.RecordingState
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.data.db.entities.DiaryEntity
import com.lifeos.app.domain.model.DiaryMoods
import com.lifeos.app.ui.components.LifeOSPrimaryButton
import com.lifeos.app.ui.components.LifeOSSecondaryButton
import com.lifeos.app.ui.theme.Diary2ActionViolet
import com.lifeos.app.ui.theme.Diary2Canvas
import com.lifeos.app.ui.theme.Diary2FabBottomOffset
import com.lifeos.app.ui.theme.Diary2FabSize
import com.lifeos.app.ui.theme.Diary2Hairline
import com.lifeos.app.ui.theme.Diary2InkSoft
import com.lifeos.app.ui.theme.Diary2InkViolet
import com.lifeos.app.ui.theme.Diary2Lavender
import com.lifeos.app.ui.theme.Diary2MinTouchTarget
import com.lifeos.app.ui.theme.Diary2PaperCard
import com.lifeos.app.ui.theme.Diary2ScreenPadding
import com.lifeos.app.ui.theme.Diary2SectionSpacing
import com.lifeos.app.ui.theme.DiaryHandwriting
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import com.lifeos.app.ui.theme.LifeOSRadius
import com.lifeos.app.ui.theme.LifeOSSpacing
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * LifeOS Diary Home — Redesigned Editorial Clothbound Journal.
 *
 * Wired end-to-end to the real [DiaryEditorViewModel] + [DiaryEditor] so
 * creating, editing, adding photos, voice notes, and location works seamlessly.
 */
@Composable
fun DiaryHomeScreen2(
    onBack: () -> Unit = {},
    onOpenEntry: (String) -> Unit = {},
    onOpenSearch: (() -> Unit)? = null,
    onOpenCalendar: (() -> Unit)? = null,
    onOpenInsights: (() -> Unit)? = null
) {
    val locator = LocalServiceLocator.current
    val viewModel: DiaryViewModel = viewModel(
        factory = LambdaViewModelFactory { DiaryViewModel(locator.diaryRepository) }
    )
    val memories by viewModel.memoriesForSelectedDay.collectAsStateWithLifecycle()
    val selectedDay by viewModel.selectedDay.collectAsStateWithLifecycle()
    val daysWithMemories by viewModel.daysWithMemories.collectAsStateWithLifecycle()
    val showEditor by viewModel.showEditor.collectAsStateWithLifecycle()
    val editingEntry by viewModel.editingEntry.collectAsStateWithLifecycle()
    val entryToDelete by viewModel.entryToDelete.collectAsStateWithLifecycle()
    val savedEntryId by viewModel.savedEntryId.collectAsStateWithLifecycle()
    val savedEntry by viewModel.savedEntry.collectAsStateWithLifecycle()

    val editorEntryId = editingEntry?.id
    val editorViewModel: DiaryEditorViewModel = viewModel(
        key = "diary-editor-v2-${editorEntryId ?: "new"}",
        factory = LambdaViewModelFactory {
            DiaryEditorViewModel(
                diaryRepository = locator.diaryRepository,
                weatherRepository = locator.weatherRepository,
                locationProvider = locator.deviceLocationProvider,
                recorder = DiaryAudioRecorder(locator.appContext),
                player = DiaryAudioPlayer(),
                photoImporter = DevicePhotoImporter(locator.appContext)
            )
        }
    )
    val editorState by editorViewModel.state.collectAsStateWithLifecycle()
    val editorTriggers = rememberDiaryEditorActionTriggers(editorViewModel)

    LaunchedEffect(showEditor, editorEntryId) {
        if (showEditor) editorViewModel.start(editorEntryId, defaultDay = selectedDay)
    }
    LaunchedEffect(editorState.saveCount) {
        if (editorState.saveCount > 0) viewModel.onEditorSaved(editorState.savedEntryId)
    }

    BackHandler(enabled = showEditor, onBack = { editorViewModel.cancelRecording(); viewModel.dismissEditor() })
    BackHandler(enabled = !showEditor && savedEntryId != null, onBack = viewModel::dismissSavedConfirmation)
    BackHandler(enabled = !showEditor && savedEntryId == null, onBack = onBack)

    if (showEditor) {
        DiaryEditor(
            editorViewModel = editorViewModel,
            dayEpochDay = editorState.dateEpochDay.takeIf { editorState.entryId != null } ?: (editingEntry?.dateEpochDay ?: selectedDay),
            editing = editingEntry,
            timeMinutes = editorState.timeMinutes,
            title = editorState.title,
            onTitleChange = editorViewModel::onTitleChange,
            content = editorState.content,
            onContentChange = editorViewModel::onContentChange,
            mood = editorState.mood,
            onMoodChange = editorViewModel::onMoodChange,
            onDateChange = editorViewModel::onDateChange,
            onTimeChange = editorViewModel::onTimeChange,
            canSave = editorState.canSave,
            onDismiss = { editorViewModel.cancelRecording(); viewModel.dismissEditor() },
            onSave = editorViewModel::save,
            onDelete = { editingEntry?.let(viewModel::requestDelete); editorViewModel.cancelRecording(); viewModel.dismissEditor() },
            attachments = { DiaryEditorAttachments(editorViewModel, editorTriggers) },
            editorActions = {
                DiaryEditorActionBar(
                    isRecording = editorState.recording is RecordingState.Recording,
                    onAddPhoto = editorTriggers.addPhoto,
                    onToggleVoiceNote = editorTriggers.toggleVoiceNote,
                    onAddLocation = editorTriggers.addLocation,
                    locationStatus = editorState.locationStatus
                )
            }
        )
    } else {
        Column(
            Modifier
                .fillMaxSize()
                .background(Diary2Canvas)
        ) {
            Diary2HomeHeader(
                selectedDay = selectedDay,
                daysWithMemories = daysWithMemories,
                onBack = onBack,
                onCreate = viewModel::startNewEntry,
                onSelectDay = viewModel::selectDay,
                onOpenSearch = onOpenSearch,
                onOpenCalendar = onOpenCalendar,
                onOpenInsights = onOpenInsights
            )

            if (memories.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    Diary2EmptyState(
                        dayLabel = DateTimeFormatter.ofPattern("d MMMM yyyy")
                            .withLocale(Locale.getDefault())
                            .format(LocalDate.ofEpochDay(selectedDay)),
                        onCreate = viewModel::startNewEntry,
                        modifier = Modifier.fillMaxSize()
                    )
                    Diary2Fab(
                        onClick = viewModel::startNewEntry,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(
                                end = Diary2ScreenPadding,
                                bottom = Diary2FabBottomOffset
                            )
                            .testTag("diary_new_entry_fab")
                    )
                }
            } else {
                Column(Modifier.weight(1f)) {
                    Diary2DaySummary(memories)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Diary2ScreenPadding, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Your moments",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Diary2InkViolet
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${memories.size} ${if (memories.size == 1) "entry" else "entries"}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = LifeOSMonoFamily),
                            color = Diary2InkSoft
                        )
                    }

                    Box(Modifier.weight(1f)) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = Diary2ScreenPadding,
                                end = Diary2ScreenPadding,
                                top = 8.dp,
                                bottom = LifeOSSpacing.diaryFabOccupiedBottom
                            )
                        ) {
                            itemsIndexed(memories, key = { _, entry -> entry.id }) { index, entry ->
                                Diary2EntryCard(
                                    entry = entry,
                                    isFirst = index == 0,
                                    isLast = index == memories.lastIndex,
                                    onOpen = { onOpenEntry(entry.id) },
                                    onEdit = { viewModel.startEdit(entry) },
                                    onDelete = { viewModel.requestDelete(entry) }
                                )
                            }
                        }
                        Diary2Fab(
                            onClick = viewModel::startNewEntry,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(
                                    end = Diary2ScreenPadding,
                                    bottom = Diary2FabBottomOffset
                                )
                                .testTag("diary_new_entry_fab")
                        )
                    }
                }
            }
        }

        savedEntry?.let { saved ->
            Diary2SaveConfirmationSheet(
                entry = saved,
                onViewMemory = {
                    val id = savedEntryId
                    viewModel.dismissSavedConfirmation()
                    if (id != null) onOpenEntry(id)
                },
                onAddAnother = viewModel::startNewEntry,
                onDismiss = viewModel::dismissSavedConfirmation
            )
        }
    }

    entryToDelete?.let { entry ->
        Diary2DeleteDialog(
            dayEpochDay = entry.dateEpochDay,
            timeMinutes = entry.timeMinutes,
            onConfirm = { viewModel.deleteEntry(entry.id) },
            onDismiss = viewModel::dismissDelete
        )
    }
}

@Composable
private fun Diary2HomeHeader(
    selectedDay: Long,
    daysWithMemories: Set<Long>,
    onBack: () -> Unit,
    onCreate: () -> Unit,
    onSelectDay: (Long) -> Unit,
    onOpenSearch: (() -> Unit)?,
    onOpenCalendar: (() -> Unit)?,
    onOpenInsights: (() -> Unit)?
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Diary2ScreenPadding, vertical = Diary2SectionSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Diary2BackButton(onClick = onBack)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = "Journal",
                style = MaterialTheme.typography.headlineMedium,
                color = Diary2InkViolet
            )
            Text(
                text = DateTimeFormatter.ofPattern("EEEE, d MMMM")
                    .withLocale(Locale.getDefault())
                    .format(LocalDate.ofEpochDay(selectedDay)),
                style = MaterialTheme.typography.bodySmall,
                color = Diary2InkSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            onOpenSearch?.let {
                Diary2IconButton48(onClick = it, description = "Search diary") {
                    Icon(Icons.Filled.Search, contentDescription = "Search diary", tint = Diary2InkViolet, modifier = Modifier.size(20.dp))
                }
            }
            onOpenCalendar?.let {
                Diary2IconButton48(onClick = it, description = "Diary calendar") {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = "Diary calendar", tint = Diary2InkViolet, modifier = Modifier.size(20.dp))
                }
            }
            onOpenInsights?.let {
                Diary2IconButton48(onClick = it, description = "Diary insights") {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = "Diary insights", tint = Diary2ActionViolet, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun Diary2DaySummary(memories: List<DiaryEntity>) {
    val wordCount = memories.sumOf {
        it.content.trim().let { text -> if (text.isBlank()) 0 else text.split(Regex("\\s+")).size }
    }
    val moodKeys = memories.mapNotNull { it.mood?.takeIf(String::isNotBlank) }.distinct()
    val mood = moodKeys.singleOrNull()?.let { DiaryMoods.fromStored(it) }
    val moodLabel = when {
        mood != null -> "${mood.emoji} ${mood.label}"
        moodKeys.isNotEmpty() -> "Mixed"
        else -> "Quiet"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Diary2ScreenPadding, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Diary2SummaryChip(
            value = memories.size.toString(),
            label = if (memories.size == 1) "Entry" else "Entries",
            modifier = Modifier.weight(1f)
        )
        Diary2SummaryChip(
            value = wordCount.toString(),
            label = "Words",
            modifier = Modifier.weight(1f)
        )
        Diary2SummaryChip(
            value = moodLabel,
            label = "Mood",
            compact = true,
            modifier = Modifier.weight(1.35f)
        )
    }
}

@Composable
private fun Diary2SummaryChip(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Column(
        modifier
            .clip(RoundedCornerShape(LifeOSRadius.medium))
            .background(Diary2PaperCard)
            .border(1.dp, Diary2Hairline, RoundedCornerShape(LifeOSRadius.medium))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge.copy(fontFamily = LifeOSMonoFamily),
            color = Diary2InkViolet,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = Diary2InkSoft,
            maxLines = 1
        )
    }
}

@Composable
private fun Diary2EntryCard(
    entry: DiaryEntity,
    isFirst: Boolean,
    isLast: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val mood = entry.mood?.takeIf(String::isNotBlank)?.let { DiaryMoods.fromStored(it) }
    val hasAttachments = entry.attachmentsJson.isNotBlank() && entry.attachmentsJson != "[]"
    val isFavorite = entry.isFavorite

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                top = if (isFirst) 0.dp else 14.dp,
                bottom = if (isLast) 14.dp else 0.dp
            )
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .shadow(4.dp, RoundedCornerShape(LifeOSRadius.large), ambientColor = Color(0x1814211C))
                .clip(RoundedCornerShape(LifeOSRadius.large))
                .background(Diary2PaperCard)
                .border(1.dp, Diary2Hairline, RoundedCornerShape(LifeOSRadius.large))
                .clickable(role = Role.Button, onClick = onOpen)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (mood != null) {
                        Box(
                            Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Diary2Lavender),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(mood.emoji, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        entry.title?.takeIf { it.isNotBlank() }?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = DiaryHandwriting),
                                fontWeight = FontWeight.Bold,
                                color = Diary2InkViolet,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = DateTimeUtils.formatMinutes(entry.timeMinutes),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                            color = Diary2InkSoft
                        )
                    }
                    if (isFavorite) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = "Favorite",
                            tint = Diary2ActionViolet,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (hasAttachments) {
                        Icon(
                            Icons.Filled.AddAPhoto,
                            contentDescription = "Has attachments",
                            tint = Diary2InkSoft,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (entry.content.isNotBlank()) {
                    Text(
                        text = entry.content.take(180),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Diary2InkViolet.copy(alpha = 0.86f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = DateTimeUtils.formatFullDate(DateTimeUtils.epochDayToLocalDate(entry.dateEpochDay)),
                        style = MaterialTheme.typography.labelSmall,
                        color = Diary2InkSoft
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Diary2IconButton48(onClick = onEdit, description = "Edit entry") {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit entry", tint = Diary2InkViolet, modifier = Modifier.size(18.dp))
                        }
                        Diary2IconButton48(onClick = onDelete, description = "Delete entry") {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete entry", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Diary2EmptyState(
    dayLabel: String,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .padding(horizontal = 28.dp)
            .padding(bottom = LifeOSSpacing.diaryFabOccupiedBottom),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier
                .fillMaxWidth(0.82f)
                .aspectRatio(4f / 3f)
                .shadow(10.dp, RoundedCornerShape(LifeOSRadius.xlarge), ambientColor = Color(0x1E14211C))
                .clip(RoundedCornerShape(LifeOSRadius.xlarge))
                .border(1.dp, Diary2Hairline, RoundedCornerShape(LifeOSRadius.xlarge))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_diary_empty),
                contentDescription = "Open journal notebook illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = "A fresh page awaits",
            style = MaterialTheme.typography.headlineMedium,
            color = Diary2InkViolet,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Capture a reflection, a photo, or a voice memo for $dayLabel.",
            style = MaterialTheme.typography.bodyMedium,
            color = Diary2InkSoft,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        LifeOSPrimaryButton(
            text = "Write first entry",
            icon = Icons.Filled.Edit,
            onClick = onCreate,
            modifier = Modifier.testTag("diary_empty_write_button")
        )
    }
}

@Composable
private fun Diary2Fab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FloatingActionButton(
        onClick = onClick,
        containerColor = Diary2ActionViolet,
        contentColor = Color.White,
        shape = CircleShape,
        modifier = modifier.size(Diary2FabSize)
    ) {
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "Write a new entry",
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
fun Diary2SaveConfirmationSheet(
    entry: DiaryEntity,
    onViewMemory: () -> Unit,
    onAddAnother: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x550E1613))
            .clickable(onClick = onDismiss)
            .padding(Diary2ScreenPadding),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(LifeOSRadius.xlarge))
                .background(Diary2PaperCard)
                .border(1.dp, Diary2Hairline, RoundedCornerShape(LifeOSRadius.xlarge))
                .clickable(onClick = {})
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Diary2InkViolet),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Memory preserved",
                style = MaterialTheme.typography.headlineSmall,
                color = Diary2InkViolet
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Added privately to ${DateTimeUtils.formatFullDate(DateTimeUtils.epochDayToLocalDate(entry.dateEpochDay))}.",
                style = MaterialTheme.typography.bodyMedium,
                color = Diary2InkSoft,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(22.dp))
            LifeOSPrimaryButton(
                text = "Read entry",
                onClick = onViewMemory,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            LifeOSSecondaryButton(
                text = "Add another entry",
                onClick = onAddAnother,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun Diary2DeleteDialog(
    dayEpochDay: Long,
    timeMinutes: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val date = DateTimeUtils.epochDayToLocalDate(dayEpochDay)
    val time = DateTimeUtils.formatMinutes(timeMinutes)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete this entry?", style = MaterialTheme.typography.titleMedium) },
        text = {
            Text(
                text = "The entry from $date at $time will be removed from your journal.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun Diary2CanvasHome(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = Diary2Canvas
    ) {
        content()
    }
}

@Composable
fun Diary2BackButton(onClick: () -> Unit) {
    Box(
        Modifier
            .size(Diary2MinTouchTarget)
            .clip(CircleShape)
            .background(Diary2Lavender)
            .clickable(onClick = onClick)
            .testTag("diary_back_button"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = Diary2InkViolet,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun Diary2IconButton48(
    onClick: () -> Unit,
    description: String,
    content: @Composable () -> Unit
) {
    Box(
        Modifier
            .size(Diary2MinTouchTarget)
            .clip(CircleShape)
            .background(Diary2Lavender.copy(alpha = 0.72f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
