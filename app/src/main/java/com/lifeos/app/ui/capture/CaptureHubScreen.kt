package com.lifeos.app.ui.capture

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.domain.model.DiaryMood
import com.lifeos.app.domain.model.DiaryMoods
import com.lifeos.app.ui.components.GroupedActionRow
import com.lifeos.app.ui.components.GroupedCard
import com.lifeos.app.ui.components.GroupedInsetDivider
import com.lifeos.app.ui.components.GroupedSectionHeader
import com.lifeos.app.ui.components.LifeOSAmbientBackground
import com.lifeos.app.ui.components.LifeOSBanner
import com.lifeos.app.ui.components.LifeOSIconButton
import com.lifeos.app.ui.components.LifeOSPrimaryButton
import com.lifeos.app.ui.components.LifeOSSecondaryButton
import com.lifeos.app.ui.theme.LifeOSRadius
import com.lifeos.app.ui.theme.LifeOSSpacing
import com.lifeos.app.ui.theme.LocalLifeOSSemanticColors

@Composable
fun CaptureHubScreen(
    onClose: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenTranscribe: () -> Unit = onOpenAudio
) {
    val locator = LocalServiceLocator.current
    val viewModel: CaptureViewModel = viewModel(
        factory = LambdaViewModelFactory {
            CaptureViewModel(locator.captureRepository, locator.deviceLocationProvider)
        }
    )
    val state by viewModel.state.collectAsState()

    var quickThought by rememberSaveable { mutableStateOf("") }
    var showMoodPicker by rememberSaveable { mutableStateOf(false) }
    val thoughtFocus = remember { FocusRequester() }
    val semantic = LocalLifeOSSemanticColors.current

    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.any { it }) viewModel.saveLocation()
    }

    LifeOSAmbientBackground {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LifeOSSpacing.screenPadding, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Capture",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        "Save a moment directly to your timeline",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LifeOSIconButton(
                    icon = Icons.Filled.Close,
                    contentDescription = "Close capture",
                    onClick = onClose,
                    size = 44.dp,
                    modifier = Modifier.testTag("capture_close_button")
                )
            }

            AnimatedVisibility(state.confirmation != null, enter = fadeIn(), exit = fadeOut()) {
                SuccessPanel(
                    message = state.confirmation.orEmpty(),
                    onDone = { viewModel.dismissConfirmation(); onClose() },
                    onAgain = { viewModel.dismissConfirmation() }
                )
            }

            LazyColumn(
                Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = LifeOSSpacing.screenPadding,
                    end = LifeOSSpacing.screenPadding,
                    top = 4.dp,
                    bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    state.error?.let {
                        LifeOSBanner(
                            icon = Icons.Filled.LocationOn,
                            text = it,
                            action = "Dismiss",
                            onAction = viewModel::dismissError
                        )
                        Spacer(Modifier.height(LifeOSSpacing.sm))
                    }
                }

                // Voice & Gemini Audio Transcription
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        GroupedSectionHeader("Voice & AI")
                        GroupedCard {
                            GroupedActionRow(
                                title = "Transcribe Audio",
                                subtitle = "Speak into your microphone and transcribe with Gemini",
                                icon = Icons.Filled.Mic,
                                iconTint = MaterialTheme.colorScheme.primary,
                                badge = "Gemini",
                                badgeTint = MaterialTheme.colorScheme.primary,
                                onClick = onOpenTranscribe,
                                modifier = Modifier.testTag("capture_transcribe_tile")
                            )
                            GroupedInsetDivider()
                            GroupedActionRow(
                                title = "Voice Memo",
                                subtitle = "Record a private audio note to your timeline",
                                icon = Icons.Filled.GraphicEq,
                                iconTint = semantic.success,
                                onClick = onOpenAudio,
                                modifier = Modifier.testTag("capture_voice_tile")
                            )
                        }
                    }
                }

                // Media & Check-ins
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        GroupedSectionHeader("Moments")
                        GroupedCard {
                            GroupedActionRow(
                                title = "Photo",
                                subtitle = "Snap a quick photo to your timeline",
                                icon = Icons.Filled.CameraAlt,
                                iconTint = MaterialTheme.colorScheme.primary,
                                onClick = onOpenCamera,
                                modifier = Modifier.testTag("capture_photo_tile")
                            )
                            GroupedInsetDivider()
                            GroupedActionRow(
                                title = "Video",
                                subtitle = "Record a short clip",
                                icon = Icons.Filled.Videocam,
                                iconTint = MaterialTheme.colorScheme.secondary,
                                onClick = onOpenCamera,
                                modifier = Modifier.testTag("capture_video_tile")
                            )
                            GroupedInsetDivider()
                            GroupedActionRow(
                                title = "Mood Check-In",
                                subtitle = "Log how you're feeling right now",
                                icon = Icons.Filled.Mood,
                                iconTint = semantic.gold,
                                onClick = { showMoodPicker = !showMoodPicker },
                                modifier = Modifier.testTag("capture_mood_tile")
                            )
                            GroupedInsetDivider()
                            GroupedActionRow(
                                title = "Location Pin",
                                subtitle = "Save your current place on the timeline",
                                icon = Icons.Filled.LocationOn,
                                iconTint = semantic.info,
                                onClick = {
                                    if (viewModel.hasLocationPermission()) viewModel.saveLocation()
                                    else locationPermission.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_COARSE_LOCATION,
                                            Manifest.permission.ACCESS_FINE_LOCATION
                                        )
                                    )
                                },
                                modifier = Modifier.testTag("capture_location_tile")
                            )
                            GroupedInsetDivider()
                            GroupedActionRow(
                                title = "Quick Thought",
                                subtitle = "Jot a short note below",
                                icon = Icons.Filled.Lightbulb,
                                iconTint = MaterialTheme.colorScheme.tertiary,
                                onClick = { thoughtFocus.requestFocus() },
                                modifier = Modifier.testTag("capture_thought_tile")
                            )
                        }
                    }
                }

                if (showMoodPicker) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            GroupedSectionHeader("How are you feeling?")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(DiaryMoods.OPTIONS) { mood ->
                                    MoodChip(mood) { viewModel.saveMood(mood, null) }
                                }
                            }
                        }
                    }
                }

                // Quick Thought Composer
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        GroupedSectionHeader("Quick Thought")
                        GroupedCard {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(Modifier.weight(1f)) {
                                    if (quickThought.isEmpty()) {
                                        Text(
                                            "Write a fleeting thought…",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    BasicTextField(
                                        value = quickThought,
                                        onValueChange = { quickThought = it },
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        maxLines = 3,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(thoughtFocus)
                                            .testTag("capture_thought_input")
                                    )
                                }
                                Surface(
                                    onClick = {
                                        if (quickThought.isNotBlank()) {
                                            viewModel.saveThought(quickThought)
                                            quickThought = ""
                                        }
                                    },
                                    enabled = quickThought.isNotBlank(),
                                    shape = CircleShape,
                                    color = if (quickThought.isBlank()) {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("capture_thought_send")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Send,
                                            contentDescription = "Save thought",
                                            tint = if (quickThought.isBlank()) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.onPrimary
                                            },
                                            modifier = Modifier.size(18.dp)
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

@Composable
private fun MoodChip(mood: DiaryMood, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(LifeOSRadius.pill),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(mood.emoji, style = MaterialTheme.typography.titleMedium)
            Text(mood.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun SuccessPanel(message: String, onDone: () -> Unit, onAgain: () -> Unit) {
    GroupedCard(
        modifier = Modifier.padding(horizontal = LifeOSSpacing.screenPadding, vertical = 6.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = LocalLifeOSSemanticColors.current.success,
                modifier = Modifier.size(34.dp)
            )
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LifeOSSecondaryButton("Done", onDone, modifier = Modifier.weight(1f))
                LifeOSPrimaryButton("Capture again", onAgain, modifier = Modifier.weight(1f))
            }
        }
    }
}
