package com.lifeos.app.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lifeos.app.R
import com.lifeos.app.ui.components.LifeOSAmbientBackground
import com.lifeos.app.ui.components.LifeOSPrimaryButton
import com.lifeos.app.ui.components.LifeOSSecondaryButton
import com.lifeos.app.ui.theme.LifeOSRadius
import com.lifeos.app.ui.theme.LifeOSSpacing
import com.lifeos.app.ui.theme.LocalLifeOSSemanticColors

private data class OnboardingPage(
    val eyebrow: String,
    val title: String,
    val body: String,
    val icon: ImageVector
)

private val pages = listOf(
    OnboardingPage(
        eyebrow = "01 · Personal Sanctuary",
        title = "Welcome to LifeOS",
        body = "Track tasks, build lasting habits, watch your spending, and keep a daily journal — all unified in one calm space.",
        icon = Icons.Filled.Bolt
    ),
    OnboardingPage(
        eyebrow = "02 · Strictly Private",
        title = "Your life. Your device.",
        body = "Everything you record lives privately on this phone with zero accounts, zero cloud uploads, and zero tracking.",
        icon = Icons.Filled.Lock
    ),
    OnboardingPage(
        eyebrow = "03 · One Chronology",
        title = "Everything connects",
        body = "Completed tasks, habit streaks, expenses, and memories flow seamlessly into a single searchable Life timeline.",
        icon = Icons.Filled.Timeline
    ),
    OnboardingPage(
        eyebrow = "04 · Rich Capture",
        title = "Your voice, your moments",
        body = "Capture voice notes, photos, videos, and quick thoughts in a tap — archived cleanly and kept entirely yours.",
        icon = Icons.Filled.Mic
    ),
)

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    onRestoreBackup: () -> Unit = {},
    restoreStatus: String? = null
) {
    var pageIndex by remember { mutableIntStateOf(0) }
    val isLast = pageIndex == pages.lastIndex
    val scheme = MaterialTheme.colorScheme
    val semantic = LocalLifeOSSemanticColors.current

    LifeOSAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(scheme.secondary)
                    )
                    Text(
                        "LIFEOS",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.primary
                    )
                }
                if (!isLast) {
                    Text(
                        "Skip",
                        color = scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .clip(RoundedCornerShape(LifeOSRadius.pill))
                            .clickable { onFinish() }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("onboarding_skip_button")
                    )
                } else {
                    Spacer(Modifier.height(38.dp))
                }
            }

            Spacer(Modifier.height(18.dp))

            // Editorial Hero Artwork Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(LifeOSRadius.xlarge),
                        ambientColor = semantic.shadow.copy(alpha = 0.14f),
                        spotColor = semantic.shadow.copy(alpha = 0.20f)
                    )
                    .clip(RoundedCornerShape(LifeOSRadius.xlarge))
                    .border(1.dp, semantic.border, RoundedCornerShape(LifeOSRadius.xlarge))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_onboarding_hero),
                    contentDescription = "LifeOS calm editorial sanctuary illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0f to Color.Transparent,
                                    0.65f to Color.Transparent,
                                    1f to Color(0x55143B32)
                                )
                            )
                        )
                )
                // Active step emblem badge
                AnimatedContent(
                    targetState = pageIndex,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    label = "onboardingBadge"
                ) { idx ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(LifeOSRadius.pill))
                            .background(scheme.surface.copy(alpha = 0.94f))
                            .border(1.dp, semantic.border, RoundedCornerShape(LifeOSRadius.pill))
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            pages[idx].icon,
                            contentDescription = null,
                            tint = scheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            pages[idx].eyebrow,
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurface
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            AnimatedContent(
                targetState = pageIndex,
                transitionSpec = {
                    (slideInHorizontally(animationSpec = tween(280, easing = FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(260))) togetherWith
                        (slideOutHorizontally(animationSpec = tween(220)) { -it / 4 } + fadeOut(tween(200)))
                },
                label = "onboardingPage"
            ) { index ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        pages[index].title,
                        style = MaterialTheme.typography.displaySmall,
                        color = scheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        pages[index].body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // Animated Pill Progress Dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                pages.indices.forEach { i ->
                    val width by animateDpAsState(
                        targetValue = if (i == pageIndex) 28.dp else 8.dp,
                        animationSpec = tween(240),
                        label = "dotWidth"
                    )
                    Box(
                        Modifier
                            .height(8.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(
                                if (i == pageIndex) scheme.primary
                                else scheme.outlineVariant
                            )
                            .clickable { pageIndex = i }
                    )
                }
            }

            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(24.dp))

            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(LifeOSSpacing.sm)
            ) {
                LifeOSPrimaryButton(
                    text = if (isLast) "Begin your day" else "Continue",
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_next_button"),
                    onClick = { if (isLast) onFinish() else pageIndex++ }
                )
                LifeOSSecondaryButton(
                    text = "Restore a LifeOS backup",
                    icon = Icons.Filled.Backup,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_restore_button"),
                    onClick = onRestoreBackup
                )
                Text(
                    restoreStatus ?: "Encrypted local backup · stays strictly on your device",
                    color = if (restoreStatus?.startsWith("Restore failed") == true) {
                        scheme.error
                    } else {
                        scheme.onSurfaceVariant
                    },
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            }
        }
    }
}
