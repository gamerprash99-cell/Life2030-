package com.lifeos.app.ui.applock

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.util.PinAttemptResult
import com.lifeos.app.core.util.RecoveryAttemptResult
import com.lifeos.app.core.util.SettingsStore
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Brand-new full-screen App Lock gate built from scratch.
 * Fail-closed, PBKDF2-backed via [SettingsStore], with escalating lockout countdown
 * and secure recovery question reset.
 */
@Composable
fun VaultUnlockScreen(
    onUnlocked: () -> Unit
) {
    val locator = LocalServiceLocator.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val recoveryQuestion by locator.settingsStore.recoveryQuestion.collectAsState(initial = null)

    var pin by remember { mutableStateOf("") }
    var isVerifying by remember { mutableStateOf(false) }
    var isUnlocked by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    var lockoutRemainingMs by remember { mutableLongStateOf(0L) }

    var recoveryMode by remember { mutableStateOf(false) }
    var recoveryAnswer by remember { mutableStateOf("") }
    var recoveryError by remember { mutableStateOf<String?>(null) }
    var recoveryLockoutMs by remember { mutableLongStateOf(0L) }

    // Live 1-second countdown ticker for PIN lockout
    LaunchedEffect(lockoutRemainingMs) {
        if (lockoutRemainingMs > 0L) {
            delay(1_000L)
            lockoutRemainingMs = (lockoutRemainingMs - 1_000L).coerceAtLeast(0L)
            if (lockoutRemainingMs == 0L) errorMessage = null
        }
    }

    // Live 1-second countdown ticker for Recovery lockout
    LaunchedEffect(recoveryLockoutMs) {
        if (recoveryLockoutMs > 0L) {
            delay(1_000L)
            recoveryLockoutMs = (recoveryLockoutMs - 1_000L).coerceAtLeast(0L)
            if (recoveryLockoutMs == 0L) recoveryError = null
        }
    }

    fun submitPin(candidate: String) {
        if (isVerifying || lockoutRemainingMs > 0L || isUnlocked) return
        scope.launch {
            isVerifying = true
            when (val result = locator.settingsStore.attemptPinUnlock(candidate)) {
                PinAttemptResult.Success -> {
                    isUnlocked = true
                    errorMessage = null
                    delay(220L)
                    pin = ""
                    onUnlocked()
                }
                is PinAttemptResult.Incorrect -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    pin = ""
                    shakeTrigger += 1
                    errorMessage = if (result.attemptsRemaining > 0) {
                        "Incorrect PIN · ${result.attemptsRemaining} ${if (result.attemptsRemaining == 1) "try" else "tries"} left"
                    } else {
                        "Incorrect PIN"
                    }
                }
                is PinAttemptResult.LockedOut -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    pin = ""
                    shakeTrigger += 1
                    lockoutRemainingMs = result.remainingMillis
                    errorMessage = "Too many attempts. Try again in ${formatLockoutCountdown(result.remainingMillis)}."
                }
            }
            isVerifying = false
        }
    }

    fun submitRecovery() {
        val cleaned = recoveryAnswer.trim()
        if (cleaned.isEmpty() || isVerifying || recoveryLockoutMs > 0L) return
        scope.launch {
            isVerifying = true
            when (val result = locator.settingsStore.attemptRecoveryAnswer(cleaned)) {
                RecoveryAttemptResult.Success -> {
                    recoveryAnswer = ""
                    recoveryError = null
                    // Safely disables the forgotten PIN lock after verifying the salted recovery hash
                    locator.settingsStore.disableAppLock()
                    onUnlocked()
                }
                is RecoveryAttemptResult.Incorrect -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    recoveryAnswer = ""
                    recoveryError = if (result.attemptsRemaining > 0) {
                        "That didn't match · ${result.attemptsRemaining} ${if (result.attemptsRemaining == 1) "try" else "tries"} left"
                    } else {
                        "Recovery answer did not match"
                    }
                }
                is RecoveryAttemptResult.LockedOut -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    recoveryAnswer = ""
                    recoveryLockoutMs = result.remainingMillis
                    recoveryError = "Recovery paused for ${formatLockoutCountdown(result.remainingMillis)}."
                }
            }
            isVerifying = false
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("vault_unlock_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = recoveryMode,
                transitionSpec = {
                    (fadeIn() + slideInVertically { it / 8 }) togetherWith
                        (fadeOut() + slideOutVertically { -it / 8 })
                },
                label = "vaultModeSwitch"
            ) { inRecovery ->
                if (!inRecovery) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 380.dp)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Spacer(Modifier.height(12.dp))

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            VaultLockCrest(
                                isUnlocked = isUnlocked,
                                isError = errorMessage != null && lockoutRemainingMs == 0L,
                                isLockedOut = lockoutRemainingMs > 0L
                            )

                            Text(
                                text = "PRIVATE SANCTUARY",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = LifeOSMonoFamily,
                                    letterSpacing = 1.6.sp
                                ),
                                color = MaterialTheme.colorScheme.secondary
                            )

                            Text(
                                text = if (isUnlocked) "Welcome back" else "Enter your PIN",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(6.dp))

                            VaultPinDots(
                                filledCount = pin.length,
                                shakeTrigger = shakeTrigger,
                                isError = errorMessage != null,
                                isSuccess = isUnlocked
                            )

                            Box(
                                modifier = Modifier
                                    .height(26.dp)
                                    .padding(top = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val statusLine = when {
                                    lockoutRemainingMs > 0L ->
                                        "Paused for ${formatLockoutCountdown(lockoutRemainingMs)}"
                                    errorMessage != null -> errorMessage
                                    isVerifying -> "Checking…"
                                    else -> null
                                }
                                if (statusLine != null) {
                                    Text(
                                        text = statusLine,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (errorMessage != null || lockoutRemainingMs > 0L) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.testTag("vault_unlock_status")
                                    )
                                }
                            }
                        }

                        VaultKeypad(
                            enabled = !isVerifying && lockoutRemainingMs == 0L && !isUnlocked,
                            canBackspace = pin.isNotEmpty(),
                            onDigit = { digit ->
                                if (pin.length < SettingsStore.PIN_LENGTH) {
                                    errorMessage = null
                                    val next = pin + digit
                                    pin = next
                                    if (next.length == SettingsStore.PIN_LENGTH) {
                                        submitPin(next)
                                    }
                                }
                            },
                            onBackspace = {
                                if (pin.isNotEmpty()) {
                                    pin = pin.dropLast(1)
                                    errorMessage = null
                                }
                            },
                            onClear = {
                                pin = ""
                                errorMessage = null
                            }
                        )

                        if (!recoveryQuestion.isNullOrBlank()) {
                            TextButton(
                                onClick = {
                                    pin = ""
                                    errorMessage = null
                                    recoveryMode = true
                                },
                                modifier = Modifier.testTag("vault_forgot_pin_button")
                            ) {
                                Text(
                                    text = "Forgot PIN?",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else {
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 380.dp)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        VaultLockCrest(isError = recoveryError != null, isLockedOut = recoveryLockoutMs > 0L)

                        Text(
                            text = "RECOVER ACCESS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = LifeOSMonoFamily,
                                letterSpacing = 1.6.sp
                            ),
                            color = MaterialTheme.colorScheme.secondary
                        )

                        Text(
                            text = "Answer your recovery question",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = recoveryQuestion.orEmpty(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(16.dp)
                            )
                        }

                        OutlinedTextField(
                            value = recoveryAnswer,
                            onValueChange = {
                                if (it.length <= 80) {
                                    recoveryAnswer = it
                                    recoveryError = null
                                }
                            },
                            label = { Text("Your answer") },
                            singleLine = true,
                            enabled = !isVerifying && recoveryLockoutMs == 0L,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { submitRecovery() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_recovery_input")
                        )

                        if (recoveryError != null || recoveryLockoutMs > 0L) {
                            Text(
                                text = if (recoveryLockoutMs > 0L) {
                                    "Recovery paused for ${formatLockoutCountdown(recoveryLockoutMs)}"
                                } else {
                                    recoveryError.orEmpty()
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                        }

                        Button(
                            onClick = { submitRecovery() },
                            enabled = recoveryAnswer.trim().isNotEmpty() && !isVerifying && recoveryLockoutMs == 0L,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("vault_recovery_submit")
                        ) {
                            Text(
                                text = if (isVerifying) "Verifying…" else "Unlock & reset PIN",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }

                        TextButton(
                            onClick = {
                                recoveryAnswer = ""
                                recoveryError = null
                                recoveryMode = false
                            },
                            modifier = Modifier.testTag("vault_back_to_pin")
                        ) {
                            Text("Back to PIN keypad")
                        }
                    }
                }
            }
        }
    }
}
