package com.lifeos.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lifeos.app.core.ai.configureAppCheck
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.shortcuts.AppShortcut
import com.lifeos.app.core.util.AppLockType
import com.lifeos.app.core.util.StartupTrace
import com.lifeos.app.ui.components.LifeOSAmbientBackground
import com.lifeos.app.ui.components.enableLifeOSEdgeToEdge
import com.lifeos.app.ui.navigation.LifeOSNavHost
import com.lifeos.app.ui.onboarding.OnboardingScreen
import com.lifeos.app.ui.applock.VaultUnlockScreen
import com.lifeos.app.ui.security.DataKeyErrorScreen
import com.lifeos.app.ui.theme.LifeOSTheme
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** Grace period before auto-lock engages after the app leaves the foreground. */
private const val AUTO_LOCK_GRACE_MILLIS = 30_000L

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {
    private val pendingShortcut = MutableStateFlow<AppShortcut?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI,
        // ViewModels, or Firebase operations execute.
        configureAppCheck(this, intent)

        AppShortcut.fromIntent(intent)?.let { shortcut ->
            pendingShortcut.value = shortcut
        }

        enableEdgeToEdge()

        val app = application as LifeOSApplication

        splashScreen.setKeepOnScreenCondition { app.databaseState.value == DatabaseInit.Initializing }

        StartupTrace.section("lifeos:MainActivity.setContent") {
            setContent {
                val initState by app.databaseState.collectAsState(initial = DatabaseInit.Initializing)
                val activeShortcut by pendingShortcut.collectAsStateWithLifecycle()
                val locator = app.serviceLocator
                val error = (initState as? DatabaseInit.Error)?.cause ?: app.initializationError
                val context = LocalContext.current

                when {
                    locator == null || error != null -> DataKeyErrorScreen(
                        technicalDetail = error?.message,
                        onRetry = { app.retryInitialization() },
                        onExit = { (context as? ComponentActivity)?.finish() }
                    )

                    else -> {
                        val serviceLocator = locator
                        val darkTheme by serviceLocator.settingsStore.darkThemeEnabled.collectAsState(initial = false)
                        val paletteKey by serviceLocator.settingsStore.appThemePalette.collectAsState(initial = "slate_cobalt")
                        val activePalette = com.lifeos.app.ui.theme.AppThemePalette.fromKey(paletteKey)

                        SideEffect { enableLifeOSEdgeToEdge(darkTheme) }

                        LifeOSTheme(darkTheme = darkTheme, palette = activePalette) {
                            CompositionLocalProvider(LocalServiceLocator provides serviceLocator) {
                                LifeOSAmbientBackground {
                                    if (initState == DatabaseInit.Ready) {
                                        OnboardingGate {
                                            AppLockGate { isAppLockActive, onLockNow ->
                                                LifeOSNavHost(
                                                    pendingShortcut = activeShortcut,
                                                    onConsumeShortcut = { pendingShortcut.value = null },
                                                    isAppLockActive = isAppLockActive,
                                                    onLockNow = onLockNow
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
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        AppShortcut.fromIntent(intent)?.let { shortcut ->
            pendingShortcut.value = shortcut
        }
    }
}

/** Shows the one-time onboarding flow before anything else, gated by SettingsStore.onboardingComplete. */
@Composable
private fun OnboardingGate(content: @Composable () -> Unit) {
    val locator = LocalServiceLocator.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val context = LocalContext.current
    val onboardingComplete by locator.settingsStore.onboardingComplete.collectAsState(initial = false)
    var restoreStatus by remember { mutableStateOf<String?>(null) }

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                restoreStatus = "Validating backup…"
                runCatching {
                    val temp = File(context.cacheDir, "lifeos-onboarding-restore.json")
                    context.contentResolver.openInputStream(uri)?.use { input -> temp.outputStream().use(input::copyTo) }
                        ?: error("Unable to read selected file")
                    locator.backupRepository.importFromFile(temp)
                    temp.delete()
                }.onSuccess {
                    restoreStatus = "Backup restored. Welcome back to LifeOS."
                    locator.settingsStore.setOnboardingComplete(true)
                }.onFailure {
                    restoreStatus = "Restore failed: ${it.message ?: "Invalid LifeOS backup"}"
                }
            }
        }
    }

    if (onboardingComplete) {
        content()
    } else {
        OnboardingScreen(
            onFinish = { scope.launch { locator.settingsStore.setOnboardingComplete(true) } },
            onRestoreBackup = { restoreLauncher.launch(arrayOf("application/json")) },
            restoreStatus = restoreStatus
        )
    }
}

/**
 * Gates the whole app behind App Lock when [AppLockType] != NONE.
 *
 * Auto-lock (Section 6): when auto-lock is enabled and the app has been in the
 * background for longer than [AUTO_LOCK_GRACE_MILLIS], the next foreground
 * visit requires the PIN again. The short grace period prevents an external
 * file picker or permission dialog from locking the user out mid-flow.
 */
@Composable
private fun AppLockGate(
    content: @Composable (isAppLockActive: Boolean, onLockNow: () -> Unit) -> Unit
) {
    val locator = LocalServiceLocator.current
    // Fail-closed: the initial null means "lock state not yet known", so the
    // first frame renders the opaque gate instead of an unlocked preview. Only
    // a resolved value of NONE (or a completed unlock) may show content.
    val lockType by locator.settingsStore.appLockType.collectAsStateWithLifecycle(initialValue = null)
    val autoLockEnabled by locator.settingsStore.autoLockEnabled.collectAsStateWithLifecycle(initialValue = true)
    val lifecycleOwner = LocalLifecycleOwner.current

    var unlocked by remember { mutableStateOf(false) }
    var backgroundedAt by remember { mutableStateOf<Long?>(null) }

    DisposableEffect(lifecycleOwner, lockType, autoLockEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> backgroundedAt = System.currentTimeMillis()
                Lifecycle.Event.ON_START -> {
                    val since = backgroundedAt
                    if (lockType != AppLockType.NONE && autoLockEnabled && since != null &&
                        System.currentTimeMillis() - since > AUTO_LOCK_GRACE_MILLIS
                    ) {
                        unlocked = false
                    }
                    backgroundedAt = null
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Changing the lock configuration must require a fresh unlock.
    androidx.compose.runtime.LaunchedEffect(lockType) { unlocked = false }

    val resolved = lockType
    val isAppLockActive = resolved != null && resolved != AppLockType.NONE
    val onLockNow: () -> Unit = {
        if (isAppLockActive) {
            unlocked = false
        }
    }

    val stage = when {
        // Unknown: keep the whole app covered until the real lock state resolves.
        resolved == null -> AppLockGateStage.LOADING
        resolved == AppLockType.NONE || unlocked -> AppLockGateStage.UNLOCKED
        else -> AppLockGateStage.LOCKED
    }

    AnimatedContent(
        targetState = stage,
        transitionSpec = {
            when {
                // Triggering App Lock: lock screen glides and fades smoothly over the app
                targetState == AppLockGateStage.LOCKED -> {
                    (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 1.03f, animationSpec = tween(260, easing = FastOutSlowInEasing)))
                        .togetherWith(fadeOut(tween(200, easing = FastOutSlowInEasing)))
                }
                // Authenticated unlock: lock screen dissolves smoothly to reveal the app
                initialState == AppLockGateStage.LOCKED && targetState == AppLockGateStage.UNLOCKED -> {
                    (fadeIn(tween(280, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 0.98f, animationSpec = tween(280, easing = FastOutSlowInEasing)))
                        .togetherWith(
                            fadeOut(tween(240, easing = FastOutSlowInEasing)) +
                                scaleOut(targetScale = 1.02f, animationSpec = tween(240, easing = FastOutSlowInEasing))
                        )
                }
                else -> {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                }
            }
        },
        label = "appLockGateTransition"
    ) { currentStage ->
        when (currentStage) {
            AppLockGateStage.LOADING -> AppLockGatePlaceholder()
            AppLockGateStage.LOCKED -> VaultUnlockScreen(onUnlocked = { unlocked = true })
            AppLockGateStage.UNLOCKED -> content(isAppLockActive, onLockNow)
        }
    }
}

private enum class AppLockGateStage { LOADING, LOCKED, UNLOCKED }

/** Opaque placeholder drawn while the lock state is still loading — never content. */
@Composable
private fun AppLockGatePlaceholder() {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {}
}
