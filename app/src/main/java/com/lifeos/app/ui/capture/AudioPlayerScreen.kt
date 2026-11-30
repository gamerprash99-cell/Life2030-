package com.lifeos.app.ui.capture

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.core.ai.AudioTranscriber
import com.lifeos.app.core.ai.TranscriptionResult
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.media.VoiceAudioPlayer
import com.lifeos.app.core.media.VoicePlaybackState
import com.lifeos.app.core.media.formatAudioDuration
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.data.db.entities.CaptureEntity
import com.lifeos.app.data.repository.CaptureRepository
import com.lifeos.app.ui.components.LifeOSAudioPlayer
import com.lifeos.app.ui.components.LifeOSEmptyState
import com.lifeos.app.ui.components.LifeOSIconBadge
import com.lifeos.app.ui.components.LifeOSIconButton
import com.lifeos.app.ui.components.LifeOSLoadingState
import com.lifeos.app.ui.components.LifeOSPrimaryButton
import com.lifeos.app.ui.components.LifeOSSecondaryButton
import com.lifeos.app.ui.components.LifeOSSurface
import com.lifeos.app.ui.theme.LifeOSRadius
import com.lifeos.app.ui.theme.LifeOSSpacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class AudioPlayerUiState(
    val loading: Boolean = true,
    val capture: CaptureEntity? = null,
    val transcription: TranscriptionUiState = TranscriptionUiState.Idle,
    val deleted: Boolean = false
)

/**
 * The voice capture player, with on-demand Gemini audio transcription.
 */
class AudioPlayerViewModel(
    private val captureRepository: CaptureRepository,
    private val player: VoiceAudioPlayer,
    private val transcriber: AudioTranscriber,
    private val captureId: String
) : ViewModel() {

    private val _ui = MutableStateFlow(AudioPlayerUiState())
    val ui: StateFlow<AudioPlayerUiState> = _ui.asStateFlow()

    val playback: StateFlow<VoicePlaybackState> = player.state

    init {
        viewModelScope.launch {
            val capture = runCatching { captureRepository.getById(captureId) }.getOrNull()
            _ui.update { it.copy(loading = false, capture = capture) }
        }
    }

    fun togglePlayback() {
        val capture = _ui.value.capture ?: return
        val path = capture.filePath ?: return
        player.toggle(path, capture.durationMillis ?: 0L)
    }

    fun seekTo(positionMillis: Long) = player.seekTo(positionMillis)

    /** Called by the screen's ticker while a clip is playing. */
    fun tickPlayback() = player.tick()

    fun transcribe() {
        val capture = _ui.value.capture ?: return
        val path = capture.filePath ?: return
        if (_ui.value.transcription is TranscriptionUiState.Loading) return
        _ui.update { it.copy(transcription = TranscriptionUiState.Loading) }
        viewModelScope.launch {
            when (val result = transcriber.transcribe(path, capture.mimeType ?: "audio/mp4")) {
                is TranscriptionResult.Success -> {
                    runCatching { captureRepository.updateText(capture.id, result.text) }
                    val refreshed = runCatching { captureRepository.getById(capture.id) }.getOrNull()
                        ?: capture.copy(text = result.text)
                    _ui.update {
                        it.copy(
                            capture = refreshed,
                            transcription = TranscriptionUiState.Success(result.text)
                        )
                    }
                }
                is TranscriptionResult.Error -> {
                    _ui.update { it.copy(transcription = TranscriptionUiState.Error(result.message)) }
                }
            }
        }
    }

    fun delete() {
        viewModelScope.launch {
            player.release()
            captureRepository.delete(captureId)
            _ui.update { it.copy(deleted = true) }
        }
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}

/**
 * The full-window player for one saved voice capture: playback, Gemini transcript,
 * and file metadata.
 */
@Composable
fun AudioPlayerScreen(captureId: String, onBack: () -> Unit) {
    val locator = LocalServiceLocator.current
    val viewModel: AudioPlayerViewModel = viewModel(
        factory = LambdaViewModelFactory {
            AudioPlayerViewModel(
                captureRepository = locator.captureRepository,
                player = locator.voiceAudioPlayer,
                transcriber = locator.audioTranscriber,
                captureId = captureId
            )
        }
    )
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current

    var confirmDelete by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800L)
            copied = false
        }
    }

    LaunchedEffect(playback is VoicePlaybackState.Playing) {
        while (playback is VoicePlaybackState.Playing) {
            delay(PLAYBACK_TICK_MILLIS)
            viewModel.tickPlayback()
        }
    }

    DisposableEffect(Unit) {
        onDispose { locator.voiceAudioPlayer.release() }
    }

    LaunchedEffect(ui.deleted) {
        if (ui.deleted) onBack()
    }

    BackHandler(onBack = onBack)

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this recording?") },
            text = { Text("The clip and its place in your timeline are removed from this device. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.delete()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep") } }
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(LifeOSSpacing.lg)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(
                    start = LifeOSSpacing.screenPadding,
                    end = LifeOSSpacing.screenPadding,
                    top = LifeOSSpacing.md
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LifeOSIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                onClick = onBack
            )
            Column(Modifier.weight(1f).padding(start = LifeOSSpacing.md)) {
                Text(
                    "Voice note",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    "Stored on this device",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            ui.capture?.let {
                LifeOSIconButton(
                    icon = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete recording",
                    onClick = { confirmDelete = true }
                )
            }
        }

        when {
            ui.loading -> LifeOSLoadingState(label = "Opening your recording…")

            ui.capture == null -> LifeOSEmptyState(
                icon = Icons.Filled.GraphicEq,
                title = "This recording is gone",
                body = "It was deleted, so there is nothing left to play. Your other memories are untouched."
            )

            else -> {
                val capture = ui.capture!!
                val displayTranscript = (ui.transcription as? TranscriptionUiState.Success)?.text
                    ?: capture.text?.takeIf { it.isNotBlank() && it != AudioRecorderViewModel.DEFAULT_TITLE }

                LifeOSAudioPlayer(
                    state = playback,
                    onToggle = viewModel::togglePlayback,
                    onSeek = viewModel::seekTo,
                    title = capture.text?.lineSequence()?.firstOrNull()?.take(48) ?: "Voice note",
                    modifier = Modifier.padding(horizontal = LifeOSSpacing.screenPadding)
                )

                LifeOSSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LifeOSSpacing.screenPadding),
                    tint = MaterialTheme.colorScheme.primary
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(LifeOSSpacing.md)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LifeOSIconBadge(
                                icon = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                size = 40.dp
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Transcript",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Powered by Gemini transcription",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!displayTranscript.isNullOrBlank()) {
                                LifeOSIconButton(
                                    icon = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                    contentDescription = "Copy transcript",
                                    onClick = {
                                        clipboard.setText(AnnotatedString(displayTranscript))
                                        copied = true
                                    },
                                    modifier = Modifier.testTag("audio_player_copy_transcript_button")
                                )
                            }
                        }

                        if (!displayTranscript.isNullOrBlank()) {
                            Text(
                                displayTranscript,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        when (val state = ui.transcription) {
                            TranscriptionUiState.Loading -> {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.5.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        "Transcribing recording…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            is TranscriptionUiState.Error -> {
                                val errShape = RoundedCornerShape(LifeOSRadius.medium)
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(errShape)
                                        .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f))
                                        .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f), errShape)
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        state.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    LifeOSSecondaryButton(
                                        text = "Retry transcription",
                                        icon = Icons.Filled.Refresh,
                                        onClick = viewModel::transcribe,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            else -> {
                                if (displayTranscript.isNullOrBlank()) {
                                    LifeOSPrimaryButton(
                                        text = "Transcribe with Gemini",
                                        icon = Icons.Filled.AutoAwesome,
                                        onClick = viewModel::transcribe,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("audio_player_transcribe_button")
                                    )
                                } else {
                                    LifeOSSecondaryButton(
                                        text = "Re-transcribe audio",
                                        icon = Icons.Filled.Refresh,
                                        onClick = viewModel::transcribe,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("audio_player_transcribe_button")
                                    )
                                }
                            }
                        }
                    }
                }

                VoiceMetaCard(
                    capture = capture,
                    modifier = Modifier.padding(horizontal = LifeOSSpacing.screenPadding)
                )
                Spacer(Modifier.height(LifeOSSpacing.xl))
            }
        }
    }
}

/** What is actually stored for this clip: date, length, size, file type. */
@Composable
private fun VoiceMetaCard(capture: CaptureEntity, modifier: Modifier = Modifier) {
    val path = capture.filePath
    val sizeBytes = remember(path) {
        path?.let { runCatching { File(it).length() }.getOrDefault(0L) } ?: 0L
    }
    val fileExists = remember(path) { path != null && runCatching { File(path).exists() }.getOrDefault(false) }

    LifeOSSurface(modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(LifeOSSpacing.sm)) {
            MetaRow(
                "Recorded",
                DateTimeUtils.formatFullDate(DateTimeUtils.epochDayToLocalDate(DateTimeUtils.epochDayOf(capture.createdAt))) +
                    " · " + DateTimeUtils.formatMinutes(DateTimeUtils.minutesOfDay(capture.createdAt))
            )
            MetaRow(
                "Length",
                capture.durationMillis?.takeIf { it > 0 }?.let { formatAudioDuration(it) } ?: "Unknown"
            )
            MetaRow("File", capture.mimeType ?: "audio/mp4")
            if (sizeBytes > 0) MetaRow("Size", formatFileSize(sizeBytes))
            if (!fileExists) {
                Text(
                    "The audio file is no longer on this device, so this entry can be read but not played.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun MetaRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private const val PLAYBACK_TICK_MILLIS = 120L

/** Padding used by screens that host the player directly. */
internal val voiceScreenPadding = PaddingValues(LifeOSSpacing.screenPadding)
