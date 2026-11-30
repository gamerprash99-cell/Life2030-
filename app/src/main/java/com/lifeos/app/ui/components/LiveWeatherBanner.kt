package com.lifeos.app.ui.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbCloudy
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.core.location.LocationFailure
import com.lifeos.app.core.location.LocationOutcome
import com.lifeos.app.core.util.PermissionManager
import com.lifeos.app.domain.model.DiaryWeather
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import com.lifeos.app.ui.theme.LifeOSRadius
import com.lifeos.app.ui.theme.LocalLifeOSSemanticColors
import kotlin.math.roundToInt

/**
 * Compact editorial weather strip for Home and Diary headers.
 *
 * Powered by Open-Meteo (real-time, zero API key required). Requests coarse
 * location only when the user explicitly taps the pill if permission is not yet
 * granted, and never invents temperatures when offline or without a fix.
 */
@Composable
fun LiveWeatherPill(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = LocalLifeOSSemanticColors.current.border,
    inkColor: Color = MaterialTheme.colorScheme.onSurface,
    mutedInkColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    accentColor: Color = MaterialTheme.colorScheme.tertiary
) {
    val context = LocalContext.current
    val locator = LocalServiceLocator.current

    var hasLocationPermission by remember {
        mutableStateOf(
            PermissionManager.hasPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ||
                PermissionManager.hasPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        )
    }
    var refreshNonce by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var reading by remember { mutableStateOf<DiaryWeather?>(null) }
    var placeLabel by remember { mutableStateOf<String?>(null) }
    var locationFailure by remember { mutableStateOf<LocationFailure?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) refreshNonce++
    }

    LaunchedEffect(hasLocationPermission, refreshNonce) {
        if (!hasLocationPermission) return@LaunchedEffect
        isLoading = true
        locationFailure = null
        when (val outcome = locator.deviceLocationProvider.currentPlace()) {
            is LocationOutcome.Success -> {
                val city = outcome.placeName
                    .split(',')
                    .map { it.trim() }
                    .firstOrNull { it.isNotEmpty() }
                placeLabel = city
                reading = locator.weatherRepository.weatherFor(outcome.place)
            }
            is LocationOutcome.Failure -> {
                locationFailure = outcome.reason
                reading = DiaryWeather.Unavailable(DiaryWeather.UnavailableReason.LOCATION_UNAVAILABLE)
            }
        }
        isLoading = false
    }

    val shape = RoundedCornerShape(LifeOSRadius.pill)
    val onClick: () -> Unit = {
        when {
            !hasLocationPermission -> permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
            locationFailure == LocationFailure.PROVIDERS_DISABLED ->
                PermissionManager.openLocationSettings(context)
            else -> refreshNonce++
        }
    }

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(shape)
            .background(containerColor)
            .border(1.dp, borderColor, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when {
            !hasLocationPermission -> {
                Icon(
                    Icons.Filled.MyLocation,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    "Enable live weather",
                    style = MaterialTheme.typography.labelMedium,
                    color = inkColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            isLoading -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 1.8.dp,
                    color = accentColor
                )
                Text(
                    "Checking sky…",
                    style = MaterialTheme.typography.labelMedium,
                    color = mutedInkColor,
                    maxLines = 1
                )
            }

            reading is DiaryWeather.Available -> {
                val live = reading as DiaryWeather.Available
                Icon(
                    weatherIconForCondition(live.condition),
                    contentDescription = live.condition,
                    tint = accentColor,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    "${live.temperatureCelsius.roundToInt()}°C",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = LifeOSMonoFamily),
                    fontWeight = FontWeight.Bold,
                    color = inkColor,
                    maxLines = 1
                )
                Box(
                    Modifier
                        .size(3.dp)
                        .clip(CircleShape)
                        .background(mutedInkColor.copy(alpha = 0.5f))
                )
                Text(
                    buildString {
                        append(live.condition)
                        placeLabel?.let { append(" · ").append(it) }
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = mutedInkColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }

            locationFailure == LocationFailure.PROVIDERS_DISABLED -> {
                Icon(
                    Icons.Filled.LocationOff,
                    contentDescription = null,
                    tint = mutedInkColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    "Location off · Tap for settings",
                    style = MaterialTheme.typography.labelMedium,
                    color = mutedInkColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            else -> {
                Icon(
                    Icons.Filled.Refresh,
                    contentDescription = null,
                    tint = mutedInkColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    "Weather offline · Tap to retry",
                    style = MaterialTheme.typography.labelMedium,
                    color = mutedInkColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Maps a human-readable weather condition string to an appropriate Material icon. */
fun weatherIconForCondition(condition: String): ImageVector {
    val lower = condition.lowercase()
    return when {
        "storm" in lower || "thunder" in lower -> Icons.Filled.Thunderstorm
        "snow" in lower -> Icons.Filled.AcUnit
        "rain" in lower || "drizzle" in lower || "shower" in lower -> Icons.Filled.WaterDrop
        "overcast" in lower || "fog" in lower -> Icons.Filled.Cloud
        "cloud" in lower -> Icons.Filled.WbCloudy
        else -> Icons.Filled.WbSunny
    }
}
