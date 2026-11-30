package com.lifeos.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lifeos.app.core.shortcuts.AppShortcut
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navigation
import com.lifeos.app.ui.components.LifeOSBottomBar
import com.lifeos.app.ui.ai.AiAction
import com.lifeos.app.ui.ai.AiAssistantScreen
import com.lifeos.app.ui.capture.AudioPlayerScreen
import com.lifeos.app.ui.capture.AudioRecorderScreen
import com.lifeos.app.ui.capture.CaptureHubScreen
import com.lifeos.app.ui.diary.DiaryCalendarScreen
import com.lifeos.app.ui.diary.DiaryCalendarViewModel
import com.lifeos.app.ui.diary.DiaryDetailScreen
import com.lifeos.app.ui.diary.DiaryHomeScreen2
import com.lifeos.app.ui.diary.DiaryInsightsScreen
import com.lifeos.app.ui.diary.DiaryInsightsViewModel
import com.lifeos.app.ui.diary.DiarySearchScreen
import com.lifeos.app.ui.diary.DiarySearchViewModel
import com.lifeos.app.ui.diary.DiaryTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.ui.expenses.ExpensesScreen
import com.lifeos.app.ui.habits.HabitDetailScreen
import com.lifeos.app.ui.habits.HabitEditorScreen
import com.lifeos.app.ui.habits.HabitsScreen
import com.lifeos.app.ui.home.HomeScreen
import com.lifeos.app.ui.life.LifeTimelineScreen
import com.lifeos.app.ui.profile.ProfileScreen
import com.lifeos.app.ui.search.GlobalSearchScreen
import com.lifeos.app.ui.security.AppLockSetupScreen
import com.lifeos.app.ui.settings.SettingsScreen
import com.lifeos.app.ui.snap.SnapScreen
import com.lifeos.app.ui.snap.SnapViewerScreen
import com.lifeos.app.ui.tasks.TasksScreen

/**
 * Whether the full-screen composer (New / Edit Memory) currently has the window.
 *
 * The composer is rendered as an in-place branch *inside* a destination
 * ([com.lifeos.app.ui.diary.DiaryHomeScreen2] and DiaryDetailScreen swap it in place),
 * so `LifeOSNavHost` can see the route but never "is the composer open". Without
 * this holder the bottom bar could only be hidden while the keyboard happened to
 * be up, which is why the editor competed with the navigation and lost ~100dp of
 * height every time the keyboard closed.
 *
 * One holder is created per `LifeOSNavHost` and provided to the whole tree, so
 * the read below invalidates only the Scaffold's slot — not the destinations.
 */
@Stable
class ComposerChromeState internal constructor() {
    var open by mutableStateOf(false)
}

val LocalComposerChrome = staticCompositionLocalOf<ComposerChromeState> { ComposerChromeState() }

/**
 * Declares that the calling composable is the full-screen composer and therefore
 * owns the whole window: [LifeOSNavHost] then keeps the bottom bar off and hands
 * the content no bottom padding, for as long as the composer stays composed —
 * with the keyboard up *and* with it down.
 *
 * Call this once from the composer itself, so both of its entry points (the Diary
 * list and the memory detail screen) are covered by construction. It changes no
 * navigation: Back still goes through the composer's existing `onDismiss`.
 */
@Composable
fun ComposerWindowOwner() {
    val chrome = LocalComposerChrome.current
    DisposableEffect(Unit) {
        chrome.open = true
        onDispose { chrome.open = false }
    }
}

/**
 * Route of the nested graph that owns the primary (bottom-navigation)
 * destinations. Keeping them inside one graph lets the bottom bar pop the
 * whole tab stack in a single hop (`popUpTo(rootGraph) { saveState = true }`)
 * without ever leaving duplicate tab destinations on the back stack.
 *
 * Child/secondary screens (Habit Detail, Expense, Diary, …) live OUTSIDE this
 * graph so they stack naturally on top of the active tab and Android's system
 * Back dismisses them one level at a time. See [ROOT_TABS_GRAPH].
 */
@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
fun LifeOSNavHost(
    pendingShortcut: AppShortcut? = null,
    onConsumeShortcut: () -> Unit = {}
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()

    LaunchedEffect(pendingShortcut) {
        val shortcut = pendingShortcut ?: return@LaunchedEffect
        when (shortcut) {
            AppShortcut.ADD_HABIT -> {
                navController.switchTab(Screen.Habits.route)
                navController.navigate(Screen.HabitEditor.createRoute(wizard = false)) {
                    launchSingleTop = true
                }
            }
            AppShortcut.OPEN_CAMERA -> {
                navController.navigate(Screen.Snap.route) {
                    launchSingleTop = true
                }
            }
            AppShortcut.CHECK_TIMELINE -> {
                navController.switchTab(Screen.Life.route)
            }
        }
        onConsumeShortcut()
    }

    // The Diary composer is the app's only full-screen text surface and it
    // consumes the window's bottom inset itself (see DiaryEditorScreen). While it is
    // open the bottom bar must not be composed and the content must be given no
    // bottom padding — otherwise the bar's height is subtracted from the
    // composer's box while the bar itself is also painted below the writing
    // surface, and the editor reads as a panel inside the navigation instead of
    // as a focused editing flow.
    //
    // With the composer closed — and on every other destination — the bar and the
    // Scaffold's padding are exactly what they were before.
    val chrome = LocalComposerChrome.current
    val route = backStackEntry?.destination?.route
    val composerOwnsWindow = chrome.open &&
        (route == Screen.Diary.route || route == Screen.DiaryDetail.route)

    // One rule, one place: the Diary composer owns the whole window while it is
    // open, and App Lock setup is a security flow that must not carry the
    // primary tab bar at all (see BottomBarVisibility.kt). Both are evaluated by
    // a pure function so the behaviour is unit-testable.
    val showBottomBar = shouldShowBottomBar(route, composerOwnsWindow)
    // Focused editors paint their own bars with navigationBarsPadding(), so they
    // must receive the full window height instead of a root-added inset.
    val routeOwnsBottomInset = ownsBottomInset(route, composerOwnsWindow)
    // The full-window flows that draw under the status bar apply
    // statusBarsPadding() themselves; the root must not add it a second time.
    val routeOwnsTopInset = ownsTopInset(route)

    CompositionLocalProvider(LocalComposerChrome provides chrome) {
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            bottomBar = { if (showBottomBar) LifeOSBottomBar(navController) }
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = ROOT_TABS_GRAPH,
                modifier = Modifier.padding(
                    top = if (routeOwnsTopInset) 0.dp else padding.calculateTopPadding(),
                    // Two different "no bottom bar" cases need two different
                    // numbers. A route that consumes the bottom inset itself
                    // (the Diary composer, the Habit editor) must not inherit
                    // the Scaffold's fallback gap, so it is zeroed explicitly.
                    // When a route merely *hides* the bar — App Lock setup — the
                    // Scaffold already reports the system navigation inset
                    // instead, which is exactly what that flow needs.
                    bottom = if (routeOwnsBottomInset) 0.dp else padding.calculateBottomPadding()
                )
            ) {
                navigation(startDestination = Screen.Home.route, route = ROOT_TABS_GRAPH) {
                    composable(Screen.Home.route) {
                        HomeScreen(
                            onOpenTasks = { navController.navigate(Screen.Tasks.route) { launchSingleTop = true } },
                            onOpenHabits = { navController.navigate(Screen.Habits.route) { launchSingleTop = true } },
                            onOpenExpenses = { navController.navigate(Screen.Expenses.route) { launchSingleTop = true } },
                            onOpenDiary = { navController.navigate(Screen.Diary.route) { launchSingleTop = true } },
                            onOpenTimeline = { navController.switchTab(Screen.Life.route) },
                            onOpenProfile = { navController.navigate(Screen.Profile.route) { launchSingleTop = true } },
                            onOpenSnap = { navController.navigate(Screen.Snap.route) { launchSingleTop = true } },
                            onOpenTimelineItem = { item ->
                                navController.navigate(routeForTimelineItem(item)) { launchSingleTop = true }
                            },
                            onOpenSearch = { navController.navigate(Screen.GlobalSearch.route) { launchSingleTop = true } },
                            onOpenAi = { navController.navigate(Screen.AiAssistant.route) { launchSingleTop = true } },
                            onOpenTranscribe = { navController.navigate(Screen.AudioTranscribe.route) { launchSingleTop = true } }
                        )
                    }

                    // ---- Primary tabs ------------------------------------------
                    // Home · Expenses · (Capture) · Habits · Life. Notes used to
                    // hold the second slot; the module is retired and Expenses
                    // took the place it left, so the tab now opens the real
                    // Expenses screen rather than pushing it on top of Home.
                    composable(Screen.Expenses.route) {
                        ExpensesScreen()
                    }
                    composable(Screen.Life.route) {
                        LifeTimelineScreen(
                            onOpenItem = { item ->
                                navController.navigate(routeForTimelineItem(item)) { launchSingleTop = true }
                            },
                            onOpenProfile = { navController.navigate(Screen.Profile.route) { launchSingleTop = true } },
                            onOpenSearch = { navController.navigate(Screen.GlobalSearch.route) { launchSingleTop = true } }
                        )
                    }
                    // Habits is a permanent root tab. Detail and editor stack
                    // above it outside the graph so Back returns with the tab's
                    // selected date and scroll state intact.
                    composable(Screen.Habits.route) {
                        HabitsScreen(
                            onOpenHabit = { habitId ->
                                navController.navigate(Screen.HabitDetail.createRoute(habitId)) { launchSingleTop = true }
                            },
                            onAddHabit = { wizard ->
                                navController.navigate(Screen.HabitEditor.createRoute(wizard = wizard)) { launchSingleTop = true }
                            },
                            onEditHabit = { habitId ->
                                navController.navigate(Screen.HabitEditor.createRoute(habitId = habitId)) { launchSingleTop = true }
                            }
                        )
                    }
                }

                // Profile left the bottom bar but remains a first-class stacked
                // destination, reachable from the Home avatar and Settings.
                composable(Screen.Profile.route) {
                    ProfileScreen(
                        onOpenSettings = { navController.navigate(Screen.Settings.route) { launchSingleTop = true } },
                        onOpenAppLock = { navController.navigate(Screen.AppLockSetup.route) { launchSingleTop = true } }
                    )
                }

                // ---- Track modules (stacked above the tabs) ----------------
                composable(Screen.Tasks.route) { TasksScreen() }

                // The literal editor route MUST be declared before
                // `habits/{habitId}`, otherwise the detail pattern would swallow it.
                composable(
                    Screen.HabitEditor.route,
                    arguments = listOf(
                        navArgument("habitId") { type = NavType.StringType; defaultValue = "" },
                        navArgument("wizard") { type = NavType.BoolType; defaultValue = false }
                    )
                ) { entry ->
                    val habitId = entry.arguments?.getString("habitId").orEmpty().takeIf { it.isNotBlank() }
                    val wizard = entry.arguments?.getBoolean("wizard") ?: false
                    HabitEditorScreen(
                        habitId = habitId,
                        startWithWizard = wizard,
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }

                // ---- Redesign additions ------------------------------------
                composable(Screen.Capture.route) {
                    CaptureHubScreen(
                        onClose = { navController.popBackStack() },
                        onOpenCamera = { navController.navigate(Screen.Snap.route) { launchSingleTop = true } },
                        onOpenAudio = { navController.navigate(Screen.AudioCapture.route) { launchSingleTop = true } },
                        onOpenTranscribe = { navController.navigate(Screen.AudioTranscribe.route) { launchSingleTop = true } }
                    )
                }

                // ---- Voice: record, transcribe with Gemini, and play back ----
                composable(Screen.AudioCapture.route) {
                    AudioRecorderScreen(
                        autoTranscribe = false,
                        onClose = { navController.popBackStack() },
                        onSaved = { captureId ->
                            navController.popBackStack(Screen.Capture.route, inclusive = true)
                            navController.navigate(Screen.AudioPlayer.createRoute(captureId)) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
                composable(Screen.AudioTranscribe.route) {
                    AudioRecorderScreen(
                        autoTranscribe = true,
                        onClose = { navController.popBackStack() },
                        onSaved = { captureId ->
                            navController.popBackStack(Screen.Capture.route, inclusive = true)
                            navController.navigate(Screen.AudioPlayer.createRoute(captureId)) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
                composable(
                    Screen.AudioPlayer.route,
                    arguments = listOf(navArgument("captureId") { type = NavType.StringType })
                ) { entry ->
                    AudioPlayerScreen(
                        captureId = entry.arguments?.getString("captureId").orEmpty(),
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Screen.GlobalSearch.route) {
                    GlobalSearchScreen(
                        onBack = { navController.popBackStack() },
                        onOpenDiary = { entryId -> navController.navigate(Screen.DiaryDetail.createRoute(entryId)) { launchSingleTop = true } },
                        onOpenCapture = { captureId -> navController.navigate(Screen.SnapView.createRoute(captureId)) { launchSingleTop = true } }
                    )
                }
                composable(Screen.AiAssistant.route) {
                    AiAssistantScreen(
                        onBack = { navController.popBackStack() },
                        onAction = { action ->
                            val route = when (action) {
                                AiAction.LIFE -> Screen.Life.route
                                AiAction.DIARY -> Screen.Diary.route
                                AiAction.TASKS -> Screen.Tasks.route
                                AiAction.HABITS -> Screen.Habits.route
                                AiAction.EXPENSES -> Screen.Expenses.route
                                AiAction.SEARCH -> Screen.GlobalSearch.route
                            }
                            navController.navigate(route) { launchSingleTop = true }
                        }
                    )
                }

                composable(
                    Screen.HabitDetail.route,
                    arguments = listOf(navArgument("habitId") { type = NavType.StringType })
                ) { entry ->
                    val habitId = entry.arguments?.getString("habitId").orEmpty()
                    HabitDetailScreen(
                        habitId = habitId,
                        onBack = { navController.popBackStack() },
                        onEdit = {
                            navController.navigate(Screen.HabitEditor.createRoute(habitId = habitId)) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
                composable(Screen.Diary.route) {
                    DiaryTheme {
                        DiaryHomeScreen2(
                            onBack = { navController.popBackStack() },
                            onOpenEntry = { entryId -> navController.navigate(Screen.DiaryDetail.createRoute(entryId)) { launchSingleTop = true } },
                            onOpenSearch = { navController.navigate(Screen.DiarySearch.route) { launchSingleTop = true } },
                            onOpenCalendar = { navController.navigate(Screen.DiaryCalendar.route) { launchSingleTop = true } },
                            onOpenInsights = { navController.navigate(Screen.DiaryInsights.route) { launchSingleTop = true } }
                        )
                    }
                }

                // Each of these owns its own ViewModel, created through the same
                // manual ServiceLocator as every other screen. Reading the locator
                // inside the destination's own composable (rather than hoisting
                // the ViewModels up here) is what scopes them to the back-stack
                // entry: popping the screen discards its state, which is what you
                // want of a search — leaving would not expect the old query to be
                // sitting there when you came back.
                composable(Screen.DiarySearch.route) {
                    val locator = LocalServiceLocator.current
                    val searchViewModel: DiarySearchViewModel = viewModel(
                        factory = LambdaViewModelFactory {
                            DiarySearchViewModel(locator.searchDiaryEntriesUseCase)
                        }
                    )
                    val searchState by searchViewModel.state.collectAsStateWithLifecycle()
                    DiaryTheme {
                        DiarySearchScreen(
                            state = searchState,
                            onQueryChange = searchViewModel::onQueryChange,
                            onMoodFilterChange = searchViewModel::onMoodFilterChange,
                            onSubmit = searchViewModel::onSubmit,
                            onClearQuery = searchViewModel::onClearQuery,
                            onBack = { navController.popBackStack() },
                            onOpenEntry = { entryId ->
                                navController.navigate(Screen.DiaryDetail.createRoute(entryId)) { launchSingleTop = true }
                            }
                        )
                    }
                }

                composable(Screen.DiaryCalendar.route) {
                    val locator = LocalServiceLocator.current
                    val calendarViewModel: DiaryCalendarViewModel = viewModel(
                        factory = LambdaViewModelFactory {
                            DiaryCalendarViewModel(locator.getDiaryCalendarUseCase)
                        }
                    )
                    val calendarState by calendarViewModel.state.collectAsStateWithLifecycle()
                    DiaryTheme {
                        DiaryCalendarScreen(
                            state = calendarState,
                            onSelectDay = calendarViewModel::selectDay,
                            onPreviousMonth = calendarViewModel::previousMonth,
                            onNextMonth = calendarViewModel::nextMonth,
                            onBack = { navController.popBackStack() },
                            onOpenEntry = { entryId ->
                                navController.navigate(Screen.DiaryDetail.createRoute(entryId)) { launchSingleTop = true }
                            }
                        )
                    }
                }

                composable(Screen.DiaryInsights.route) {
                    val locator = LocalServiceLocator.current
                    val insightsViewModel: DiaryInsightsViewModel = viewModel(
                        factory = LambdaViewModelFactory {
                            DiaryInsightsViewModel(locator.getDiaryInsightsUseCase)
                        }
                    )
                    val insightsState by insightsViewModel.state.collectAsStateWithLifecycle()
                    DiaryTheme {
                        DiaryInsightsScreen(
                            state = insightsState,
                            onBack = { navController.popBackStack() },
                            onReload = insightsViewModel::reload
                        )
                    }
                }
                composable(
                    Screen.DiaryDetail.route,
                    arguments = listOf(navArgument("entryId") { type = NavType.StringType })
                ) { entry ->
                    val entryId = entry.arguments?.getString("entryId").orEmpty()
                    DiaryTheme {
                        DiaryDetailScreen(
                            entryId = entryId,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
                composable(Screen.Settings.route) {
                    SettingsScreen(
                        onOpenAppLockSetup = { navController.navigate(Screen.AppLockSetup.route) { launchSingleTop = true } },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Screen.AppLockSetup.route) {
                    AppLockSetupScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.Snap.route) {
                    SnapScreen(
                        onClose = { navController.popBackStack() },
                        onPosted = {
                            // Land the user on the Life timeline so the snap they
                            // just took is the first thing they see land.
                            navController.popBackStack()
                            navController.switchTab(Screen.Life.route)
                        }
                    )
                }
                composable(
                    Screen.SnapView.route,
                    arguments = listOf(navArgument("captureId") { type = NavType.StringType })
                ) { entry ->
                    val captureId = entry.arguments?.getString("captureId").orEmpty()
                    SnapViewerScreen(captureId = captureId, onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
