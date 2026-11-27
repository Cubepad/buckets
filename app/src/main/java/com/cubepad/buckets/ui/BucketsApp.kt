package com.cubepad.buckets.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cubepad.buckets.R
import com.cubepad.buckets.ui.about.AboutRoute
import com.cubepad.buckets.ui.categories.CategoriesRoute
import com.cubepad.buckets.ui.components.TooltipIconButton
import com.cubepad.buckets.ui.history.HistoryRoute
import com.cubepad.buckets.ui.navigation.Screen
import com.cubepad.buckets.ui.navigation.TopLevelDestination
import com.cubepad.buckets.ui.scoreboard.ScoreboardRoute
import com.cubepad.buckets.ui.settings.AppearanceSettingsRoute
import com.cubepad.buckets.ui.settings.DataSettingsRoute
import com.cubepad.buckets.ui.settings.GameplaySettingsRoute
import com.cubepad.buckets.ui.settings.HapticsSettingsRoute
import com.cubepad.buckets.ui.settings.SettingsRoute
import com.cubepad.buckets.ui.settings.TeamNamesSettingsRoute

/** From this width the bottom bar becomes a navigation rail (M3 "medium" window class). */
private val RailBreakpoint = 600.dp

/** From this width the rail starts expanded (M3 "large" window class). */
private val ExpandedRailBreakpoint = 1200.dp

/**
 * Adaptive app shell.
 * - Compact windows: expressive short navigation bar at the bottom, hidden on pushed screens (Settings, About).
 * - Medium and wider (tablets, foldables, phones in landscape): wide navigation rail on the start edge. The menu
 *   button expands it to show labels next to the icons (starts expanded on large windows). The rail stays visible
 *   on pushed screens, with the tab they were opened from still selected.
 */
@Composable
fun BucketsApp(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val tabAtDestination = TopLevelDestination.entries.firstOrNull { currentDestination.isOn(it.screen) }
    // The tab that owns the current screen, e.g. Scoreboard while Settings is open on top of it.
    var lastTab by rememberSaveable { mutableStateOf(TopLevelDestination.Scoreboard) }
    LaunchedEffect(tabAtDestination) { if (tabAtDestination != null) lastTab = tabAtDestination }
    val currentTab = tabAtDestination ?: lastTab
    val onTabRoot = tabAtDestination != null

    val windowWidth = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    val useRail = windowWidth >= RailBreakpoint
    // null = follow the window size; otherwise the user's own choice from the menu button.
    var railExpandedChoice by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val railExpanded = railExpandedChoice ?: (windowWidth >= ExpandedRailBreakpoint)

    val suiteType = when {
        !useRail -> NavigationSuiteType.ShortNavigationBarCompact
        railExpanded -> NavigationSuiteType.WideNavigationRailExpanded
        else -> NavigationSuiteType.WideNavigationRailCollapsed
    }

    val scaffoldState = rememberNavigationSuiteScaffoldState()
    val showNavigation = useRail || onTabRoot
    LaunchedEffect(showNavigation) {
        if (showNavigation) scaffoldState.show() else scaffoldState.hide()
    }

    NavigationSuiteScaffold(
        navigationItems = {
            TopLevelDestination.entries.forEach { tab ->
                val selected = tab == currentTab
                NavigationSuiteItem(
                    selected = selected,
                    onClick = { navController.navigateToTab(tab, alreadySelected = selected) },
                    icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = null) },
                    label = { Text(stringResource(tab.label)) },
                )
            }
        },
        navigationSuiteType = suiteType,
        state = scaffoldState,
        primaryActionContent = {
            if (useRail) {
                TooltipIconButton(
                    icon = if (railExpanded) Icons.AutoMirrored.Filled.MenuOpen else Icons.Filled.Menu,
                    label = stringResource(if (railExpanded) R.string.nav_collapse else R.string.nav_expand),
                    onClick = { railExpandedChoice = !railExpanded },
                )
            }
        },
        content = { BucketsNavHost(navController) },
    )
}

private fun NavDestination?.isOn(screen: Screen): Boolean =
    this?.hierarchy?.any { it.hasRoute(screen::class) } == true

private fun NavHostController.navigateToTab(tab: TopLevelDestination, alreadySelected: Boolean) {
    if (alreadySelected) {
        // Re-selecting the current tab returns to its root (e.g. closes Settings opened from Scoreboard).
        popBackStack(tab.screen, inclusive = false)
        return
    }
    navigate(tab.screen) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private typealias Enter = AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition
private typealias Exit = AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BucketsNavHost(navController: NavHostController) {
    val motion = MaterialTheme.motionScheme
    val spatial = motion.defaultSpatialSpec<IntOffset>()
    val effectsIn = motion.defaultEffectsSpec<Float>()
    val effectsOut = motion.fastEffectsSpec<Float>()

    // Pushed screens slide in from the end with expressive springs; predictive back scrubs the pop transition.
    val push: Enter = { slideInHorizontally(spatial) { it / 3 } + fadeIn(effectsIn) }
    val pushExit: Exit = { slideOutHorizontally(spatial) { -it / 6 } + fadeOut(effectsOut) }
    val popEnter: Enter = { slideInHorizontally(spatial) { -it / 6 } + fadeIn(effectsIn) }
    val popExit: Exit = { slideOutHorizontally(spatial) { it / 3 } + fadeOut(effectsOut) }

    NavHost(
        navController = navController,
        startDestination = Screen.Scoreboard,
        modifier = Modifier,
        // Switching tabs: fade-through.
        enterTransition = { fadeIn(effectsIn) },
        exitTransition = { if (targetIsTab()) fadeOut(effectsOut) else pushExit() },
        popEnterTransition = { if (initialIsTab()) fadeIn(effectsIn) else popEnter() },
        popExitTransition = { fadeOut(effectsOut) },
    ) {
        composable<Screen.Scoreboard> {
            ScoreboardRoute(
                onOpenSettings = { navController.navigate(Screen.Settings) },
                onOpenAbout = { navController.navigate(Screen.About) },
            )
        }
        composable<Screen.History> { HistoryRoute() }
        composable<Screen.Categories> { CategoriesRoute() }

        val back: () -> Unit = { navController.popBackStack() }
        pushed<Screen.Settings>(push, pushExit, popEnter, popExit) {
            SettingsRoute(onBack = back, onOpen = { navController.navigate(it) })
        }
        pushed<Screen.TeamNames>(push, pushExit, popEnter, popExit) { TeamNamesSettingsRoute(onBack = back) }
        pushed<Screen.Haptics>(push, pushExit, popEnter, popExit) { HapticsSettingsRoute(onBack = back) }
        pushed<Screen.Appearance>(push, pushExit, popEnter, popExit) { AppearanceSettingsRoute(onBack = back) }
        pushed<Screen.Gameplay>(push, pushExit, popEnter, popExit) { GameplaySettingsRoute(onBack = back) }
        pushed<Screen.Data>(push, pushExit, popEnter, popExit) { DataSettingsRoute(onBack = back) }
        pushed<Screen.About>(push, pushExit, popEnter, popExit) { AboutRoute(onBack = back) }
    }
}

/** A screen pushed over the tabs (Settings, About), with slide transitions. */
private inline fun <reified T : Any> NavGraphBuilder.pushed(
    noinline enter: Enter,
    noinline exit: Exit,
    noinline popEnter: Enter,
    noinline popExit: Exit,
    noinline content: @Composable () -> Unit,
) {
    composable<T>(
        enterTransition = enter,
        exitTransition = exit,
        popEnterTransition = popEnter,
        popExitTransition = popExit,
    ) { content() }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.targetIsTab(): Boolean =
    TopLevelDestination.entries.any { targetState.destination.isOn(it.screen) }

private fun AnimatedContentTransitionScope<NavBackStackEntry>.initialIsTab(): Boolean =
    TopLevelDestination.entries.any { initialState.destination.isOn(it.screen) }
