package com.lifeos.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lifeos.app.domain.usecase.DayCheck
import java.time.LocalDate

@Composable
fun LifeOSWeeklyRhythm(
    days: List<DayCheck>,
    modifier: Modifier = Modifier,
    dotSize: Dp = 32.dp
) {
    if (days.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "Weekly rhythm: ${days.count { it.isDone }} of 7 days complete"
            },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        days.forEach { day ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clearAndSetSemantics { }
            ) {
                Text(
                    weekdayLetter(day.epochDay),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium,
                    color = if (day.isToday) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Spacer(Modifier.height(7.dp))
                Box(
                    Modifier
                        .size(dotSize)
                        .clip(CircleShape)
                        .background(
                            when {
                                day.isDone -> MaterialTheme.colorScheme.primary
                                day.isToday -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            }
                        )
                        .then(
                            if (day.isToday && !day.isDone) {
                                Modifier.border(1.5.dp, MaterialTheme.colorScheme.secondary, CircleShape)
                            } else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        day.isDone -> Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(dotSize * 0.50f)
                        )
                        day.isToday -> Box(
                            Modifier
                                .size(dotSize * 0.22f)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                        else -> Box(
                            Modifier
                                .size(dotSize * 0.16f)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                    }
                }
            }
        }
    }
}

fun weekdayLetter(epochDay: Long): String =
    "MTWTFSS"[LocalDate.ofEpochDay(epochDay).dayOfWeek.value - 1].toString()
