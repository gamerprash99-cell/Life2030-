package com.lifeos.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.lifeos.app.core.di.LocalServiceLocator

@Composable
fun ProfileAvatar(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    onClick: (() -> Unit)? = null
) {
    val locator = LocalServiceLocator.current
    val photoPath by locator.settingsStore.profilePhotoUri.collectAsState(initial = null)
    val name by locator.settingsStore.profileName.collectAsState(initial = null)
    var photoBroken by remember(photoPath) { mutableStateOf(false) }

    val shape = CircleShape
    val ringBorder = BorderBrush(
        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
    )
    val containerModifier = modifier
        .size(size)
        .clip(shape)
        .border(1.5.dp, ringBorder, shape)

    val avatar: @Composable () -> Unit = {
        val path = photoPath?.takeIf { it.isNotBlank() }
        if (path != null && !photoBroken) {
            AsyncImage(
                model = path,
                contentDescription = "Profile photo",
                contentScale = ContentScale.Crop,
                onError = { photoBroken = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            LetterAvatar(name = name, size = size, shape = shape)
        }
    }

    if (onClick != null) {
        Surface(onClick = onClick, shape = shape, modifier = containerModifier) { avatar() }
    } else {
        Box(modifier = containerModifier) { avatar() }
    }
}

private fun BorderBrush(
    start: androidx.compose.ui.graphics.Color,
    end: androidx.compose.ui.graphics.Color
): Brush = Brush.linearGradient(listOf(start, end))

@Composable
private fun LetterAvatar(name: String?, size: Dp, shape: Shape) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                    )
                )
            )
    ) {
        val initial = name?.trim()?.firstOrNull()?.uppercaseChar()?.toString().orEmpty()
        if (initial.isEmpty()) {
            Icon(
                Icons.Filled.Person,
                contentDescription = "Profile",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxSize(0.52f)
            )
        } else {
            Text(
                initial,
                style = if (size >= 64.dp) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
