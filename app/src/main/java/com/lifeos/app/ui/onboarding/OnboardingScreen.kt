package com.lifeos.app.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lifeos.app.R
import com.lifeos.app.ui.components.LifeOSAmbientBackground
import com.lifeos.app.ui.components.LifeOSPrimaryButton
import com.lifeos.app.ui.components.LifeOSSecondaryButton
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import com.lifeos.app.ui.theme.LifeOSRadius
import com.lifeos.app.ui.theme.LifeOSSpacing
import com.lifeos.app.ui.theme.LocalLifeOSSemanticColors
import kotlinx.coroutines.launch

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
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pages.size })
    val coroutineScope = rememberCoroutineScope()
    val currentPage = pagerState.currentPage
    val isLast = currentPage == pages.lastIndex
    val scheme = MaterialTheme.colorScheme
    val semantic = LocalLifeOSSemanticColors.current

    LifeOSAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header: brand + step counter / Back / Skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (currentPage > 0) {
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage((currentPage - 1).coerceAtLeast(0))
                                }
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Previous step",
                                tint = scheme.onBackground
                            )
                        }
                    } else {
                        Box(
                            Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(scheme.primary)
                        )
                    }
                    Text(
                        text = "LifeOS",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onBackground
                    )
                }

                if (!isLast) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(LifeOSRadius.pill))
                            .clickable { onFinish() }
                            .padding(horizontal = 14.dp)
                            .testTag("onboarding_skip_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Skip",
                            color = scheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else {
                    Text(
                        text = "${currentPage + 1} / ${pages.size}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = LifeOSMonoFamily),
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }

            // Swipeable 4-page Onboarding Pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("onboarding_pager")
            ) { pageIdx ->
                val page = pages[pageIdx]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Editorial Hero Artwork Card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .aspectRatio(4f / 3f)
                            .shadow(
                                elevation = 10.dp,
                                shape = RoundedCornerShape(LifeOSRadius.xlarge),
                                ambientColor = semantic.shadow.copy(alpha = 0.14f),
                                spotColor = semantic.shadow.copy(alpha = 0.20f)
                            )
                            .clip(RoundedCornerShape(LifeOSRadius.xlarge))
                            .border(1.dp, semantic.border, RoundedCornerShape(LifeOSRadius.xlarge))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_onboarding_hero),
                            contentDescription = "LifeOS personal sanctuary illustration",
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
                                            0.62f to Color.Transparent,
                                            1f to Color(0x660F172A)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp)
                                .clip(RoundedCornerShape(LifeOSRadius.pill))
                                .background(scheme.surface.copy(alpha = 0.94f))
                                .border(1.dp, semantic.border, RoundedCornerShape(LifeOSRadius.pill))
                                .padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = page.icon,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = page.eyebrow,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.onSurface
                            )
                        }
                    }

                    Spacer(Modifier.height(26.dp))

                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = page.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }

            // Interactive 4-Dot Progress Indicator (synced with swipe, Next button & direct dot tap)
            Row(
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .testTag("onboarding_dots_row"),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                pages.indices.forEach { i ->
                    val isSelected = i == currentPage
                    val dotWidth by animateDpAsState(
                        targetValue = if (isSelected) 28.dp else 9.dp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "onboardingDotWidth_$i"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            scheme.primary
                        } else {
                            scheme.outlineVariant
                        },
                        animationSpec = tween(220),
                        label = "onboardingDotColor_$i"
                    )
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 36.dp, minHeight = 40.dp)
                            .clip(CircleShape)
                            .semantics {
                                role = Role.Tab
                                selected = isSelected
                                contentDescription = "Step ${i + 1} of ${pages.size}"
                            }
                            .clickable {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(i)
                                }
                            }
                            .testTag("onboarding_dot_$i"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .height(9.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Pinned Bottom Action Controls
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(LifeOSSpacing.sm)
            ) {
                LifeOSPrimaryButton(
                    text = if (isLast) "Get Started" else "Next",
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_next_button"),
                    onClick = {
                        if (isLast) {
                            onFinish()
                        } else {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage((currentPage + 1).coerceAtMost(pages.lastIndex))
                            }
                        }
                    }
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
                    text = restoreStatus ?: "Encrypted local backup · stays strictly on your device",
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
