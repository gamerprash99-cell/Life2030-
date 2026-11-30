package com.lifeos.app.ui.capture

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.core.ai.AudioTranscriber
import com.lifeos.app.core.ai.TranscriptionResult
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.media.LifeOSAudioRecorder
import com.lifeos.app.core.media.VoiceAudioPlayer
import com.lifeos.app.core.media.VoicePlaybackState
import com.lifeos.app.core.media.VoiceRecordingFailure
import com.lifeos.app.core.media.VoiceRecordingState
import com.lifeos.app.core.util.LifeOSPermissions
import com.lifeos.app.core.util.PermissionStatus
import com.lifeos.app.core.util.rememberPermissionState
import com.lifeos.app.data.db.entities.CaptureType
import com.lifeos.app.data.repository.CaptureRepository
import com.lifeos.app.ui.components.LifeOSAmbientBackground
import com.lifeos.app.ui.components.LifeOSAudioPlayer
import com.lifeos.app.ui.components.LifeOSBanner
import com.lifeos.app.ui.components.LifeOSDateHeader
import com.lifeos.app.ui.components.LifeOSEmptyState
import com.lifeos.app.ui.components.LifeOSIconBadge
import com.lifeos.app.ui.components.LifeOSIconButton
import com.lifeos.app.ui.components.LifeOSLiveWaveform
import com.lifeos.app.ui.components.LifeOSPill
import com.lifeos.app.ui.components.LifeOSPrimaryButton
import com.lifeos.app.ui.components.LifeOSRecordingControls
import com.lifeos.app.ui.components.LifeOSSecondaryButton
import com.lifeos.app.ui.components.LifeOSSurface
import com.lifeos.app.ui.components.LifeOSTextField
import com.lifeos.app.ui.theme.LifeOSRadius
import com.lifeos.app.ui.theme.LifeOSSpacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface TranscriptionUiState {
    data object Idle : TranscriptionUiState
    data object Loading : TranscriptionUiState
    data class Success(val text: String) : TranscriptionUiState
    data class Error(val message: String) : TranscriptionUiState
}

/**
 * What the recorder screen is showing beyond the transport itself: the title
 * being typed, live Gemini transcription state, whether the take is being
 * written to the database, and any refusal the user needs to see.
 */
data class AudioRecorderUiState(
    val title: String = "",
    val transcript: String = "",
    val transcription: TranscriptionUiState = TranscriptionUiState.Idle,
    val saving: Boolean = false,
    val savedCaptureId: String? = null,
    val error: String? = null
)

/**
 * The voice recorder & Gemini audio transcriber.
 *
 * Writes a real file with the platform recorder ([LifeOSAudioRecorder]),
 * transcribes it on request via [AudioTranscriber] (`gemini-3.5-transcribe`),
 * and on save persists one row in the `captures` table so both audio and
 * transcript appear on the Life timeline and in Global Search.
 */
class AudioRecorderViewModel(
    private val recorder: LifeOSAudioRecorder,
    private val captureRepository: CaptureRepository,
    private val player: VoiceAudioPlayer,
    private val transcriber: AudioTranscriber
) : ViewModel() {

    val recording: StateFlow<VoiceRecordingState> = recorder.state

    private val _ui = MutableStateFlow(AudioRecorderUiState())
    val ui: StateFlow<AudioRecorderUiState> = _ui.asStateFlow()

    val playback: StateFlow<VoicePlaybackState> = player.state

    fun dismissError() = _ui.update { it.copy(error = null) }

    fun start() {
        _ui.update {
            it.copy(
                error = null,
                transcript = "",
                transcription = TranscriptionUiState.Idle
            )
        }
        val state = recorder.start()
        if (state is VoiceRecordingState.Failed) report(state.reason)
    }

    fun pause() {
        if (recorder.state.value is VoiceRecordingState.Recording) recorder.pause()
    }

    fun resume() {
        if (recorder.state.value is VoiceRecordingState.Paused) recorder.resume()
    }

    fun stop() {
        val state = recorder.stop()
        if (state is VoiceRecordingState.Failed) report(state.reason)
    }

    /** Called by the screen's ticker while a take is live. */
    fun tick() = recorder.tick()

    fun onTitleChange(value: String) {
        _ui.update { it.copy(title = value) }
    }

    fun onTranscriptChange(value: String) {
        _ui.update { it.copy(transcript = value) }
    }

    /** Sends the finished microphone recording to Gemini (`gemini-3.5-transcribe`). */
    fun transcribeFinishedTake() {
        val finished = recording.value as? VoiceRecordingState.Finished ?: return
        if (_ui.value.transcription is TranscriptionUiState.Loading) return
        _ui.update { it.copy(transcription = TranscriptionUiState.Loading, error = null) }
        viewModelScope.launch {
            when (val result = transcriber.transcribe(finished.filePath, LifeOSAudioRecorder.MIME_TYPE)) {
                is TranscriptionResult.Success -> {
                    _ui.update { current ->
                        current.copy(
                            transcript = result.text,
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

    /**
     * Writes the finished clip (and its transcript, if generated) to the database.
     */
    fun save() {
        val finished = recording.value as? VoiceRecordingState.Finished ?: return
        if (_ui.value.saving || _ui.value.savedCaptureId != null) return
        _ui.update { it.copy(saving = true, error = null) }
        val customTitle = _ui.value.title.trim()
        val transcriptText = _ui.value.transcript.trim()
        val persistedText = when {
            customTitle.isNotBlank() && transcriptText.isNotBlank() -> "$customTitle\n\n$transcriptText"
            transcriptText.isNotBlank() -> transcriptText
            customTitle.isNotBlank() -> customTitle
            else -> DEFAULT_TITLE
        }
        val tags = buildList {
            add("voice")
            if (transcriptText.isNotBlank()) add("transcribed")
        }
        viewModelScope.launch {
            runCatching {
                captureRepository.create(
                    type = CaptureType.AUDIO,
                    text = persistedText,
                    filePath = finished.filePath,
                    mimeType = LifeOSAudioRecorder.MIME_TYPE,
                    durationMillis = finished.durationMillis,
                    tags = tags
                )
            }.onSuccess { id ->
                player.release()
                _ui.update { it.copy(saving = false, savedCaptureId = id) }
            }.onFailure {
                _ui.update {
                    it.copy(
                        saving = false,
                        error = "This recording couldn't be saved. Its file is still on the device — try again."
                    )
                }
            }
        }
    }

    /** Throws away the finished take and its file. */
    fun discard() {
        player.release()
        recorder.discardFinished()
        _ui.update {
            it.copy(
                title = "",
                transcript = "",
                transcription = TranscriptionUiState.Idle,
                error = null
            )
        }
    }

    /**
     * Abandons a live take. Used by Back and by the window losing focus, so an
     * interrupted recording never lingers as a half-open microphone session.
     */
    fun cancelTake() {
        recorder.cancel()
        _ui.update { it.copy(error = null) }
    }

    /** Plays back the take just recorded, through the app-wide transport. */
    fun togglePlayback() {
        val finished = recording.value as? VoiceRecordingState.Finished ?: return
        player.toggle(finished.filePath, finished.durationMillis)
    }

    fun seekTo(positionMillis: Long) = player.seekTo(positionMillis)

    /** Called by the ticker while playback is running so the bar advances. */
    fun tickPlayback() = player.tick()

    private fun report(reason: VoiceRecordingFailure) {
        val message = when (reason) {
            VoiceRecordingFailure.START_FAILED ->
                "Recording couldn't start. Another app may be using the microphone — close it and try again."
            VoiceRecordingFailure.STOP_FAILED ->
                "That recording couldn't be finished, so nothing was saved. Please record it again."
            VoiceRecordingFailure.TOO_SHORT ->
                "That was too short to keep. Hold on for at least a second next time."
            VoiceRecordingFailure.NO_MICROPHONE ->
                "This device doesn't have a microphone LifeOS can record from."
        }
        _ui.update { it.copy(error = message) }
    }

    override fun onCleared() {
        player.release()
        recorder.release()
        super.onCleared()
    }

    companion object {
        const val DEFAULT_TITLE = "Voice note"
    }
}

/**
 * The full-window voice recorder & Gemini audio transcriber:
 * record → pause/resume → stop → transcribe with Gemini → review & save.
 */
@Composable
fun AudioRecorderScreen(
    autoTranscribe: Boolean = false,
    onClose: () -> Unit,
    onSaved: (captureId: String) -> Unit
) {
    val locator = LocalServiceLocator.current
    val context = LocalContext.current
    val viewModel: AudioRecorderViewModel = viewModel(
        factory = LambdaViewModelFactory {
            AudioRecorderViewModel(
                recorder = LifeOSAudioRecorder(context.applicationContext),
                captureRepository = locator.captureRepository,
                player = locator.voiceAudioPlayer,
                transcriber = locator.audioTranscriber
            )
        }
    )

    val permission = rememberPermissionState(LifeOSPermissions.RECORD_AUDIO)
    val recording by viewModel.recording.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val ui by viewModel.ui.collectAsStateWithLifecycle()

    val isLive = recording is VoiceRecordingState.Recording || recording is VoiceRecordingState.Paused
    val finished = recording as? VoiceRecordingState.Finished

    LaunchedEffect(recording is VoiceRecordingState.Recording) {
        while (recording is VoiceRecordingState.Recording) {
            delay(TICK_MILLIS)
            viewModel.tick()
        }
    }

    LaunchedEffect(playback is VoicePlaybackState.Playing) {
        while (playback is VoicePlaybackState.Playing) {
            delay(TICK_MILLIS)
            viewModel.tickPlayback()
        }
    }

    // In Transcribe Audio mode, begin transcribing automatically the moment the user stops recording.
    LaunchedEffect(finished?.filePath, autoTranscribe) {
        if (autoTranscribe && finished != null && ui.transcription is TranscriptionUiState.Idle) {
            viewModel.transcribeFinishedTake()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (recording is VoiceRecordingState.Recording) viewModel.pause()
    }

    DisposableEffect(Unit) {
        onDispose { locator.voiceAudioPlayer.release() }
    }

    LaunchedEffect(ui.savedCaptureId) {
        ui.savedCaptureId?.let(onSaved)
    }

    BackHandler {
        when {
            isLive -> viewModel.cancelTake()
            finished != null -> viewModel.discard()
            else -> onClose()
        }
    }

    var pendingStart by remember { mutableStateOf(false) }
    LaunchedEffect(permission.isGranted) {
        if (permission.isGranted && pendingStart) {
            pendingStart = false
            viewModel.start()
        }
    }

    val micDenied = !permission.isGranted

    LifeOSAmbientBackground(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = LifeOSSpacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(LifeOSSpacing.lg)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = LifeOSSpacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                        Text(
                            if (autoTranscribe) "SPEECH TO TEXT · GEMINI" else "VOICE ARCHIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text(
                        if (autoTranscribe) "Transcribe Audio" else "Voice",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        if (autoTranscribe) {
                            "Speak into your microphone to capture and transcribe with Gemini."
                        } else {
                            "Record privately on this device, and transcribe anytime with Gemini."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LifeOSIconButton(
                    icon = Icons.Filled.Close,
                    contentDescription = "Close recorder",
                    onClick = onClose,
                    modifier = Modifier.testTag("audio_recorder_close_button")
                )
            }

            ui.error?.let { message ->
                LifeOSBanner(
                    icon = Icons.Filled.GraphicEq,
                    text = message,
                    action = "Dismiss",
                    onAction = viewModel::dismissError
                )
            }

            when {
                micDenied -> MicrophonePermissionPanel(permission.status, permission.request, permission.openSettings)

                finished != null -> FinishedTakePanel(
                    finished = finished,
                    title = ui.title,
                    onTitleChange = viewModel::onTitleChange,
                    transcript = ui.transcript,
                    onTranscriptChange = viewModel::onTranscriptChange,
                    transcription = ui.transcription,
                    onTranscribe = viewModel::transcribeFinishedTake,
                    playback = playback,
                    saving = ui.saving,
                    onTogglePlayback = viewModel::togglePlayback,
                    onSeek = viewModel::seekTo,
                    onSave = viewModel::save,
                    onRecordAgain = viewModel::discard
                )

                else -> RecordingPanel(
                    recording = recording,
                    autoTranscribe = autoTranscribe,
                    onStart = {
                        if (permission.isGranted) {
                            viewModel.start()
                        } else {
                            pendingStart = true
                            permission.request()
                        }
                    },
                    onPause = viewModel::pause,
                    onResume = viewModel::resume,
                    onStop = viewModel::stop
                )
            }

            Spacer(Modifier.height(LifeOSSpacing.xl))
        }
    }
}

/** Recording in progress (or waiting to be started). */
@Composable
private fun RecordingPanel(
    recording: VoiceRecordingState,
    autoTranscribe: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(LifeOSSpacing.lg)) {
        LifeOSLiveWaveform(
            levels = (recording as? VoiceRecordingState.Recording)?.waveform
                ?: (recording as? VoiceRecordingState.Paused)?.waveform
                ?: emptyList(),
            active = recording is VoiceRecordingState.Recording
        )
        LifeOSRecordingControls(
            state = recording,
            onStart = onStart,
            onPause = onPause,
            onResume = onResume,
            onStop = onStop
        )
        if (autoTranscribe) {
            LifeOSBanner(
                icon = Icons.Filled.AutoAwesome,
                text = "Tap record, speak naturally, then stop — Gemini will transcribe your recording automatically."
            )
        }
    }
}

/** Reviewing a finished take: play it back, transcribe with Gemini, edit title/transcript, and save. */
@Composable
private fun FinishedTakePanel(
    finished: VoiceRecordingState.Finished,
    title: String,
    onTitleChange: (String) -> Unit,
    transcript: String,
    onTranscriptChange: (String) -> Unit,
    transcription: TranscriptionUiState,
    onTranscribe: () -> Unit,
    playback: VoicePlaybackState,
    saving: Boolean,
    onTogglePlayback: () -> Unit,
    onSeek: (Long) -> Unit,
    onSave: () -> Unit,
    onRecordAgain: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800L)
            copied = false
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(LifeOSSpacing.lg)) {
        LifeOSDateHeader(
            label = "Recording finished",
            epochDay = com.lifeos.app.core.util.DateTimeUtils.today().toEpochDay(),
            entryCount = 1
        )
        LifeOSAudioPlayer(
            state = playback,
            onToggle = onTogglePlayback,
            onSeek = onSeek,
            title = "Preview",
            waveform = finished.waveform
        )

        // Gemini Audio Transcription Card
        LifeOSSurface(
            modifier = Modifier.fillMaxWidth(),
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
                            "Audio Transcript",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Powered by Gemini transcription",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (transcript.isNotBlank()) {
                        LifeOSIconButton(
                            icon = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                            contentDescription = "Copy transcript",
                            onClick = {
                                clipboard.setText(AnnotatedString(transcript))
                                copied = true
                            },
                            modifier = Modifier.testTag("voice_copy_transcript_button")
                        )
                    }
                }

                when (transcription) {
                    TranscriptionUiState.Idle -> {
                        LifeOSPrimaryButton(
                            text = "Transcribe with Gemini",
                            icon = Icons.Filled.AutoAwesome,
                            onClick = onTranscribe,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("voice_transcribe_button")
                        )
                    }

                    TranscriptionUiState.Loading -> {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "Transcribing your recording…",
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
                                transcription.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            LifeOSSecondaryButton(
                                text = "Retry transcription",
                                icon = Icons.Filled.Refresh,
                                onClick = onTranscribe,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("voice_retry_transcribe_button")
                            )
                        }
                    }

                    is TranscriptionUiState.Success -> {
                        LifeOSTextField(
                            value = transcript,
                            onValueChange = onTranscriptChange,
                            label = "Transcript",
                            placeholder = "Transcript will appear here",
                            singleLine = false,
                            modifier = Modifier.testTag("voice_transcript_input")
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LifeOSPill(
                                text = if (copied) "Copied to clipboard" else "Ready to save",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            LifeOSSecondaryButton(
                                text = "Re-transcribe",
                                icon = Icons.Filled.Refresh,
                                onClick = onTranscribe,
                                modifier = Modifier.testTag("voice_retranscribe_button")
                            )
                        }
                    }
                }
            }
        }

        LifeOSTextField(
            value = title,
            onValueChange = onTitleChange,
            label = "Title (optional)",
            placeholder = AudioRecorderViewModel.DEFAULT_TITLE,
            singleLine = true,
            modifier = Modifier.testTag("voice_title_input")
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(LifeOSSpacing.md)
        ) {
            LifeOSPrimaryButton(
                text = if (saving) "Saving…" else "Save to timeline",
                onClick = onSave,
                enabled = !saving,
                modifier = Modifier
                    .weight(1f)
                    .testTag("voice_save_button")
            )
            LifeOSSecondaryButton(
                text = "Record again",
                onClick = onRecordAgain,
                modifier = Modifier.testTag("voice_record_again_button")
            )
        }
        Text(
            "Saved on this device: ${formatFileSize(finished.sizeBytes)} · ${com.lifeos.app.core.media.formatAudioDuration(finished.durationMillis)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** The microphone refused: say what happened and offer the right next step. */
@Composable
private fun MicrophonePermissionPanel(
    status: PermissionStatus,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val permanentlyDenied = status == PermissionStatus.PERMANENTLY_DENIED
    LifeOSEmptyState(
        icon = Icons.Filled.GraphicEq,
        title = "Microphone access is off",
        body = if (permanentlyDenied) {
            "LifeOS can only record with the microphone permission. Android won't ask again, so turn it on in Settings."
        } else {
            "LifeOS uses your microphone to record voice notes and transcribe speech with Gemini."
        },
        actionLabel = if (permanentlyDenied) "Open Settings" else "Allow microphone",
        onAction = if (permanentlyDenied) onOpenSettings else onRequest
    )
}

/** `184 KB` / `1.2 MB` — the real size of the file on disk. */
internal fun formatFileSize(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    return when {
        safe < 1024 -> "$safe B"
        safe < 1024 * 1024 -> "${(safe / 1024)} KB"
        else -> String.format(java.util.Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
    }
}

private const val TICK_MILLIS = 100L
