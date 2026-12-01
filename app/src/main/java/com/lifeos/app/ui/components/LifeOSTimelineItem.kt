package com.lifeos.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.lifeos.app.core.media.formatAudioDuration
import com.lifeos.app.core.util.DateTimeUtils
import com.lifeos.app.domain.model.TimelineItem
import com.lifeos.app.domain.model.TimelineItemType
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import com.lifeos.app.ui.theme.LifeOSRadius
import com.lifeos.app.ui.theme.LifeOSSpacing
import com.lifeos.app.ui.theme.LocalLifeOSSemanticColors
import java.io.File

/**
 * One memory on the Life timeline: an aligned spine connector with category node
 * on the left, and a crisp grouped card with ripple feedback on the right.
 */
@Composable
fun LifeOSTimelineItem(
    item: TimelineItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    showDate: Boolean = false
) {
    val accent = timelineAccent(item.type)
    val hasVisual = (item.imagePath != null && File(item.imagePath).exists()) || item.mediaPath != null

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        TimelineSpine(
            icon = item.icon,
            accent = accent,
            isFirst = isFirst,
            isLast = isLast
        )
        Spacer(Modifier.width(10.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 4.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = item.accessibilityLabel()
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    TimelineItemEyebrow(item = item, accent = accent, showDate = showDate)
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    item.subtitle?.takeIf { it.isNotBlank() }?.let { subtitle ->
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TimelineTrailingBadges(item = item, accent = accent)
                }

                if (hasVisual) {
                    TimelineThumbnail(item = item, accent = accent)
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineItemEyebrow(item: TimelineItem, accent: Color, showDate: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = buildString {
                if (showDate) {
                    append(DateTimeUtils.epochDayToLocalDate(item.dateEpochDay).dayOfMonth)
                    append(' ')
                }
                append(DateTimeUtils.formatMinutes(item.timeMinutes))
            },
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(Modifier.size(3.dp).background(MaterialTheme.colorScheme.outlineVariant, CircleShape))
        Text(
            text = timelineTypeLabel(item.type),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = accent
        )
    }
}

@Composable
private fun TimelineTrailingBadges(item: TimelineItem, accent: Color) {
    val amount = item.amount
    val duration = item.durationMillis?.takeIf { it > 0 }
    if (amount == null && duration == null && item.statusLabel == null) return

    Row(
        modifier = Modifier.padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        amount?.let {
            TimelineBadge(
                text = com.lifeos.app.core.util.CurrencyFormatter.format(it),
                tint = LocalLifeOSSemanticColors.current.gold,
                emphasised = true
            )
        }
        duration?.let {
            TimelineBadge(text = formatAudioDuration(it), tint = accent)
        }
        item.statusLabel?.takeIf { amount == null }?.let {
            TimelineBadge(text = it, tint = LocalLifeOSSemanticColors.current.success)
        }
    }
}

@Composable
private fun TimelineThumbnail(item: TimelineItem, accent: Color) {
    val image = item.imagePath
    val media = item.mediaPath
    when {
        image != null && File(image).exists() -> AsyncImage(
            model = File(image),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(12.dp))
        )

        media != null -> Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (item.type == TimelineItemType.AUDIO) "▶" else "▷",
                fontSize = 16.sp,
                color = accent
            )
        }
    }
}

@Composable
private fun TimelineBadge(text: String, tint: Color, emphasised: Boolean = false) {
    Surface(
        color = tint.copy(alpha = if (emphasised) 0.16f else 0.12f),
        shape = RoundedCornerShape(7.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (emphasised) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (emphasised) MaterialTheme.colorScheme.onSurface else tint,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

/**
 * Properly measured vertical timeline spine using `fillMaxHeight()` inside an
 * `IntrinsicSize.Min` Row so connector lines align seamlessly across items.
 */
@Composable
private fun TimelineSpine(
    icon: String,
    accent: Color,
    isFirst: Boolean,
    isLast: Boolean
) {
    val railColor = MaterialTheme.colorScheme.outlineVariant
    val badgeTopPadding = 16.dp
    val badgeSize = 32.dp

    Box(
        modifier = Modifier
            .width(34.dp)
            .fillMaxHeight()
            .drawBehind {
                val x = size.width / 2f
                val centerY = badgeTopPadding.toPx() + badgeSize.toPx() / 2f
                val startY = if (isFirst) centerY else 0f
                val endY = if (isLast) centerY else size.height
                if (endY > startY) {
                    drawLine(
                        color = railColor,
                        strokeWidth = 1.75.dp.toPx(),
                        start = Offset(x, startY),
                        end = Offset(x, endY)
                    )
                }
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = CircleShape,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
            modifier = Modifier
                .padding(top = badgeTopPadding)
                .size(badgeSize)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(text = icon, fontSize = 14.sp)
            }
        }
    }
}

@Composable
fun timelineAccent(type: TimelineItemType): Color = when (type) {
    TimelineItemType.TASK_COMPLETED -> LocalLifeOSSemanticColors.current.success
    TimelineItemType.HABIT_COMPLETED -> LocalLifeOSSemanticColors.current.warning
    TimelineItemType.EXPENSE -> LocalLifeOSSemanticColors.current.gold
    TimelineItemType.DIARY -> MaterialTheme.colorScheme.primary
    TimelineItemType.PHOTO, TimelineItemType.VIDEO -> LocalLifeOSSemanticColors.current.info
    TimelineItemType.AUDIO -> MaterialTheme.colorScheme.secondary
    TimelineItemType.SNAP -> MaterialTheme.colorScheme.primary
}

fun timelineTypeLabel(type: TimelineItemType): String = when (type) {
    TimelineItemType.TASK_COMPLETED -> "Task"
    TimelineItemType.HABIT_COMPLETED -> "Habit"
    TimelineItemType.EXPENSE -> "Expense"
    TimelineItemType.DIARY -> "Diary"
    TimelineItemType.PHOTO -> "Photo"
    TimelineItemType.VIDEO -> "Video"
    TimelineItemType.AUDIO -> "Voice note"
    TimelineItemType.SNAP -> "Moment"
}

private fun TimelineItem.accessibilityLabel(): String = buildString {
    append(timelineTypeLabel(type))
    append(", ")
    append(title)
    append(" at ")
    append(DateTimeUtils.formatMinutes(timeMinutes))
    subtitle?.takeIf { it.isNotBlank() }?.let { append(", ").append(it) }
}

/**
 * Cleanly aligned dated section header separating days on the timeline.
 */
@Composable
fun LifeOSDateHeader(
    label: String,
    epochDay: Long,
    entryCount: Int,
    modifier: Modifier = Modifier
) {
    val date = DateTimeUtils.epochDayToLocalDate(epochDay)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 18.dp, bottom = 6.dp, start = 2.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = DateTimeUtils.formatDayOfWeek(date),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        ) {
            Text(
                text = if (entryCount == 1) "1 entry" else "$entryCount entries",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}
