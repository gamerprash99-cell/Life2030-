package com.lifeos.app.ui.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lifeos.app.BuildConfig
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.util.MediaStorage
import com.lifeos.app.ui.components.GroupedActionRow
import com.lifeos.app.ui.components.GroupedCard
import com.lifeos.app.ui.components.GroupedInsetDivider
import com.lifeos.app.ui.components.GroupedSectionHeader
import com.lifeos.app.ui.components.LifeOSIconButton
import com.lifeos.app.ui.components.LifeOSPill
import com.lifeos.app.ui.components.LifeOSPrimaryButton
import com.lifeos.app.ui.components.LifeOSTopBar
import com.lifeos.app.ui.components.ProfileAvatar
import com.lifeos.app.ui.theme.LifeOSSpacing
import com.lifeos.app.ui.theme.LocalLifeOSSemanticColors
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProfileScreen(
    onBack: (() -> Unit)? = null,
    onOpenSettings: () -> Unit,
    onOpenAppLock: () -> Unit = onOpenSettings,
    isAppLockActive: Boolean = false,
    onLockNow: () -> Unit = {}
) {
    val locator = LocalServiceLocator.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val name by locator.settingsStore.profileName.collectAsState(initial = null)
    var showNameDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var pendingCrop by remember { mutableStateOf<Bitmap?>(null) }
    var photoError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) { loadRotatedBitmap(context, uri) }
            if (bitmap == null) {
                photoError = "Couldn't open that image. Try another photo."
            } else {
                photoError = null
                pendingCrop = bitmap
            }
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        // The parent LifeOSNavHost Scaffold has already inset this destination for
        // the status bar, the bottom navigation and the system navigation area.
        // `Modifier.padding` does not *consume* insets, so a nested Scaffold asking
        // for `systemBars` again added them a second time — a blank band above the
        // top bar and below the last row.
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        // Scrollable so the card plus four rows still fit at a large system font
        // scale or on a short window instead of being clipped under the bottom bar.
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LifeOSTopBar("Profile", "Private on-device account", onBack = onBack)
            val semantic = LocalLifeOSSemanticColors.current
            Column(
                Modifier.padding(horizontal = LifeOSSpacing.screenPadding),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GroupedCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ProfileAvatar(
                                size = 72.dp,
                                onClick = { photoPicker.launch(arrayOf("image/*")) }
                            )
                            Column(
                                Modifier
                                    .padding(start = 14.dp)
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    name?.takeIf { it.isNotBlank() } ?: "Your LifeOS Profile",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "Tap photo to update",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            LifeOSIconButton(
                                icon = Icons.Filled.Edit,
                                contentDescription = "Edit display name",
                                onClick = { showNameDialog = true },
                                modifier = Modifier.testTag("profile_edit_name_button")
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LifeOSPill(
                                text = "Private · On-device",
                                tint = MaterialTheme.colorScheme.primary,
                                icon = Icons.Filled.Lock
                            )
                            LifeOSPill(
                                text = "v${BuildConfig.VERSION_NAME}",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
                photoError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                GroupedSectionHeader("Security")
                GroupedCard {
                    GroupedActionRow(
                        title = "App Lock",
                        subtitle = if (isAppLockActive) "4-digit PIN protects LifeOS. Tap to manage."
                        else "Set a 4-digit PIN & recovery question",
                        icon = Icons.Filled.Lock,
                        iconTint = MaterialTheme.colorScheme.primary,
                        badge = if (isAppLockActive) "Active" else "Off",
                        badgeTint = if (isAppLockActive) semantic.success else MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = onOpenAppLock,
                        modifier = Modifier.testTag("profile_app_lock_row")
                    )
                    if (isAppLockActive) {
                        GroupedInsetDivider()
                        GroupedActionRow(
                            title = "Lock now",
                            subtitle = "Immediately lock LifeOS with your PIN",
                            icon = Icons.Filled.Lock,
                            iconTint = MaterialTheme.colorScheme.secondary,
                            onClick = onLockNow,
                            modifier = Modifier.testTag("profile_lock_now_button")
                        )
                    }
                }

                GroupedSectionHeader("Preferences & Data")
                GroupedCard {
                    GroupedActionRow(
                        title = "Settings & Themes",
                        subtitle = "Color palettes, dark mode, and exact alarms",
                        icon = Icons.Filled.Settings,
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("profile_settings_row")
                    )
                    GroupedInsetDivider()
                    GroupedActionRow(
                        title = "Local Backup",
                        subtitle = "Export & restore JSON snapshots on this device",
                        icon = Icons.Filled.Backup,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("profile_backup_row")
                    )
                    GroupedInsetDivider()
                    GroupedActionRow(
                        title = "About LifeOS",
                        subtitle = "Version ${BuildConfig.VERSION_NAME} · Private local vault",
                        icon = Icons.Filled.Info,
                        iconTint = MaterialTheme.colorScheme.tertiary,
                        onClick = { showAboutDialog = true },
                        modifier = Modifier.testTag("profile_about_row")
                    )
                }
                Spacer(Modifier.padding(bottom = 20.dp))
            }
        }
    }

    pendingCrop?.let { bitmap ->
        ProfilePhotoCropDialog(
            bitmap = bitmap,
            onCancel = { pendingCrop = null },
            onDone = { cropped ->
                pendingCrop = null
                scope.launch { saveProfilePhoto(context, locator, cropped) }
            }
        )
    }

    if (showNameDialog) {
        var draft by remember { mutableStateOf(name.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Display name") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 40) draft = it },
                    singleLine = true,
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { locator.settingsStore.setProfileName(draft) }
                    showNameDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showNameDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About LifeOS") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("LifeOS ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})")
                    Text(
                        "A private, offline-first life manager. Your data is stored only on this device, " +
                            "encrypted at rest, and never uploaded. No account, no internet permission, no telemetry.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showAboutDialog = false }) { Text("Close") } }
        )
    }
}

/**
 * Persists the cropped photo as a JPEG in app-private storage (never a gallery
 * content URI), so the profile photo survives day changes, app restarts and
 * process death, and can never be invalidated by a temporary URI grant.
 */
private suspend fun saveProfilePhoto(
    context: Context,
    locator: com.lifeos.app.core.di.ServiceLocator,
    cropped: Bitmap
) {
    val file = withContext(Dispatchers.IO) {
        val out = MediaStorage.newProfilePhotoFile(context)
        FileOutputStream(out).use { fos -> cropped.compress(Bitmap.CompressFormat.JPEG, 92, fos) }
        MediaStorage.profilePhotosDir(context).listFiles()
            ?.filter { it != out }
            ?.forEach { old -> runCatching { old.delete() } }
        out
    }
    locator.settingsStore.setProfilePhotoUri(file.absolutePath)
}

/**
 * Decodes the picked image with its EXIF orientation applied (portrait photos
 * are not stretched or left sideways), downscaled so a large gallery shot
 * stays memory-friendly for the crop editor.
 */
private fun loadRotatedBitmap(context: Context, uri: Uri): Bitmap? = runCatching {
    val orientation = context.contentResolver.openInputStream(uri)?.use {
        ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    } ?: ExifInterface.ORIENTATION_NORMAL

    // Two-pass decode: read bounds first, then sample the nearest power-of-two
    // factor so a 12MP gallery photo never allocates its full ~48MB buffer
    // only to be scaled down afterwards.
    val maxDim = 2048
    val bounds = context.contentResolver.openInputStream(uri)?.use { input ->
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeStream(input, null, opts)
        opts
    }
    val sampleSize = bounds?.let { opts ->
        val largest = max(opts.outWidth, opts.outHeight)
        generateSequence(1) { it * 2 }.takeWhile { largest / it > maxDim }.last()
    } ?: 1

    val decoded = context.contentResolver.openInputStream(uri)?.use { input ->
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        BitmapFactory.decodeStream(input, null, opts)
    } ?: return null

    val largest = max(decoded.width, decoded.height)
    var bitmap = if (largest > maxDim) {
        val scale = maxDim.toFloat() / largest
        Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * scale).roundToInt().coerceAtLeast(1),
            (decoded.height * scale).roundToInt().coerceAtLeast(1),
            true
        ).also { if (it != decoded) decoded.recycle() }
    } else {
        decoded
    }

    val degrees = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    if (degrees != 0f) {
        val rotated = Bitmap.createBitmap(
            bitmap,
            0, 0, bitmap.width, bitmap.height,
            Matrix().apply { postRotate(degrees) },
            true
        )
        if (rotated != bitmap) bitmap.recycle()
        bitmap = rotated
    }
    bitmap
}.getOrNull()

/** Full-screen square crop editor. Drag inside the window to move it; drag the corner handle to resize. */
@Composable
private fun ProfilePhotoCropDialog(
    bitmap: Bitmap,
    onDone: (Bitmap) -> Unit,
    onCancel: () -> Unit
) {
    val density = LocalDensity.current
    var boardPx by remember { mutableStateOf(IntSize.Zero) }
    val fitRect = remember(bitmap, boardPx) {
        if (boardPx == IntSize.Zero) null
        else computeFitRect(
            bitmap.width.toFloat(), bitmap.height.toFloat(),
            boardPx.width.toFloat(), boardPx.height.toFloat()
        )
    }
    var cropRect by remember(bitmap, boardPx) { mutableStateOf(fitRect?.let { initialCropWindow(it) }) }
    val currentCropRect by rememberUpdatedState(cropRect)
    val currentFitRect by rememberUpdatedState(fitRect)

    val handleTouch = with(density) { 24.dp.toPx() }

    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize(), color = Color.Black.copy(alpha = 0.96f)) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Crop profile photo", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                        Text("Square · never stretched", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.6f))
                    }
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel crop", tint = Color.White)
                    }
                }
                Spacer(Modifier.padding(top = 10.dp))
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onSizeChanged { boardPx = it }
                        .pointerInput(Unit) {
                            detectDragGestures { change, drag ->
                                val base = currentCropRect ?: return@detectDragGestures
                                val fit = currentFitRect ?: return@detectDragGestures
                                val pos = change.position
                                val nearHandle = (pos - Offset(base.right, base.bottom)).getDistance() <= handleTouch
                                if (nearHandle) {
                                    val rawRight = base.right + drag.x
                                    val rawBottom = base.bottom + drag.y
                                    val side = maxOf(rawRight - base.left, rawBottom - base.top)
                                    val minSide = 96.dp.toPx()
                                    val maxSide = min(fit.right - base.left, fit.bottom - base.top).coerceAtLeast(minSide)
                                    val clamped = side.coerceIn(minSide, maxSide)
                                    cropRect = Rect(base.left, base.top, base.left + clamped, base.top + clamped)
                                } else if (base.contains(pos)) {
                                    val left = (base.left + drag.x).coerceIn(fit.left, fit.right - base.width)
                                    val top = (base.top + drag.y).coerceIn(fit.top, fit.bottom - base.height)
                                    cropRect = Rect(left, top, left + base.width, top + base.height)
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val fit = fitRect
                    val crop = cropRect
                    // Hoisted: MaterialTheme is not readable inside a Canvas draw lambda.
                    val handleColor = MaterialTheme.colorScheme.primary
                    Canvas(Modifier.fillMaxSize()) {
                        val currentFit = fit ?: return@Canvas
                        val currentCrop = crop ?: return@Canvas
                        val img = bitmap.asImageBitmap()
                        drawImage(
                            img,
                            dstOffset = IntOffset(currentFit.left.roundToInt(), currentFit.top.roundToInt()),
                            dstSize = IntSize(currentFit.width.roundToInt(), currentFit.height.roundToInt())
                        )
                        val scrim = Color.Black.copy(alpha = 0.55f)
                        drawRect(scrim, topLeft = Offset(currentFit.left, currentFit.top), size = Size(currentFit.width, currentCrop.top - currentFit.top))
                        drawRect(scrim, topLeft = Offset(currentFit.left, currentCrop.bottom), size = Size(currentFit.width, currentFit.bottom - currentCrop.bottom))
                        drawRect(scrim, topLeft = Offset(currentFit.left, currentCrop.top), size = Size(currentCrop.left - currentFit.left, currentCrop.height))
                        drawRect(scrim, topLeft = Offset(currentCrop.right, currentCrop.top), size = Size(currentFit.right - currentCrop.right, currentCrop.height))
                        drawRoundRect(
                            color = Color.White,
                            topLeft = currentCrop.topLeft,
                            size = currentCrop.size,
                            cornerRadius = CornerRadius(8f),
                            style = Stroke(width = 2.dp.toPx())
                        )
                        val handle = 18.dp.toPx()
                        drawCircle(
                            color = handleColor,
                            radius = handle / 2f,
                            center = currentCrop.bottomRight - Offset(handle / 4f, handle / 4f)
                        )
                    }
                }
                Column(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 6.dp)) {
                    Text(
                        "Drag the window to position · corner dot to resize",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                    LifeOSPrimaryButton(
                        text = "Save photo",
                        onClick = {
                            val f = fitRect ?: return@LifeOSPrimaryButton
                            val c = cropRect ?: return@LifeOSPrimaryButton
                            onDone(cropToBitmap(bitmap, f, c))
                        },
                        enabled = fitRect != null && cropRect != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .testTag("profile_crop_save_button")
                    )
                }
            }
        }
    }
}

private fun computeFitRect(imgW: Float, imgH: Float, boardW: Float, boardH: Float): Rect {
    val scale = minOf(boardW / imgW, boardH / imgH)
    val dw = imgW * scale
    val dh = imgH * scale
    val left = (boardW - dw) / 2f
    val top = (boardH - dh) / 2f
    return Rect(left, top, left + dw, top + dh)
}

private fun initialCropWindow(fit: Rect): Rect {
    val side = minOf(fit.width, fit.height) * 0.8f
    val left = fit.left + (fit.width - side) / 2f
    val top = fit.top + (fit.height - side) / 2f
    return Rect(left, top, left + side, top + side)
}

/** Maps the on-screen square crop window back to bitmap-pixel coordinates. */
private fun cropToBitmap(bitmap: Bitmap, fit: Rect, crop: Rect): Bitmap {
    val scale = bitmap.width.toFloat() / fit.width
    val x = ((crop.left - fit.left) * scale).roundToInt().coerceIn(0, bitmap.width - 1)
    val y = ((crop.top - fit.top) * scale).roundToInt().coerceIn(0, bitmap.height - 1)
    val w = (crop.width * scale).roundToInt().coerceIn(1, bitmap.width - x)
    val h = (crop.height * scale).roundToInt().coerceIn(1, bitmap.height - y)
    return Bitmap.createBitmap(bitmap, x, y, w, h)
}