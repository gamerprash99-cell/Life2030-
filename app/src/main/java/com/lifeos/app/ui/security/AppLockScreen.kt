package com.lifeos.app.ui.security

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.util.AppLockType
import com.lifeos.app.core.util.PinAttemptResult
import com.lifeos.app.core.util.RecoveryAttemptResult
import com.lifeos.app.core.util.SettingsStore
import com.lifeos.app.ui.components.LifeOSAmbientBackground
import com.lifeos.app.ui.components.LifeOSIconBadge
import com.lifeos.app.ui.components.LifeOSPrimaryButton
import com.lifeos.app.ui.theme.LifeOSRadius
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private enum class RecoveryStep { NONE, ANSWER_QUESTION, NEW_PIN, NEW_PIN_CONFIRM }

@Composable
fun AppLockScreen(lockType: AppLockType, onUnlocked: () -> Unit) {
    val locator = LocalServiceLocator.current
    val scope = rememberCoroutineScope()

    var pinInput by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var recoveryStep by remember { mutableStateOf(RecoveryStep.NONE) }
    var recoveryAnswerInput by remember { mutableStateOf("") }
    var recoveryQuestionText by remember { mutableStateOf<String?>(null) }
    var newPin by remember { mutableStateOf("") }
    var newPinConfirm by remember { mutableStateOf("") }

    fun submitPin() {
        scope.launch {
            when (val result = locator.settingsStore.attemptPinUnlock(pinInput)) {
                PinAttemptResult.Success -> {
                    error = null
                    onUnlocked()
                }
                is PinAttemptResult.Incorrect -> {
                    error = if (result.attemptsRemaining <= 0) "Incorrect PIN."
                    else "Incorrect PIN. ${result.attemptsRemaining} attempt(s) left."
                    pinInput = ""
                }
                is PinAttemptResult.LockedOut -> {
                    val seconds = (result.remainingMillis / 1000L).coerceAtLeast(1)
                    error = "Too many attempts. Try again in $seconds second(s)."
                    pinInput = ""
                }
            }
        }
    }

    LifeOSAmbientBackground(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 400.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 28.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LifeOSIconBadge(
                    icon = Icons.Filled.Lock,
                    contentDescription = "Locked",
                    tint = MaterialTheme.colorScheme.primary,
                    size = 64.dp
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    "LifeOS is locked",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Text(
                    "Enter your 4-digit LifeOS PIN to continue.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp)
                )

                error?.let { msg ->
                    val errShape = RoundedCornerShape(LifeOSRadius.medium)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                            .clip(errShape)
                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f))
                            .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f), errShape)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                when (recoveryStep) {
                    RecoveryStep.ANSWER_QUESTION -> {
                        Text(
                            recoveryQuestionText ?: "",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 20.dp)
                        )
                        OutlinedTextField(
                            value = recoveryAnswerInput,
                            onValueChange = { recoveryAnswerInput = it },
                            label = { Text("Your answer") },
                            shape = RoundedCornerShape(LifeOSRadius.medium),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                                .testTag("applock_recovery_answer_input")
                        )
                        LifeOSPrimaryButton(
                            text = "Verify",
                            onClick = {
                                scope.launch {
                                    when (val result = locator.settingsStore.attemptRecoveryAnswer(recoveryAnswerInput)) {
                                        RecoveryAttemptResult.Success -> {
                                            error = null
                                            newPin = ""
                                            recoveryStep = RecoveryStep.NEW_PIN
                                        }
                                        is RecoveryAttemptResult.Incorrect -> {
                                            error = if (result.attemptsRemaining <= 0) "That doesn't match."
                                            else "That doesn't match. ${result.attemptsRemaining} attempt(s) left."
                                            recoveryAnswerInput = ""
                                        }
                                        is RecoveryAttemptResult.LockedOut -> {
                                            val seconds = (result.remainingMillis / 1000L).coerceAtLeast(1)
                                            error = "Too many attempts. Try again in $seconds second(s)."
                                            recoveryAnswerInput = ""
                                        }
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp)
                                .testTag("applock_recovery_verify_button")
                        )
                        TextButton(
                            onClick = { recoveryStep = RecoveryStep.NONE; error = null },
                            modifier = Modifier.padding(top = 4.dp)
                        ) { Text("Cancel") }
                    }

                    RecoveryStep.NEW_PIN -> {
                        Text(
                            "Choose a new 4-digit PIN",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 18.dp)
                        )
                        PinDots(newPin.length, Modifier.padding(top = 14.dp))
                        PinKeypad(
                            onDigit = { digit -> if (newPin.length < SettingsStore.PIN_LENGTH) { newPin += digit; error = null } },
                            onBackspace = { newPin = newPin.dropLast(1) },
                            modifier = Modifier.padding(top = 20.dp)
                        )
                        LaunchedEffect(newPin) {
                            if (newPin.length == SettingsStore.PIN_LENGTH) {
                                newPinConfirm = ""
                                recoveryStep = RecoveryStep.NEW_PIN_CONFIRM
                            }
                        }
                    }

                    RecoveryStep.NEW_PIN_CONFIRM -> {
                        Text(
                            "Confirm your new PIN",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 18.dp)
                        )
                        PinDots(newPinConfirm.length, Modifier.padding(top = 14.dp))
                        PinKeypad(
                            onDigit = { digit -> if (newPinConfirm.length < SettingsStore.PIN_LENGTH) { newPinConfirm += digit; error = null } },
                            onBackspace = { newPinConfirm = newPinConfirm.dropLast(1) },
                            modifier = Modifier.padding(top = 20.dp)
                        )
                        LaunchedEffect(newPinConfirm) {
                            if (newPinConfirm.length == SettingsStore.PIN_LENGTH) {
                                if (newPinConfirm != newPin) {
                                    error = "PINs don't match. Try again."
                                    newPinConfirm = ""
                                } else {
                                    scope.launch {
                                        locator.settingsStore.enablePinLock(
                                            newPin,
                                            recoveryQuestionText.orEmpty(),
                                            recoveryAnswerInput
                                        )
                                        onUnlocked()
                                    }
                                }
                            }
                        }
                    }

                    RecoveryStep.NONE -> {
                        PinDots(pinInput.length, Modifier.padding(top = 26.dp), isError = error != null)
                        PinKeypad(
                            onDigit = { digit -> if (pinInput.length < SettingsStore.PIN_LENGTH) { pinInput += digit; error = null } },
                            onBackspace = { pinInput = pinInput.dropLast(1) },
                            modifier = Modifier.padding(top = 28.dp)
                        )
                        LaunchedEffect(pinInput) {
                            if (pinInput.length == SettingsStore.PIN_LENGTH) submitPin()
                        }
                        Spacer(Modifier.height(12.dp))
                        TextButton(
                            onClick = {
                                scope.launch {
                                    val question = locator.settingsStore.recoveryQuestion.first()
                                    if (question.isNullOrBlank()) error = "No recovery question was set up for this PIN."
                                    else {
                                        recoveryQuestionText = question
                                        recoveryAnswerInput = ""
                                        error = null
                                        recoveryStep = RecoveryStep.ANSWER_QUESTION
                                    }
                                }
                            },
                            modifier = Modifier.testTag("applock_forgot_pin_button")
                        ) {
                            Text(
                                "Forgot PIN?",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
