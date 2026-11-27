package com.cubepad.buckets.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.SportsBasketball
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cubepad.buckets.R
import com.cubepad.buckets.data.settings.AppSettings
import com.cubepad.buckets.data.settings.ThemeMode
import com.cubepad.buckets.game.GameRules
import com.cubepad.buckets.game.Team
import com.cubepad.buckets.ui.components.BucketsFlexibleTopAppBar
import com.cubepad.buckets.ui.components.ConfirmDialog
import com.cubepad.buckets.ui.components.LimitedTextField
import com.cubepad.buckets.ui.components.rememberCollapsingScrollBehavior
import com.cubepad.buckets.ui.feedback.FeedbackKind
import com.cubepad.buckets.ui.feedback.LocalFeedback
import com.cubepad.buckets.ui.navigation.Screen
import com.cubepad.buckets.ui.theme.BucketsTheme

// region Settings list

private data class SettingsEntry(val screen: Screen, val icon: ImageVector, val title: Int, val description: Int)

private val settingsEntries = listOf(
    SettingsEntry(Screen.TeamNames, Icons.Outlined.Groups, R.string.settings_teams_title, R.string.settings_teams_desc),
    SettingsEntry(Screen.Haptics, Icons.Outlined.Vibration, R.string.settings_haptics_title, R.string.settings_haptics_desc),
    SettingsEntry(Screen.Appearance, Icons.Outlined.Palette, R.string.settings_appearance_title, R.string.settings_appearance_desc),
    SettingsEntry(Screen.Gameplay, Icons.Outlined.SportsBasketball, R.string.settings_gameplay_title, R.string.settings_gameplay_desc),
    SettingsEntry(Screen.Data, Icons.Outlined.SettingsBackupRestore, R.string.settings_data_title, R.string.settings_data_desc),
    SettingsEntry(Screen.About, Icons.Outlined.Info, R.string.settings_about_title, R.string.settings_about_desc),
)

@Composable
fun SettingsRoute(onBack: () -> Unit, onOpen: (Screen) -> Unit) = SettingsScreen(onBack, onOpen)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, onOpen: (Screen) -> Unit) {
    val feedback = LocalFeedback.current
    SettingsScaffold(title = stringResource(R.string.settings_title), onBack = onBack) {
        SegmentedGroup {
            settingsEntries.forEachIndexed { index, entry ->
                SegmentedListItem(
                    onClick = {
                        feedback.perform(FeedbackKind.Selection)
                        onOpen(entry.screen)
                    },
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = settingsEntries.size),
                    leadingContent = { IconBadge(entry.icon) },
                    supportingContent = { Text(stringResource(entry.description)) },
                ) { Text(stringResource(entry.title)) }
            }
        }
    }
}

// endregion

// region Team names

@Composable
fun TeamNamesSettingsRoute(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    TeamNamesSettingsScreen(settings, onBack, onChange = { a, b -> viewModel.update { it.copy(teamAName = a, teamBName = b) } })
}

/** Default team names, saved on every keystroke like the RN screen. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TeamNamesSettingsScreen(settings: AppSettings?, onBack: () -> Unit, onChange: (String, String) -> Unit) {
    val feedback = LocalFeedback.current
    SettingsScaffold(title = stringResource(R.string.settings_teams_title), onBack = onBack, loading = settings == null) {
        val loaded = settings ?: return@SettingsScaffold
        // Local copies so typing isn't fighting the DataStore round trip.
        var teamA by rememberSaveable { mutableStateOf(loaded.teamAName) }
        var teamB by rememberSaveable { mutableStateOf(loaded.teamBName) }
        SettingsCard {
            LimitedTextField(
                value = teamA,
                onValueChange = {
                    teamA = it
                    onChange(teamA, teamB)
                },
                label = stringResource(R.string.team_a),
                maxLength = GameRules.MAX_TEAM_NAME_LENGTH,
            )
            LimitedTextField(
                value = teamB,
                onValueChange = {
                    teamB = it
                    onChange(teamA, teamB)
                },
                label = stringResource(R.string.team_b),
                maxLength = GameRules.MAX_TEAM_NAME_LENGTH,
            )
            FilledTonalButton(
                onClick = {
                    feedback.perform(FeedbackKind.Selection)
                    teamA = GameRules.defaultTeamName(Team.A)
                    teamB = GameRules.defaultTeamName(Team.B)
                    onChange(teamA, teamB)
                },
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.reset_names))
            }
        }
    }
}

// endregion

// region Haptics

@Composable
fun HapticsSettingsRoute(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    HapticsSettingsScreen(settings, onBack, onUpdate = viewModel::update)
}

@Composable
fun HapticsSettingsScreen(
    settings: AppSettings?,
    onBack: () -> Unit,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
) {
    SettingsScaffold(title = stringResource(R.string.settings_haptics_title), onBack = onBack, loading = settings == null) {
        val s = settings ?: return@SettingsScaffold
        SwitchGroup(
            listOf(
                SwitchEntry(R.string.haptics, R.string.haptics_desc, s.hapticsEnabled) { v -> onUpdate { it.copy(hapticsEnabled = v) } },
                SwitchEntry(R.string.vibration, R.string.vibration_desc, s.vibrationEnabled) { v -> onUpdate { it.copy(vibrationEnabled = v) } },
            ),
        )
    }
}

// endregion

// region Appearance

@Composable
fun AppearanceSettingsRoute(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    AppearanceSettingsScreen(settings, onBack, onSelect = { mode -> viewModel.update { it.copy(themeMode = mode) } })
}

/** System / Light / Dark as an expressive connected button group. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppearanceSettingsScreen(settings: AppSettings?, onBack: () -> Unit, onSelect: (ThemeMode) -> Unit) {
    val feedback = LocalFeedback.current
    SettingsScaffold(title = stringResource(R.string.settings_appearance_title), onBack = onBack, loading = settings == null) {
        val s = settings ?: return@SettingsScaffold
        SettingsCard {
            Text(stringResource(R.string.theme), style = MaterialTheme.typography.titleMedium)
            val options = listOf(
                Triple(ThemeMode.System, R.string.theme_system, Icons.Outlined.BrightnessAuto),
                Triple(ThemeMode.Light, R.string.theme_light, Icons.Outlined.LightMode),
                Triple(ThemeMode.Dark, R.string.theme_dark, Icons.Outlined.DarkMode),
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                options.forEachIndexed { index, (mode, label, icon) ->
                    val checked = s.themeMode == mode
                    ToggleButton(
                        checked = checked,
                        onCheckedChange = {
                            if (!checked) {
                                feedback.perform(FeedbackKind.Selection)
                                onSelect(mode)
                            }
                        },
                        shapes = when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                        Text(stringResource(label), maxLines = 1)
                    }
                }
            }
        }
    }
}

// endregion

// region Gameplay

@Composable
fun GameplaySettingsRoute(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    GameplaySettingsScreen(settings, onBack, onUpdate = viewModel::update)
}

@Composable
fun GameplaySettingsScreen(
    settings: AppSettings?,
    onBack: () -> Unit,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
) {
    SettingsScaffold(title = stringResource(R.string.settings_gameplay_title), onBack = onBack, loading = settings == null) {
        val s = settings ?: return@SettingsScaffold
        SwitchGroup(
            listOf(
                SwitchEntry(R.string.auto_start_timer, R.string.auto_start_timer_desc, s.autoStartTimerOnScore) { v ->
                    onUpdate { it.copy(autoStartTimerOnScore = v) }
                },
                SwitchEntry(R.string.show_last_scorer, R.string.show_last_scorer_desc, s.showLastScorerSummary) { v ->
                    onUpdate { it.copy(showLastScorerSummary = v) }
                },
                SwitchEntry(R.string.show_edit_hints, R.string.show_edit_hints_desc, s.showEditHints) { v ->
                    onUpdate { it.copy(showEditHints = v) }
                },
                SwitchEntry(R.string.confirm_destructive, R.string.confirm_destructive_desc, s.confirmDestructiveActions) { v ->
                    onUpdate { it.copy(confirmDestructiveActions = v) }
                },
                SwitchEntry(R.string.show_score_progress, R.string.show_score_progress_desc, s.showScoreProgress) { v ->
                    onUpdate { it.copy(showScoreProgress = v) }
                },
                SwitchEntry(R.string.show_history_filters, R.string.show_history_filters_desc, s.showHistoryCategoryFilters) { v ->
                    onUpdate { it.copy(showHistoryCategoryFilters = v) }
                },
            ),
        )
    }
}

// endregion

// region Data & reset

@Composable
fun DataSettingsRoute(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    DataSettingsScreen(settings, onBack, onResetSettings = viewModel::resetSettings, onClearHistory = viewModel::clearHistory)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DataSettingsScreen(
    settings: AppSettings?,
    onBack: () -> Unit,
    onResetSettings: () -> Unit,
    onClearHistory: () -> Unit,
) {
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val confirm = settings?.confirmDestructiveActions ?: true

    SettingsScaffold(title = stringResource(R.string.settings_data_title), onBack = onBack, loading = settings == null) {
        SegmentedGroup {
            SegmentedListItem(
                onClick = { if (confirm) confirmReset = true else onResetSettings() },
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 2),
                leadingContent = { IconBadge(Icons.Outlined.RestartAlt) },
                supportingContent = { Text(stringResource(R.string.reset_settings_desc)) },
            ) { Text(stringResource(R.string.reset_settings_label)) }
            SegmentedListItem(
                onClick = { if (confirm) confirmClear = true else onClearHistory() },
                shapes = ListItemDefaults.segmentedShapes(index = 1, count = 2),
                leadingContent = {
                    IconBadge(
                        Icons.Outlined.DeleteSweep,
                        container = MaterialTheme.colorScheme.errorContainer,
                        content = MaterialTheme.colorScheme.onErrorContainer,
                    )
                },
                supportingContent = { Text(stringResource(R.string.clear_matches_desc)) },
            ) { Text(stringResource(R.string.clear_matches_label)) }
        }
    }

    if (confirmReset) {
        ConfirmDialog(
            title = stringResource(R.string.reset_settings_title),
            text = stringResource(R.string.reset_settings_text),
            confirmLabel = stringResource(R.string.reset),
            icon = Icons.Outlined.RestartAlt,
            onConfirm = {
                confirmReset = false
                onResetSettings()
            },
            onDismiss = { confirmReset = false },
        )
    }
    if (confirmClear) {
        ConfirmDialog(
            title = stringResource(R.string.clear_saved_title),
            text = stringResource(R.string.clear_saved_text),
            confirmLabel = stringResource(R.string.clear),
            icon = Icons.Outlined.DeleteSweep,
            onConfirm = {
                confirmClear = false
                onClearHistory()
            },
            onDismiss = { confirmClear = false },
        )
    }
}

// endregion

// region Shared pieces

/** Every pushed screen: collapsing flexible app bar with back, width-limited scrolling content. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingsScaffold(
    title: String,
    onBack: () -> Unit,
    loading: Boolean = false,
    contentAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scrollBehavior = rememberCollapsingScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = { BucketsFlexibleTopAppBar(title = title, onBack = onBack, scrollBehavior = scrollBehavior) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            if (loading) {
                ContainedLoadingIndicator(Modifier.padding(top = 48.dp))
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalAlignment = contentAlignment,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    content = content,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SegmentedGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap), content = content)
}

@Composable
internal fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

/** Leading icon in a tonal circle, used by every settings / about row. */
@Composable
internal fun IconBadge(
    icon: ImageVector,
    container: Color = MaterialTheme.colorScheme.secondaryContainer,
    content: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    Box(Modifier.size(40.dp).background(container, CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = content)
    }
}

private data class SwitchEntry(val title: Int, val description: Int, val checked: Boolean, val onChange: (Boolean) -> Unit)

/** A segmented group of toggle rows: the whole row toggles (one a11y target), the switch is display only. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SwitchGroup(entries: List<SwitchEntry>) {
    val feedback = LocalFeedback.current
    SegmentedGroup {
        entries.forEachIndexed { index, entry ->
            SegmentedListItem(
                checked = entry.checked,
                onCheckedChange = { value ->
                    // RN: selection feedback only when a switch is turned on.
                    if (value) feedback.perform(FeedbackKind.Selection)
                    entry.onChange(value)
                },
                shapes = ListItemDefaults.segmentedShapes(index = index, count = entries.size),
                supportingContent = { Text(stringResource(entry.description)) },
                trailingContent = { Switch(checked = entry.checked, onCheckedChange = null) },
            ) { Text(stringResource(entry.title)) }
        }
    }
}

// endregion

// region Previews

@PreviewLightDark
@Composable
private fun SettingsPreview() = BucketsTheme(dynamicColor = false) { SettingsScreen(onBack = {}, onOpen = {}) }

@PreviewLightDark
@Composable
private fun TeamNamesPreview() = BucketsTheme(dynamicColor = false) {
    TeamNamesSettingsScreen(AppSettings(teamAName = "Lakers"), onBack = {}, onChange = { _, _ -> })
}

@PreviewLightDark
@Composable
private fun HapticsPreview() = BucketsTheme(dynamicColor = false) { HapticsSettingsScreen(AppSettings(), onBack = {}, onUpdate = {}) }

@PreviewLightDark
@Composable
private fun AppearancePreview() = BucketsTheme(dynamicColor = false) {
    AppearanceSettingsScreen(AppSettings(themeMode = ThemeMode.Dark), onBack = {}, onSelect = {})
}

@PreviewLightDark
@Composable
private fun GameplayPreview() = BucketsTheme(dynamicColor = false) { GameplaySettingsScreen(AppSettings(), onBack = {}, onUpdate = {}) }

@PreviewLightDark
@Composable
private fun DataPreview() = BucketsTheme(dynamicColor = false) {
    DataSettingsScreen(AppSettings(), onBack = {}, onResetSettings = {}, onClearHistory = {})
}

// endregion
