package com.lifeos.app.ui.applock

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.util.AppLockType
import com.lifeos.app.core.util.PinAttemptResult
import com.lifeos.app.core.util.SettingsStore
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import com.lifeos.app.ui.theme.LocalLifeOSSemanticColors
import kotlinx.coroutines.launch

private enum class VaultSetupStep {
    OVERVIEW,
    VERIFY_CURRENT_FOR_CHANGE,
    VERIFY_CURRENT_FOR_DISABLE,
    ENTER_NEW_PIN,
    CONFIRM_NEW_PIN,
    RECOVERY_QUESTION
}

private val PRESET_RECOVERY_QUESTIONS = listOf(
    "What was the name of your first school?",
    "Which city were you born in?",
    "What is your favorite childhood book?",
    "What was your first pet's name?"
)

/**
 * Brand-new App Lock control center & 3-step PIN setup wizard accessed from Profile & Settings.
 * Verifies the existing PIN before allowing PIN changes or disabling lock.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaultSetupScreen(
    onBack: () -> Unit,
    onLockNow: () -> Unit = {}
) {
    val locator = LocalServiceLocator.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val semantic = LocalLifeOSSemanticColors.current

    val lockType by locator.settingsStore.appLockType.collectAsState(initial = AppLockType.NONE)
    val autoLockEnabled by locator.settingsStore.autoLockEnabled.collectAsState(initial = true)
    val isActive = lockType == AppLockType.PIN

    var step by remember { mutableStateOf(VaultSetupStep.OVERVIEW) }
    var currentPinInput by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var question by remember { mutableStateOf(PRESET_RECOVERY_QUESTIONS.first()) }
    var answer by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    var isBusy by remember { mutableStateOf(false) }

    fun resetWizard() {
        currentPinInput = ""
        firstPin = ""
        confirmPin = ""
        answer = ""
        errorText = null
        step = VaultSetupStep.OVERVIEW
    }

    fun handleBack() {
        errorText = null
        when (step) {
            VaultSetupStep.OVERVIEW -> onBack()
            VaultSetupStep.VERIFY_CURRENT_FOR_CHANGE,
            VaultSetupStep.VERIFY_CURRENT_FOR_DISABLE,
            VaultSetupStep.ENTER_NEW_PIN -> resetWizard()
            VaultSetupStep.CONFIRM_NEW_PIN -> {
                confirmPin = ""
                firstPin = ""
                step = VaultSetupStep.ENTER_NEW_PIN
            }
            VaultSetupStep.RECOVERY_QUESTION -> {
                confirmPin = ""
                step = VaultSetupStep.CONFIRM_NEW_PIN
            }
        }
    }

    BackHandler(onBack = ::handleBack)

    fun verifyCurrentPin(candidate: String, nextAction: VaultSetupStep) {
        if (isBusy) return
        scope.launch {
            isBusy = true
            when (val result = locator.settingsStore.attemptPinUnlock(candidate)) {
                PinAttemptResult.Success -> {
                    currentPinInput = ""
                    errorText = null
                    if (nextAction == VaultSetupStep.VERIFY_CURRENT_FOR_DISABLE) {
                        locator.settingsStore.disableAppLock()
                        step = VaultSetupStep.OVERVIEW
                    } else {
                        step = VaultSetupStep.ENTER_NEW_PIN
                    }
                }
                is PinAttemptResult.Incorrect -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    currentPinInput = ""
                    shakeTrigger += 1
                    errorText = "Wrong PIN · ${result.attemptsRemaining} tries left"
                }
                is PinAttemptResult.LockedOut -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    currentPinInput = ""
                    shakeTrigger += 1
                    errorText = "Paused for ${formatLockoutCountdown(result.remainingMillis)}"
                }
            }
            isBusy = false
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("vault_setup_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Minimal top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = ::handleBack,
                    modifier = Modifier.testTag("vault_setup_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "App Lock",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (isActive) "4-digit PIN active" else "On-device privacy lock",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    (fadeIn() + slideInHorizontally { it / 6 }) togetherWith
                        (fadeOut() + slideOutHorizontally { -it / 6 })
                },
                label = "vaultSetupSteps",
                modifier = Modifier.weight(1f)
            ) { currentStep ->
                when (currentStep) {
                    VaultSetupStep.OVERVIEW -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Hero status card
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    VaultLockCrest(isUnlocked = false, isError = false)
                                    Text(
                                        text = if (isActive) "Vault protection is active" else "Protect your private notes",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = if (isActive) {
                                            "LifeOS locks with your salted 4-digit PIN and escalating brute-force protection."
                                        } else {
                                            "Lock your journal, habits, tasks, and expenses behind a local 4-digit PIN with a personal recovery question."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )

                                    Spacer(Modifier.height(4.dp))

                                    if (!isActive) {
                                        Button(
                                            onClick = { step = VaultSetupStep.ENTER_NEW_PIN },
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(52.dp)
                                                .testTag("vault_enable_button")
                                        ) {
                                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.size(8.dp))
                                            Text("Set up 4-digit PIN")
                                        }
                                    } else {
                                        Button(
                                            onClick = onLockNow,
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(52.dp)
                                                .testTag("vault_lock_now_button")
                                        ) {
                                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.size(8.dp))
                                            Text("Lock LifeOS now")
                                        }
                                    }
                                }
                            }

                            if (isActive) {
                                // Auto-lock toggle
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Shield,
                                            contentDescription = null,
                                            tint = semantic.success
                                        )
                                        Column(Modifier.weight(1f)) {
                                            Text("Auto-lock in background", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "Re-locks 30 seconds after you leave LifeOS",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = autoLockEnabled,
                                            onCheckedChange = { enabled ->
                                                scope.launch { locator.settingsStore.setAutoLockEnabled(enabled) }
                                            },
                                            modifier = Modifier.testTag("vault_autolock_switch")
                                        )
                                    }
                                }

                                // Change PIN & Disable Lock controls
                                OutlinedButton(
                                    onClick = {
                                        currentPinInput = ""
                                        errorText = null
                                        step = VaultSetupStep.VERIFY_CURRENT_FOR_CHANGE
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("vault_change_pin_button")
                                ) {
                                    Icon(Icons.Filled.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(8.dp))
                                    Text("Change 4-digit PIN")
                                }

                                OutlinedButton(
                                    onClick = {
                                        currentPinInput = ""
                                        errorText = null
                                        step = VaultSetupStep.VERIFY_CURRENT_FOR_DISABLE
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("vault_disable_button")
                                ) {
                                    Icon(Icons.Outlined.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(8.dp))
                                    Text("Turn off App Lock")
                                }
                            }
                        }
                    }

                    VaultSetupStep.VERIFY_CURRENT_FOR_CHANGE,
                    VaultSetupStep.VERIFY_CURRENT_FOR_DISABLE -> {
                        PinEntryStage(
                            eyebrow = "VERIFY IDENTITY",
                            title = if (currentStep == VaultSetupStep.VERIFY_CURRENT_FOR_DISABLE) {
                                "Enter current PIN to turn off lock"
                            } else {
                                "Enter your current PIN"
                            },
                            stepIndex = null,
                            filledCount = currentPinInput.length,
                            errorText = errorText,
                            shakeTrigger = shakeTrigger,
                            enabled = !isBusy,
                            onDigit = { digit ->
                                if (currentPinInput.length < SettingsStore.PIN_LENGTH) {
                                    errorText = null
                                    val next = currentPinInput + digit
                                    currentPinInput = next
                                    if (next.length == SettingsStore.PIN_LENGTH) {
                                        verifyCurrentPin(next, currentStep)
                                    }
                                }
                            },
                            onBackspace = {
                                currentPinInput = currentPinInput.dropLast(1)
                                errorText = null
                            },
                            onClear = {
                                currentPinInput = ""
                                errorText = null
                            }
                        )
                    }

                    VaultSetupStep.ENTER_NEW_PIN -> {
                        PinEntryStage(
                            eyebrow = "STEP 1 OF 3",
                            title = "Choose a 4-digit PIN",
                            stepIndex = 0,
                            filledCount = firstPin.length,
                            errorText = errorText,
                            shakeTrigger = shakeTrigger,
                            enabled = true,
                            onDigit = { digit ->
                                if (firstPin.length < SettingsStore.PIN_LENGTH) {
                                    errorText = null
                                    val next = firstPin + digit
                                    firstPin = next
                                    if (next.length == SettingsStore.PIN_LENGTH) {
                                        confirmPin = ""
                                        step = VaultSetupStep.CONFIRM_NEW_PIN
                                    }
                                }
                            },
                            onBackspace = { firstPin = firstPin.dropLast(1) },
                            onClear = { firstPin = "" }
                        )
                    }

                    VaultSetupStep.CONFIRM_NEW_PIN -> {
                        PinEntryStage(
                            eyebrow = "STEP 2 OF 3",
                            title = "Confirm your 4-digit PIN",
                            stepIndex = 1,
                            filledCount = confirmPin.length,
                            errorText = errorText,
                            shakeTrigger = shakeTrigger,
                            enabled = true,
                            onDigit = { digit ->
                                if (confirmPin.length < SettingsStore.PIN_LENGTH) {
                                    errorText = null
                                    val next = confirmPin + digit
                                    confirmPin = next
                                    if (next.length == SettingsStore.PIN_LENGTH) {
                                        if (next == firstPin) {
                                            step = VaultSetupStep.RECOVERY_QUESTION
                                        } else {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            confirmPin = ""
                                            shakeTrigger += 1
                                            errorText = "PINs didn't match. Try again."
                                        }
                                    }
                                }
                            },
                            onBackspace = { confirmPin = confirmPin.dropLast(1) },
                            onClear = { confirmPin = "" }
                        )
                    }

                    VaultSetupStep.RECOVERY_QUESTION -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            StepIndicatorRow(activeIndex = 2, total = 3)

                            Text(
                                text = "STEP 3 OF 3",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = LifeOSMonoFamily,
                                    letterSpacing = 1.4.sp
                                ),
                                color = MaterialTheme.colorScheme.secondary
                            )

                            Text(
                                text = "Set a recovery question",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Stored as a salted hash on this device so you can recover access if you ever forget your PIN.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PRESET_RECOVERY_QUESTIONS.forEach { preset ->
                                    val selected = question == preset
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { question = preset }
                                    ) {
                                        Text(
                                            text = preset,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = question,
                                onValueChange = { if (it.length <= 100) question = it },
                                label = { Text("Recovery question") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vault_recovery_question_input")
                            )

                            OutlinedTextField(
                                value = answer,
                                onValueChange = {
                                    if (it.length <= 80) {
                                        answer = it
                                        errorText = null
                                    }
                                },
                                label = { Text("Your private answer") },
                                supportingText = { Text("Case-insensitive · minimum 2 characters") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vault_recovery_answer_input")
                            )

                            if (errorText != null) {
                                Text(
                                    text = errorText.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            Spacer(Modifier.height(4.dp))

                            Button(
                                onClick = {
                                    val cleanQ = question.trim()
                                    val cleanA = answer.trim()
                                    if (cleanQ.length < 4 || cleanA.length < 2) {
                                        errorText = "Enter both a question and an answer (2+ characters)."
                                        return@Button
                                    }
                                    scope.launch {
                                        isBusy = true
                                        locator.settingsStore.enablePinLock(
                                            pin = firstPin,
                                            recoveryQuestion = cleanQ,
                                            recoveryAnswer = cleanA
                                        )
                                        isBusy = false
                                        resetWizard()
                                        onBack()
                                    }
                                },
                                enabled = !isBusy && question.trim().length >= 4 && answer.trim().length >= 2,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("vault_save_pin_button")
                            ) {
                                Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text(if (isBusy) "Securing…" else "Save & activate App Lock")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinEntryStage(
    eyebrow: String,
    title: String,
    stepIndex: Int?,
    filledCount: Int,
    errorText: String?,
    shakeTrigger: Int,
    enabled: Boolean,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (stepIndex != null) {
                StepIndicatorRow(activeIndex = stepIndex, total = 3)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = LifeOSMonoFamily,
                    letterSpacing = 1.5.sp
                ),
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            VaultPinDots(
                filledCount = filledCount,
                shakeTrigger = shakeTrigger,
                isError = errorText != null
            )
            Box(
                modifier = Modifier.height(24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (errorText != null) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        VaultKeypad(
            enabled = enabled,
            canBackspace = filledCount > 0,
            onDigit = onDigit,
            onBackspace = onBackspace,
            onClear = onClear
        )

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun StepIndicatorRow(activeIndex: Int, total: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(total) { idx ->
            val active = idx <= activeIndex
            Box(
                modifier = Modifier
                    .height(6.dp)
                    .size(width = if (idx == activeIndex) 26.dp else 10.dp, height = 6.dp)
                    .clip(CircleShape)
                    .background(
                        if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
                    )
            )
        }
    }
}
