package com.cubepad.buckets.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.lifecycle.Lifecycle
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalWideNavigationRail
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailState
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cubepad.buckets.R
import com.cubepad.buckets.ui.about.AboutRoute
import com.cubepad.buckets.ui.about.LicensesScreen
import com.cubepad.buckets.ui.adaptive.WidthClass
import com.cubepad.buckets.ui.adaptive.rememberWindowWidthClass
import com.cubepad.buckets.ui.categories.CategoriesRoute
import com.cubepad.buckets.ui.components.TooltipIconButton
import com.cubepad.buckets.ui.history.HistoryRoute
import com.cubepad.buckets.ui.navigation.Screen
import com.cubepad.buckets.ui.navigation.TopLevelDestination
import com.cubepad.buckets.ui.scoreboard.ScoreboardRoute
import com.cubepad.buckets.ui.settings.SettingsRoute
import kotlinx.coroutines.launch

/**
 * Adaptive app shell built on the Material 3 Expressive navigation components:
 * - Compact (< 600dp, phones): [ShortNavigationBar] at the bottom, hidden on pushed screens (Settings, About).
 * - Medium (600–839dp, small tablets, split screen, phone landscape): collapsed [ModalWideNavigationRail]. The menu
 *   button expands it as a modal overlay, so content isn't squeezed.
 * - Expanded (≥ 840dp, tablets, desktop): inline [WideNavigationRail] that expands and pushes content aside.
 *   It starts expanded on large windows (≥ 1200dp); the user's choice is remembered.
 * The rail stays visible on pushed screens, with the tab they belong to still selected.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
    val onTabSelected: (TopLevelDestination) -> Unit = { tab ->
        // Leaving a pushed screen (Settings, About) via the rail: close it first, so it isn't saved into the tab's
        // state and restored on top of the tab later (that made Home unreachable on tablets).
        if (!onTabRoot) navController.popBackStack(currentTab.screen, inclusive = false)
        navController.navigateToTab(tab, alreadySelected = tab == currentTab)
    }

    val widthClass = rememberWindowWidthClass()
    when (widthClass) {
        WidthClass.Compact -> Column(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .weight(1f)
                    .then(
                        if (onTabRoot) Modifier.consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)) else Modifier,
                    ),
            ) { BucketsNavHost(navController) }
            AnimatedVisibility(visible = onTabRoot, enter = expandVertically(), exit = shrinkVertically()) {
                ShortNavigationBar {
                    TopLevelDestination.entries.forEach { tab ->
                        val selected = tab == currentTab
                        ShortNavigationBarItem(
                            selected = selected,
                            onClick = { onTabSelected(tab) },
                            icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = null) },
                            label = { Text(stringResource(tab.label)) },
                        )
                    }
                }
            }
        }

        WidthClass.Medium, WidthClass.Expanded, WidthClass.Large -> {
            val modal = widthClass == WidthClass.Medium
            // null = follow the window size; otherwise the user's own choice (inline rail only).
            var expandedChoice by rememberSaveable { mutableStateOf<Boolean?>(null) }
            val startExpanded = !modal && (expandedChoice ?: (widthClass == WidthClass.Large))
            val railState = rememberWideNavigationRailState(
                if (startExpanded) WideNavigationRailValue.Expanded else WideNavigationRailValue.Collapsed,
            )
            if (!modal) {
                LaunchedEffect(railState) {
                    snapshotFlow { railState.targetValue }.collect { value ->
                        expandedChoice = value == WideNavigationRailValue.Expanded
                    }
                }
            }
            val scope = rememberCoroutineScope()
            val header: @Composable () -> Unit = { RailMenuButton(railState) }
            val items: @Composable () -> Unit = {
                val expanded = railState.targetValue == WideNavigationRailValue.Expanded
                TopLevelDestination.entries.forEach { tab ->
                    val selected = tab == currentTab
                    WideNavigationRailItem(
                        railExpanded = expanded,
                        selected = selected,
                        onClick = {
                            onTabSelected(tab)
                            // The modal rail closes after a choice, like a drawer.
                            if (modal) scope.launch { railState.collapse() }
                        },
                        icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = null) },
                        label = { Text(stringResource(tab.label)) },
                    )
                }
            }
            Row(Modifier.fillMaxSize()) {
                if (modal) {
                    ModalWideNavigationRail(
                        state = railState,
                        expandedHeaderTopPadding = 64.dp,
                        header = header,
                        content = items,
                    )
                } else {
                    WideNavigationRail(state = railState, header = header, content = items)
                }
                // The rail handles the start-edge insets.
                Box(
                    Modifier
                        .weight(1f)
                        .consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Start)),
                ) { BucketsNavHost(navController) }
            }
        }
    }
}

/** Header button that expands / collapses the rail, with a tooltip and an accessible state. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RailMenuButton(state: WideNavigationRailState) {
    val scope = rememberCoroutineScope()
    val expanded = state.targetValue == WideNavigationRailValue.Expanded
    val label = stringResource(if (expanded) R.string.nav_collapse else R.string.nav_expand)
    val stateText = stringResource(if (state.currentValue == WideNavigationRailValue.Expanded) R.string.nav_expanded else R.string.nav_collapsed)
    TooltipIconButton(
        icon = if (expanded) Icons.AutoMirrored.Filled.MenuOpen else Icons.Filled.Menu,
        label = label,
        onClick = { scope.launch { if (expanded) state.collapse() else state.expand() } },
        modifier = Modifier.padding(start = 24.dp).semantics { stateDescription = stateText },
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

/*
 * Motion. Tweens (not springs) on purpose: Navigation Compose *seeks* these transitions with the predictive back
 * gesture, and only duration-based specs seek cleanly.
 *
 * - Between nav-bar tabs (in either direction, including Back from History/Categories to Scoreboard): Material
 *   fade-through. Tabs are peers, so no spatial or "shrink away" motion.
 * - Opening Settings / About: Material shared axis X (forward).
 * - Back from Settings / About: the Android "full screen surfaces" predictive back pattern
 *   (developer.android.com/design/ui/mobile/guides/patterns/predictive-back): the current screen scales 100% -> 90% and
 *   is fully faded out by 35% of the gesture; from 35% the previous screen fades in while scaling 110% -> 100%. Progress
 *   runs through the SystemUI back interpolator (0.1, 0.1, 0, 1). Cancelling seeks back to the start.
 */
private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val BackEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)
private const val BackMillis = 450
private const val BackFadeMillis = (BackMillis * 0.35f).toInt()
private const val TabMillis = 300

private val tabEnter: Enter = {
    fadeIn(tween(TabMillis - 90, delayMillis = 90, easing = LinearOutSlowInEasing)) +
        scaleIn(tween(TabMillis - 90, delayMillis = 90, easing = LinearOutSlowInEasing), initialScale = 0.92f)
}
private val tabExit: Exit = { fadeOut(tween(90, easing = FastOutLinearInEasing)) }
private val push: Enter = {
    slideInHorizontally(tween(400, easing = Emphasized)) { it / 5 } + fadeIn(tween(250, delayMillis = 50))
}
private val pushExit: Exit = {
    slideOutHorizontally(tween(400, easing = Emphasized)) { -it / 10 } + fadeOut(tween(150))
}
private val backExit: Exit = {
    scaleOut(tween(BackMillis, easing = BackEasing), targetScale = 0.9f) +
        fadeOut(tween(BackFadeMillis, easing = LinearEasing))
}
private val backEnter: Enter = {
    scaleIn(tween(BackMillis, easing = BackEasing), initialScale = 1.1f) +
        fadeIn(tween(BackMillis - BackFadeMillis, delayMillis = BackFadeMillis, easing = LinearEasing))
}

@Composable
private fun BucketsNavHost(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = Screen.Scoreboard,
        enterTransition = { if (initialIsTab() && targetIsTab()) tabEnter() else push() },
        exitTransition = { if (initialIsTab() && targetIsTab()) tabExit() else pushExit() },
        popEnterTransition = { if (initialIsTab() && targetIsTab()) tabEnter() else backEnter() },
        popExitTransition = { if (initialIsTab() && targetIsTab()) tabExit() else backExit() },
        // Used while a back gesture is in progress (Navigation 2.10 otherwise shrinks the page into a floating card,
        // which isn't the platform pattern). Same motion as a button back, scrubbed by the gesture.
        predictivePopEnterTransition = { _ -> if (initialIsTab() && targetIsTab()) tabEnter() else backEnter() },
        predictivePopExitTransition = { _ -> if (initialIsTab() && targetIsTab()) tabExit() else backExit() },
    ) {
        composable<Screen.Scoreboard> {
            ScoreboardRoute(
                onOpenSettings = { navController.navigate(Screen.Settings) { launchSingleTop = true } },
                onOpenAbout = { navController.navigate(Screen.About) { launchSingleTop = true } },
            )
        }
        composable<Screen.History> { HistoryRoute() }
        composable<Screen.Categories> { CategoriesRoute() }

        // Ignore a second tap while the pop animation runs (it would pop the Scoreboard too and leave a blank screen).
        val back: () -> Unit = {
            if (navController.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
                navController.popBackStack()
            }
        }
        val openLicenses: () -> Unit = { navController.navigate(Screen.Licenses) { launchSingleTop = true } }
        composable<Screen.Settings> {
            SettingsRoute(
                onBack = back,
                onOpenAbout = { navController.navigate(Screen.About) { launchSingleTop = true } },
                onOpenLicenses = openLicenses,
            )
        }
        composable<Screen.About> { AboutRoute(onBack = back, onOpenLicenses = openLicenses) }
        composable<Screen.Licenses> { LicensesScreen(onBack = back) }
    }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.targetIsTab(): Boolean =
    TopLevelDestination.entries.any { targetState.destination.isOn(it.screen) }

private fun AnimatedContentTransitionScope<NavBackStackEntry>.initialIsTab(): Boolean =
    TopLevelDestination.entries.any { initialState.destination.isOn(it.screen) }
