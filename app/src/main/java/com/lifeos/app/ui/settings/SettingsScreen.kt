package com.lifeos.app.ui.settings

import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.lifeos.app.ui.components.GroupedActionRow
import com.lifeos.app.ui.components.GroupedCard
import com.lifeos.app.ui.components.GroupedInsetDivider
import com.lifeos.app.ui.components.GroupedSectionHeader
import com.lifeos.app.ui.components.LifeOSPill
import com.lifeos.app.ui.components.LifeOSPrimaryButton
import com.lifeos.app.ui.components.LifeOSSecondaryButton
import com.lifeos.app.ui.components.LifeOSTopBar
import com.lifeos.app.ui.theme.AppThemePalette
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
    val appThemePalette = settingsStore.appThemePalette
    val remindersEnabled = settingsStore.remindersEnabled
    val autoLockEnabled = settingsStore.autoLockEnabled
    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status
    private val _lastExportedFile = MutableStateFlow<File?>(null)
    val lastExportedFile: StateFlow<File?> = _lastExportedFile

    fun setDarkThemeEnabled(enabled: Boolean) = viewModelScope.launch { settingsStore.setDarkThemeEnabled(enabled) }
    fun setAppThemePalette(palette: AppThemePalette) = viewModelScope.launch { settingsStore.setAppThemePalette(palette.name) }
    fun setAutoLockEnabled(enabled: Boolean) = viewModelScope.launch { settingsStore.setAutoLockEnabled(enabled) }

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
    val paletteKey by vm.appThemePalette.collectAsState(initial = AppThemePalette.SLATE_COBALT.name)
    val activePalette = remember(paletteKey) { AppThemePalette.fromKey(paletteKey) }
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LifeOSTopBar(
                title = "Settings",
                subtitle = "Appearance, security, alarms & backup",
                onBack = onBack
            )

            Column(
                Modifier.padding(horizontal = LifeOSSpacing.screenPadding),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // ── APPEARANCE & LIVE THEME SWITCHER ──────────────────────────
                GroupedSectionHeader("Appearance")
                GroupedCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Color Theme",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "${activePalette.label} · ${activePalette.subtitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        ColorPaletteGrid(
                            selected = activePalette,
                            onSelect = vm::setAppThemePalette
                        )
                    }

                    GroupedInsetDivider(startIndent = 16.dp)

                    GroupedActionRow(
                        title = "Dark Mode",
                        subtitle = if (darkTheme) "${activePalette.label} Dark active" else "${activePalette.label} Light active",
                        icon = Icons.Filled.DarkMode,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        showChevron = false,
                        trailing = {
                            Switch(
                                checked = darkTheme,
                                onCheckedChange = vm::setDarkThemeEnabled,
                                modifier = Modifier.testTag("settings_dark_theme_switch")
                            )
                        }
                    )
                }

                // ── SECURITY & APP LOCK ───────────────────────────────────────
                GroupedSectionHeader("Security & App Lock")
                GroupedCard {
                    GroupedActionRow(
                        title = "App Lock",
                        subtitle = if (appLockType == AppLockType.PIN) {
                            "4-digit PIN protects LifeOS. Tap to change or disable."
                        } else {
                            "Set a 4-digit PIN to protect your private diary and data."
                        },
                        icon = if (appLockType == AppLockType.PIN) Icons.Filled.Lock else Icons.Outlined.LockOpen,
                        iconTint = if (appLockType == AppLockType.PIN) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                        badge = if (appLockType == AppLockType.PIN) "Active" else "Off",
                        badgeTint = if (appLockType == AppLockType.PIN) semantic.success else MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = onOpenAppLockSetup,
                        modifier = Modifier.testTag("settings_app_lock_row")
                    )

                    if (appLockType == AppLockType.PIN) {
                        GroupedInsetDivider()
                        GroupedActionRow(
                            title = "Lock LifeOS now",
                            subtitle = "Immediately show the PIN lock screen",
                            icon = Icons.Filled.Lock,
                            iconTint = MaterialTheme.colorScheme.primary,
                            onClick = onLockNow,
                            modifier = Modifier.testTag("settings_lock_now_button")
                        )
                    }

                    GroupedInsetDivider()
                    GroupedActionRow(
                        title = "Auto-lock in background",
                        subtitle = "Require PIN when returning from another app",
                        icon = Icons.Filled.PrivacyTip,
                        iconTint = MaterialTheme.colorScheme.primary,
                        showChevron = false,
                        trailing = {
                            Switch(
                                checked = autoLockEnabled,
                                onCheckedChange = vm::setAutoLockEnabled,
                                enabled = appLockType == AppLockType.PIN,
                                modifier = Modifier.testTag("settings_auto_lock_switch")
                            )
                        }
                    )
                }

                // ── ON-TIME ALARMS & REMINDERS ────────────────────────────────
                GroupedSectionHeader("Alarms & Reminders")
                GroupedCard {
                    RemindersRow(enabled = remindersEnabled, onToggle = vm::setRemindersEnabled)
                    GroupedInsetDivider()
                    ExactAlarmsRemindersRow()
                    GroupedInsetDivider()
                    BatteryReliabilityRow()
                }

                // ── BACKUP & LOCAL STORAGE ────────────────────────────────────
                GroupedSectionHeader("Backup & Privacy")
                GroupedCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Backup,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "Local Snapshot",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                                )
                                Text(
                                    "All journal, task, habit, and expense records stay private on this device.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LifeOSPrimaryButton(
                                text = "Export",
                                icon = Icons.Filled.Backup,
                                onClick = { vm.exportBackup(context.filesDir) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_export_backup_button")
                            )
                            LifeOSSecondaryButton(
                                text = "Restore",
                                icon = Icons.Filled.Restore,
                                onClick = { restoreLauncher.launch(arrayOf("application/json")) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_restore_backup_button")
                            )
                        }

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
                            "Exports are plaintext JSON — only share with someone you trust. Network is only used when you tap AI Companion, Gemini Voice Transcription, or Weather.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        status?.let {
                            LifeOSPill(text = it, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                Text(
                    "LifeOS ${BuildConfig.VERSION_NAME} · ${activePalette.label} · Private on-device vault",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, bottom = 28.dp)
                )
            }
        }
    }
}

@Composable
private fun ColorPaletteGrid(
    selected: AppThemePalette,
    onSelect: (AppThemePalette) -> Unit
) {
    val palettes = AppThemePalette.entries
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        palettes.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { palette ->
                    val isSelected = palette == selected
                    Surface(
                        onClick = { onSelect(palette) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 0.5.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_palette_${palette.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(palette.previewPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = "Selected",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(palette.previewSecondary)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = palette.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = palette.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
private fun RemindersRow(enabled: Boolean, onToggle: (Boolean) -> Unit) {
    val context = LocalContext.current
    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        rememberPermissionState(android.Manifest.permission.POST_NOTIFICATIONS)
    } else null

    GroupedActionRow(
        title = "Task & habit reminders",
        subtitle = when {
            !enabled -> "All reminders are silenced."
            permission != null && !permission.isGranted -> "Reminders on · allow notifications to hear alarms."
            else -> "Active · fires on the exact minute."
        },
        icon = Icons.Filled.Notifications,
        iconTint = MaterialTheme.colorScheme.primary,
        showChevron = false,
        trailing = {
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
    )
}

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

    GroupedActionRow(
        title = context.getString(R.string.settings_alarms_reminders_title),
        subtitle = statusText,
        icon = if (canScheduleExact) Icons.Filled.CheckCircle else Icons.Filled.Alarm,
        iconTint = if (canScheduleExact) semantic.success else MaterialTheme.colorScheme.secondary,
        badge = if (canScheduleExact) "On time" else "Action",
        badgeTint = if (canScheduleExact) semantic.success else semantic.warning,
        onClick = if (requiresManualGrant || !canScheduleExact) {
            { PermissionManager.openExactAlarmSettings(context) }
        } else null,
        showChevron = requiresManualGrant || !canScheduleExact,
        modifier = Modifier.testTag("settings_exact_alarms_row")
    )
}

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

    GroupedActionRow(
        title = context.getString(R.string.settings_battery_reliability_title),
        subtitle = context.getString(
            if (unrestricted) R.string.settings_battery_reliability_unrestricted
            else R.string.settings_battery_reliability_optimized
        ),
        icon = Icons.Filled.BatteryChargingFull,
        iconTint = if (unrestricted) semantic.success else MaterialTheme.colorScheme.tertiary,
        badge = if (unrestricted) "Unrestricted" else "Recommended",
        badgeTint = if (unrestricted) semantic.success else MaterialTheme.colorScheme.tertiary,
        onClick = { PermissionManager.openBatteryOptimizationSettings(context) },
        modifier = Modifier.testTag("settings_battery_reliability_row")
    )
}
