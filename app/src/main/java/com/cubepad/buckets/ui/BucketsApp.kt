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
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.clip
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
 * Motion. Tweens (not springs) on purpose: predictive back *scrubs* these transitions with the gesture, and only
 * duration-based specs seek cleanly.
 * - Tabs: Material fade-through (old fades out fast, new fades in and scales up slightly).
 * - Pushed screens (Settings, About): shared-axis X forward; back = Material predictive back (the screen scales
 *   down and fades while the previous one fades in behind it).
 */
private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private const val BackMillis = 350
private val tabEnter: Enter = {
    fadeIn(tween(210, delayMillis = 90, easing = LinearOutSlowInEasing)) +
        scaleIn(tween(210, delayMillis = 90, easing = LinearOutSlowInEasing), initialScale = 0.92f)
}
private val tabExit: Exit = { fadeOut(tween(90, easing = FastOutLinearInEasing)) }
private val push: Enter = {
    slideInHorizontally(tween(400, easing = Emphasized)) { it / 4 } + fadeIn(tween(250, delayMillis = 50))
}
private val pushExit: Exit = {
    slideOutHorizontally(tween(400, easing = Emphasized)) { -it / 10 } + fadeOut(tween(200))
}
// Predictive back (Material pattern): the page you're leaving shrinks to 90% with rounded corners (see PageFrame) and
// stays opaque until the very end of the gesture; the previous screen sits behind it, growing back from 95%.
private val popEnter: Enter = {
    fadeIn(tween(BackMillis, easing = LinearEasing), initialAlpha = 0.6f) +
        scaleIn(tween(BackMillis, easing = LinearEasing), initialScale = 0.95f)
}
private val popExit: Exit = {
    scaleOut(tween(BackMillis, easing = LinearEasing), targetScale = 0.9f) +
        fadeOut(
            keyframes {
                durationMillis = BackMillis
                1f at (BackMillis * 0.8f).toInt()
                0f at BackMillis
            },
        )
}

@Composable
private fun BucketsNavHost(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = Screen.Scoreboard,
        enterTransition = { if (initialIsTab() && targetIsTab()) tabEnter() else push() },
        exitTransition = { if (targetIsTab()) tabExit() else pushExit() },
        // Every back (including from History/Categories to Scoreboard) uses the predictive-back pattern.
        popEnterTransition = { popEnter() },
        popExitTransition = { popExit() },
    ) {
        composable<Screen.Scoreboard> {
            PageFrame {
                ScoreboardRoute(
                    onOpenSettings = { navController.navigate(Screen.Settings) },
                    onOpenAbout = { navController.navigate(Screen.About) },
                )
            }
        }
        composable<Screen.History> { PageFrame { HistoryRoute() } }
        composable<Screen.Categories> { PageFrame { CategoriesRoute() } }

        val back: () -> Unit = { navController.popBackStack() }
        composable<Screen.Settings> {
            PageFrame { SettingsRoute(onBack = back, onOpenAbout = { navController.navigate(Screen.About) }) }
        }
        composable<Screen.About> { PageFrame { AboutRoute(onBack = back) } }
    }
}

/**
 * Gives each page an opaque background and rounds its corners while it is entering or leaving, so during a
 * predictive back gesture the page reads as a card shrinking away from the screen behind it.
 */
@Composable
private fun AnimatedContentScope.PageFrame(content: @Composable () -> Unit) {
    // A seeked (gesture-driven) transition doesn't drive child animations added with animateDp, so key the corner
    // off whether this page's transition is in progress and ease it in on its own clock.
    val moving = transition.currentState != transition.targetState
    val corner by animateDpAsState(
        targetValue = if (moving) 28.dp else 0.dp,
        animationSpec = tween(160, easing = LinearOutSlowInEasing),
        label = "pageCorner",
    )
    Box(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(corner))
            .background(MaterialTheme.colorScheme.surface),
    ) { content() }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.targetIsTab(): Boolean =
    TopLevelDestination.entries.any { targetState.destination.isOn(it.screen) }

private fun AnimatedContentTransitionScope<NavBackStackEntry>.initialIsTab(): Boolean =
    TopLevelDestination.entries.any { initialState.destination.isOn(it.screen) }
