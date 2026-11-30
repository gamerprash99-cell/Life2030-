package com.lifeos.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.lifeos.app.ui.navigation.ROOT_TABS_GRAPH
import com.lifeos.app.ui.navigation.Screen
import com.lifeos.app.ui.navigation.switchTab
import com.lifeos.app.ui.theme.LifeOSElevation
import com.lifeos.app.ui.theme.LifeOSRadius
import com.lifeos.app.ui.theme.LocalLifeOSSemanticColors

data class BottomNavItem(
    val screen: Screen,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

internal val bottomNavItems = listOf(
    BottomNavItem(Screen.Home, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavItem(Screen.Expenses, "Expenses", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    BottomNavItem(Screen.Habits, "Habits", Icons.Filled.LocalFireDepartment, Icons.Outlined.LocalFireDepartment),
    BottomNavItem(Screen.Life, "Life", Icons.Filled.Timeline, Icons.Outlined.Timeline)
)

@Composable
fun LifeOSBottomBar(navController: NavHostController) {
    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    val isOnTab = destination?.hierarchy?.any { it.route == ROOT_TABS_GRAPH } == true

    val dockShape = RoundedCornerShape(LifeOSRadius.xlarge)
    val centerAfterIndex = bottomNavItems.size / 2 - 1

    Surface(color = Color.Transparent) {
        Box(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        shape = dockShape,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        elevation = 10.dp
                    )
                    .border(1.dp, LocalLifeOSSemanticColors.current.border, dockShape)
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                bottomNavItems.forEachIndexed { index, item ->
                    val selected = destination?.hierarchy?.any { it.route == item.screen.route } == true
                    BottomNavEntry(
                        item = item,
                        selected = selected,
                        onClick = {
                            if (isOnTab) {
                                navController.switchTab(item.screen.route)
                            } else if (!navController.popBackStack(item.screen.route, false)) {
                                navController.navigate(item.screen.route) { launchSingleTop = true }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bottom_nav_${item.label.lowercase()}")
                    )

                    if (index == centerAfterIndex) {
                        CaptureCenterButton(
                            onClick = { navController.navigate(Screen.Capture.route) { launchSingleTop = true } },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bottom_nav_capture")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomNavEntry(
    item: BottomNavItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(stiffness = 500f),
        label = "bottomNavColor"
    )
    val pillBg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f) else Color.Transparent,
        animationSpec = spring(stiffness = 500f),
        label = "bottomNavBg"
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressedScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = 900f),
        label = "bottomNavPress"
    )
    val entryShape = RoundedCornerShape(LifeOSRadius.large)

    Column(
        modifier = modifier
            .scale(pressedScale)
            .clip(entryShape)
            .background(if (pressed && !selected) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f) else pillBg)
            .then(
                if (selected) Modifier.border(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f), entryShape)
                else Modifier
            )
            .semantics {
                this.role = Role.Tab
                this.selected = selected
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .defaultMinSize(minHeight = 54.dp)
            .padding(horizontal = 4.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            if (selected) item.selectedIcon else item.unselectedIcon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(21.dp)
        )
        Text(
            item.label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CaptureCenterButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressedScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(stiffness = 900f),
        label = "captureCenterPress"
    )
    Box(
        modifier = modifier.defaultMinSize(minHeight = 54.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(50.dp)
                .scale(pressedScale)
                .shadow(
                    elevation = LifeOSElevation.floating,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = LocalLifeOSSemanticColors.current.shadow.copy(alpha = 0.16f),
                    spotColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.32f)
                )
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondary)
                .border(1.5.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                .semantics {
                    role = Role.Button
                    contentDescription = "Open capture"
                }
                .clickable(interactionSource = interaction, indication = null, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Add,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}
