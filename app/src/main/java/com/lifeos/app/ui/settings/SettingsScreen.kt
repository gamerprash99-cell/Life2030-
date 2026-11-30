package com.lifeos.app.ui.settings

import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.BuildConfig
import com.lifeos.app.R
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.reminders.ReminderScheduler
import com.lifeos.app.core.util.AppLockType
import com.lifeos.app.core.util.NotificationHelper
import com.lifeos.app.core.util.PermissionManager
import com.lifeos.app.core.util.PermissionStatus
import com.lifeos.app.core.util.SettingsStore
import com.lifeos.app.core.util.rememberPermissionState
import com.lifeos.app.data.repository.BackupRepository
import com.lifeos.app.ui.components.LifeOSCard
import com.lifeos.app.ui.components.LifeOSIconBadge
import com.lifeos.app.ui.components.LifeOSPill
import com.lifeos.app.ui.components.LifeOSPrimaryButton
import com.lifeos.app.ui.components.LifeOSSecondaryButton
import com.lifeos.app.ui.components.LifeOSSectionHeader
import com.lifeos.app.ui.components.LifeOSTopBar
import com.lifeos.app.ui.theme.LifeOSSpacing
import com.lifeos.app.ui.theme.LocalLifeOSSemanticColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File

class SettingsViewModel(
    private val appContext: android.content.Context,
    private val settingsStore: SettingsStore,
    private val backupRepository: BackupRepository,
    private val reminderRepository: com.lifeos.app.data.repository.ReminderRepository
) : ViewModel() {
    val appLockType = settingsStore.appLockType
    val darkThemeEnabled = settingsStore.darkThemeEnabled
    val remindersEnabled = settingsStore.remindersEnabled
    val autoLockEnabled = settingsStore.autoLockEnabled
    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status
    private val _lastExportedFile = MutableStateFlow<File?>(null)
    val lastExportedFile: StateFlow<File?> = _lastExportedFile

    fun setDarkThemeEnabled(enabled: Boolean) = viewModelScope.launch { settingsStore.setDarkThemeEnabled(enabled) }
    fun setAutoLockEnabled(enabled: Boolean) = viewModelScope.launch { settingsStore.setAutoLockEnabled(enabled) }

    /**
     * Persists the global reminder preference and makes it take effect:
     * turning reminders OFF cancels every armed exact alarm, turning them ON
     * re-arms every still-future task/habit reminder.
     */
    fun setRemindersEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsStore.setRemindersEnabled(enabled)
        ReminderScheduler.setRemindersEnabled(appContext, enabled)
        if (enabled) {
            NotificationHelper.ensureChannel(appContext)
            reminderRepository.rebuildAllActive()
        }
    }

    fun exportBackup(directory: File) = viewModelScope.launch {
        runCatching { backupRepository.exportToFile(directory, BuildConfig.VERSION_NAME) }
            .onSuccess { _lastExportedFile.value = it; _status.value = "Backup exported successfully." }
            .onFailure { _status.value = "Export failed: ${it.message ?: "Unknown error"}" }
    }

    fun importBackup(file: File) = viewModelScope.launch {
        try {
            runCatching { backupRepository.importFromFile(file) }
                .onSuccess { _status.value = "Backup restored successfully." }
                .onFailure { _status.value = "Restore failed: ${it.message ?: "Invalid backup"}" }
        } finally {
            file.delete()
        }
    }
}

@Composable
fun SettingsScreen(
    onOpenAppLockSetup: () -> Unit,
    onLockNow: () -> Unit = {},
    onBack: () -> Unit = {}
) {
    val locator = LocalServiceLocator.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vm: SettingsViewModel = viewModel(factory = LambdaViewModelFactory {
        SettingsViewModel(context.applicationContext, locator.settingsStore, locator.backupRepository, locator.reminderRepository)
    })
    val appLockType by vm.appLockType.collectAsState(initial = AppLockType.NONE)
    val darkTheme by vm.darkThemeEnabled.collectAsState(initial = false)
    val remindersEnabled by vm.remindersEnabled.collectAsState(initial = true)
    val autoLockEnabled by vm.autoLockEnabled.collectAsState(initial = true)
    val status by vm.status.collectAsState()
    val exported by vm.lastExportedFile.collectAsState()
    val semantic = LocalLifeOSSemanticColors.current

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val temp = File(context.cacheDir, "lifeos-restore.json")
                    context.contentResolver.openInputStream(uri)?.use { input -> temp.outputStream().use(input::copyTo) }
                        ?: error("Unable to read selected file")
                    vm.importBackup(temp)
                }
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Column(
            Modifier
                .fillMaxWidth()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            LifeOSTopBar(
                title = "Settings & Security",
                subtitle = "App Lock, exact alarms, appearance and backups",
                onBack = onBack
            )
            Column(
                Modifier.padding(horizontal = LifeOSSpacing.screenPadding),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LifeOSCard(
                    modifier = Modifier.fillMaxWidth(),
                    tint = MaterialTheme.colorScheme.primary
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        LifeOSIconBadge(
                            icon = Icons.Filled.PrivacyTip,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            size = 46.dp
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                "Private local vault",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Your journal, habits, tasks and expenses are encrypted locally. Network access is used only for key-free live weather and Gemini voice transcription when you tap them.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                LifeOSSectionHeader("Security & App Lock")
                LifeOSCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_app_lock_row"),
                    tint = if (appLockType == AppLockType.PIN) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    onClick = onOpenAppLockSetup
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SettingsIcon(
                                icon = if (appLockType == AppLockType.PIN) Icons.Filled.Lock else Icons.Outlined.LockOpen,
                                accent = if (appLockType == AppLockType.PIN) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("App Lock", style = MaterialTheme.typography.titleMedium)
                                    LifeOSPill(
                                        text = if (appLockType == AppLockType.PIN) "Active" else "Off",
                                        tint = if (appLockType == AppLockType.PIN) semantic.success else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    if (appLockType == AppLockType.PIN) {
                                        "4-digit PIN protects LifeOS. Tap to change or disable."
                                    } else {
                                        "Set a 4-digit PIN to lock LifeOS from the top bar or in the background."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (appLockType == AppLockType.PIN) {
                            LifeOSSecondaryButton(
                                text = "Lock LifeOS now",
                                icon = Icons.Filled.Lock,
                                onClick = onLockNow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_lock_now_button")
                            )
                        }
                    }
                }

                LifeOSCard(Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsIcon(Icons.Filled.Lock, MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Auto-lock in background", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Require your PIN automatically after LifeOS sits in the background.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoLockEnabled,
                            onCheckedChange = vm::setAutoLockEnabled,
                            enabled = appLockType == AppLockType.PIN,
                            modifier = Modifier.testTag("settings_auto_lock_switch")
                        )
                    }
                }

                LifeOSSectionHeader("Appearance")
                LifeOSCard(Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsIcon(Icons.Filled.Palette, MaterialTheme.colorScheme.secondary)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Dark Appearance", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (darkTheme) "Warm Charcoal Folio enabled" else "Archival Cotton Paper (Light)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = darkTheme,
                            onCheckedChange = vm::setDarkThemeEnabled,
                            modifier = Modifier.testTag("settings_dark_theme_switch")
                        )
                    }
                }

                LifeOSSectionHeader("On-Time Alarms & Reminders")
                RemindersCard(enabled = remindersEnabled, onToggle = vm::setRemindersEnabled)
                ExactAlarmsRemindersRow()
                BatteryReliabilityRow()

                LifeOSSectionHeader("Backup & Local Storage")
                LifeOSCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SettingsIcon(Icons.Filled.Backup, MaterialTheme.colorScheme.tertiary)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("LifeOS snapshot", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Export and restore through Android Storage Access Framework.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        LifeOSPrimaryButton(
                            text = "Export LifeOS backup",
                            icon = Icons.Filled.Backup,
                            onClick = { vm.exportBackup(context.filesDir) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_export_backup_button")
                        )
                        LifeOSSecondaryButton(
                            text = "Restore LifeOS backup",
                            icon = Icons.Filled.Restore,
                            onClick = { restoreLauncher.launch(arrayOf("application/json")) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_restore_backup_button")
                        )
                        if (exported != null) {
                            LifeOSSecondaryButton(
                                text = "Share exported backup",
                                icon = Icons.Filled.Share,
                                onClick = {
                                    val uri = androidx.core.content.FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        exported!!
                                    )
                                    context.startActivity(
                                        Intent.createChooser(
                                            Intent(Intent.ACTION_SEND).apply {
                                                type = "application/json"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            },
                                            "Share LifeOS backup"
                                        )
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_share_backup_button")
                            )
                        }
                        Text(
                            "Exports are plaintext JSON — only share them with people you trust. Restores are validated against the current format.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        status?.let {
                            LifeOSPill(text = it, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                LifeOSSectionHeader("About")
                Text(
                    "LifeOS ${BuildConfig.VERSION_NAME} · Editorial Paper & Warm Ink · Private local vault",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 24.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    badge: String? = null,
    badgeTint: Color = MaterialTheme.colorScheme.primary,
    testTag: String? = null
) {
    LifeOSCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingsIcon(icon, accent)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    badge?.let { LifeOSPill(text = it, tint = badgeTint) }
                }
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (onClick != null) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    LifeOSIconBadge(
        icon = icon,
        contentDescription = null,
        tint = accent,
        size = 42.dp
    )
}

@Composable
private fun RemindersCard(enabled: Boolean, onToggle: (Boolean) -> Unit) {
    val context = LocalContext.current
    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        rememberPermissionState(android.Manifest.permission.POST_NOTIFICATIONS)
    } else null

    LifeOSCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SettingsIcon(Icons.Filled.Notifications)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text("Task & habit reminders", style = MaterialTheme.typography.titleMedium)
                    Text(
                        when {
                            !enabled -> "All reminders are silenced."
                            permission != null && !permission.isGranted -> "Reminders are on · notifications not allowed yet."
                            else -> "Active · fires via high-priority alarm clock."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { checked ->
                        if (checked) {
                            if (permission != null && !permission.isGranted) {
                                if (permission.status == PermissionStatus.PERMANENTLY_DENIED) permission.openSettings()
                                else permission.request()
                            }
                            NotificationHelper.ensureChannel(context)
                        }
                        onToggle(checked)
                    }
                )
            }
        }
    }
}

/**
 * Reports automatic exact-alarm readiness (`USE_EXACT_ALARM` on Android 13+,
 * `SCHEDULE_EXACT_ALARM` on Android 12) so scheduled task and habit alarms
 * fire on the exact minute without Doze delay.
 */
@Composable
private fun ExactAlarmsRemindersRow() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val semantic = LocalLifeOSSemanticColors.current
    var canScheduleExact by remember { mutableStateOf(ReminderScheduler.canScheduleExactAlarms(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canScheduleExact = ReminderScheduler.canScheduleExactAlarms(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isAutoGrantedApi = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val requiresManualGrant = Build.VERSION.SDK_INT == Build.VERSION_CODES.S || Build.VERSION.SDK_INT == Build.VERSION_CODES.S_V2

    val statusText = when {
        isAutoGrantedApi && canScheduleExact -> context.getString(R.string.settings_alarms_reminders_auto_granted)
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> context.getString(R.string.settings_alarms_reminders_not_required)
        canScheduleExact -> context.getString(R.string.settings_alarms_reminders_allowed)
        else -> context.getString(R.string.settings_alarms_reminders_not_allowed)
    }

    SettingsRow(
        icon = if (canScheduleExact) Icons.Filled.CheckCircle else Icons.Filled.Alarm,
        accent = if (canScheduleExact) semantic.success else MaterialTheme.colorScheme.secondary,
        title = context.getString(R.string.settings_alarms_reminders_title),
        subtitle = "${context.getString(R.string.settings_alarms_reminders_subtitle)}\n$statusText",
        badge = if (canScheduleExact) "On time" else "Action needed",
        badgeTint = if (canScheduleExact) semantic.success else semantic.warning,
        onClick = if (requiresManualGrant || !canScheduleExact) {
            { PermissionManager.openExactAlarmSettings(context) }
        } else {
            null
        },
        testTag = "settings_exact_alarms_row"
    )
}

/**
 * Surfaces Android's battery optimization state so OEM power savers never delay
 * scheduled LifeOS alarms in the background.
 */
@Composable
private fun BatteryReliabilityRow() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val semantic = LocalLifeOSSemanticColors.current
    var unrestricted by remember { mutableStateOf(PermissionManager.isIgnoringBatteryOptimizations(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                unrestricted = PermissionManager.isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    SettingsRow(
        icon = Icons.Filled.BatteryChargingFull,
        accent = if (unrestricted) semantic.success else MaterialTheme.colorScheme.tertiary,
        title = context.getString(R.string.settings_battery_reliability_title),
        subtitle = context.getString(
            if (unrestricted) R.string.settings_battery_reliability_unrestricted
            else R.string.settings_battery_reliability_optimized
        ),
        badge = if (unrestricted) "Unrestricted" else "Recommended",
        badgeTint = if (unrestricted) semantic.success else MaterialTheme.colorScheme.tertiary,
        onClick = { PermissionManager.openBatteryOptimizationSettings(context) },
        testTag = "settings_battery_reliability_row"
    )
}
