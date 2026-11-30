package com.lifeos.app.ui.capture

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.domain.model.DiaryMood
import com.lifeos.app.domain.model.DiaryMoods
import com.lifeos.app.ui.components.LifeOSAmbientBackground
import com.lifeos.app.ui.components.LifeOSBanner
import com.lifeos.app.ui.components.LifeOSIconBadge
import com.lifeos.app.ui.components.LifeOSIconButton
import com.lifeos.app.ui.components.LifeOSPrimaryButton
import com.lifeos.app.ui.components.LifeOSSecondaryButton
import com.lifeos.app.ui.components.liquidGlass
import com.lifeos.app.ui.components.prismBrush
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
                    .padding(horizontal = LifeOSSpacing.screenPadding, vertical = LifeOSSpacing.md),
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
                            "INSTANT ARCHIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text("Capture", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        "Save a moment directly to your timeline",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LifeOSIconButton(
                    icon = Icons.Filled.Close,
                    contentDescription = "Close capture",
                    onClick = onClose,
                    size = 48.dp,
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
                    top = LifeOSSpacing.sm,
                    bottom = LifeOSSpacing.xxl
                ),
                verticalArrangement = Arrangement.spacedBy(LifeOSSpacing.md)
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
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(LifeOSRadius.xlarge))
                            .liquidGlass(
                                shape = RoundedCornerShape(LifeOSRadius.xlarge),
                                tint = MaterialTheme.colorScheme.primary,
                                interactive = true
                            )
                            .clickable(onClick = onOpenTranscribe)
                            .padding(18.dp)
                            .testTag("capture_transcribe_tile"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(LifeOSRadius.medium))
                                .background(prismBrush()),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Mic,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "Transcribe Audio",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                "Speak into your microphone and transcribe with Gemini",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LifeOSSpacing.md)) {
                        CaptureTile(Icons.Filled.CameraAlt, "Photo", "Snap a moment", MaterialTheme.colorScheme.primary, onOpenCamera, Modifier.weight(1f).testTag("capture_photo_tile"))
                        CaptureTile(Icons.Filled.Videocam, "Video", "Record a clip", MaterialTheme.colorScheme.secondary, onOpenCamera, Modifier.weight(1f).testTag("capture_video_tile"))
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LifeOSSpacing.md)) {
                        CaptureTile(
                            Icons.Filled.GraphicEq,
                            "Voice",
                            "Memo & transcript",
                            LocalLifeOSSemanticColors.current.success,
                            onOpenAudio,
                            Modifier.weight(1f).testTag("capture_voice_tile")
                        )
                        CaptureTile(
                            Icons.Filled.Mood,
                            "Mood",
                            "Check in",
                            LocalLifeOSSemanticColors.current.gold,
                            { showMoodPicker = !showMoodPicker },
                            Modifier.weight(1f).testTag("capture_mood_tile")
                        )
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LifeOSSpacing.md)) {
                        CaptureTile(
                            Icons.Filled.Lightbulb,
                            "Thought",
                            "Jot it down",
                            MaterialTheme.colorScheme.secondary,
                            { thoughtFocus.requestFocus() },
                            Modifier.weight(1f).testTag("capture_thought_tile")
                        )
                        CaptureTile(
                            Icons.Filled.LocationOn,
                            "Location",
                            "Pin place",
                            LocalLifeOSSemanticColors.current.info,
                            {
                                if (viewModel.hasLocationPermission()) viewModel.saveLocation()
                                else locationPermission.launch(
                                    arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
                                )
                            },
                            Modifier.weight(1f).testTag("capture_location_tile")
                        )
                    }
                }
                if (showMoodPicker) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(LifeOSSpacing.sm)) {
                            Text("How are you feeling right now?", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(LifeOSSpacing.sm)) {
                                items(DiaryMoods.OPTIONS) { mood ->
                                    MoodChip(mood) { viewModel.saveMood(mood, null) }
                                }
                            }
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(4.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(LifeOSSpacing.sm)) {
                        Text("QUICK THOUGHT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .liquidGlass(shape = RoundedCornerShape(LifeOSRadius.xlarge), tint = MaterialTheme.colorScheme.primary)
                                .padding(horizontal = LifeOSSpacing.lg, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(LifeOSSpacing.md)
                        ) {
                            Box(Modifier.weight(1f)) {
                                if (quickThought.isEmpty()) {
                                    Text("Write a fleeting thought…", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                BasicTextField(
                                    value = quickThought,
                                    onValueChange = { quickThought = it },
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    maxLines = 3,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(thoughtFocus)
                                        .testTag("capture_thought_input")
                                )
                            }
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (quickThought.isBlank()) SolidColor(MaterialTheme.colorScheme.surfaceVariant)
                                        else prismBrush()
                                    )
                                    .clickable(enabled = quickThought.isNotBlank()) {
                                        viewModel.saveThought(quickThought)
                                        quickThought = ""
                                    }
                                    .testTag("capture_thought_send"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Save thought",
                                    tint = if (quickThought.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CaptureTile(
    icon: ImageVector,
    title: String,
    caption: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .clip(RoundedCornerShape(LifeOSRadius.xlarge))
            .liquidGlass(shape = RoundedCornerShape(LifeOSRadius.xlarge), tint = accent, interactive = true)
            .clickable(onClick = onClick)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LifeOSIconBadge(icon = icon, contentDescription = null, tint = accent, size = 48.dp)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MoodChip(mood: DiaryMood, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(LifeOSRadius.pill))
            .liquidGlass(shape = RoundedCornerShape(LifeOSRadius.pill), tint = MaterialTheme.colorScheme.primary, interactive = true)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(mood.emoji, style = MaterialTheme.typography.titleMedium)
        Text(mood.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun SuccessPanel(message: String, onDone: () -> Unit, onAgain: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = LifeOSSpacing.screenPadding, vertical = 6.dp)
            .liquidGlass(shape = RoundedCornerShape(LifeOSRadius.xlarge), tint = LocalLifeOSSemanticColors.current.success)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = LocalLifeOSSemanticColors.current.success, modifier = Modifier.size(36.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LifeOSSecondaryButton("Done", onDone, modifier = Modifier.weight(1f))
            LifeOSPrimaryButton("Capture again", onAgain, modifier = Modifier.weight(1f))
        }
    }
}
