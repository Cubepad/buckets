package com.cubepad.buckets.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cubepad.buckets.ui.about.AboutRoute
import com.cubepad.buckets.ui.categories.CategoriesRoute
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

/**
 * App shell: the three RN tabs in an adaptive navigation suite (bottom bar on phones, rail on wide windows),
 * hidden on the pushed Settings/About screens, same as the RN stack-over-tabs layout.
 */
@Composable
fun BucketsApp(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val currentTab = TopLevelDestination.entries.firstOrNull { destination.isOn(it.screen) }
    val adaptiveType = NavigationSuiteScaffoldDefaults.navigationSuiteType(currentWindowAdaptiveInfo())

    NavigationSuiteScaffold(
        navigationItems = {
            TopLevelDestination.entries.forEach { tab ->
                val selected = tab == currentTab
                NavigationSuiteItem(
                    selected = selected,
                    onClick = { navController.navigateToTab(tab) },
                    icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = null) },
                    label = { Text(stringResource(tab.label)) },
                )
            }
        },
        navigationSuiteType = if (currentTab != null) adaptiveType else NavigationSuiteType.None,
        content = { BucketsNavHost(navController) },
    )
}

private fun NavDestination?.isOn(screen: Screen): Boolean =
    this?.hierarchy?.any { it.hasRoute(screen::class) } == true

private fun NavHostController.navigateToTab(tab: TopLevelDestination) {
    navigate(tab.screen) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BucketsNavHost(navController: NavHostController) {
    val motion = MaterialTheme.motionScheme
    val spatial = motion.defaultSpatialSpec<IntOffset>()
    val effectsIn = motion.defaultEffectsSpec<Float>()
    val effectsOut = motion.fastEffectsSpec<Float>()

    // Pushed screens slide in from the end with expressive springs; predictive back scrubs the pop transition.
    val push: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition =
        { slideInHorizontally(spatial) { it / 3 } + fadeIn(effectsIn) }
    val pushExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition =
        { slideOutHorizontally(spatial) { -it / 6 } + fadeOut(effectsOut) }
    val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition =
        { slideInHorizontally(spatial) { -it / 6 } + fadeIn(effectsIn) }
    val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition =
        { slideOutHorizontally(spatial) { it / 3 } + fadeOut(effectsOut) }

    NavHost(
        navController = navController,
        startDestination = Screen.Scoreboard,
        enterTransition = { fadeIn(effectsIn) },
        exitTransition = { fadeOut(effectsOut) },
        popEnterTransition = { fadeIn(effectsIn) },
        popExitTransition = { fadeOut(effectsOut) },
    ) {
        composable<Screen.Scoreboard>(
            exitTransition = { if (targetIsTab()) fadeOut(effectsOut) else pushExit() },
            popEnterTransition = { if (initialIsTab()) fadeIn(effectsIn) else popEnter() },
        ) {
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

private typealias Enter = AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition
private typealias Exit = AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition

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
