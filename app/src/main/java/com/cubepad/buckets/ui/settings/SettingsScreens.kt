package com.cubepad.buckets.ui.settings

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.cubepad.buckets.data.backup.BackupCodec
import com.cubepad.buckets.game.ScoringMode
import androidx.compose.material.icons.outlined.Scoreboard
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.ui.graphics.vector.ImageVector
import com.cubepad.buckets.ui.about.AboutContent
import com.cubepad.buckets.ui.adaptive.WidthClass
import com.cubepad.buckets.ui.adaptive.rememberWindowWidthClass
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LinearScale
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SportsBasketball
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cubepad.buckets.BuildConfig
import com.cubepad.buckets.R
import com.cubepad.buckets.data.settings.AppSettings
import com.cubepad.buckets.data.settings.ThemeMode
import com.cubepad.buckets.game.GameRules
import com.cubepad.buckets.game.Team
import com.cubepad.buckets.ui.components.ConfirmDialog
import com.cubepad.buckets.ui.components.LimitedTextField
import com.cubepad.buckets.ui.feedback.FeedbackKind
import com.cubepad.buckets.ui.feedback.LocalFeedback
import com.cubepad.buckets.ui.theme.BucketsSwatch
import com.cubepad.buckets.ui.theme.BucketsTheme
import com.cubepad.buckets.ui.theme.isDark

/** Data & reset actions (export / import use the system file picker; no storage permission). */
class DataActions(
    val onExportGames: () -> Unit,
    val onImportGames: () -> Unit,
    val onResetSettings: () -> Unit,
    val onClearHistory: () -> Unit,
    val onDeleteAllData: () -> Unit,
) {
    companion object {
        val None = DataActions({}, {}, {}, {}, {})
    }
}

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenLicenses: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message.text(context))
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(BackupCodec.MIME_TYPE),
    ) { uri -> if (uri != null) viewModel.exportGames(uri) }
    // Some file managers label JSON as text or binary, so accept those too; the content is validated on import.
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importGames(uri)
    }
    SettingsScreen(
        settings = settings,
        onBack = onBack,
        onOpenAbout = onOpenAbout,
        onOpenLicenses = onOpenLicenses,
        onUpdate = viewModel::update,
        dataActions = DataActions(
            onExportGames = { exportLauncher.launch(viewModel.suggestedExportFileName()) },
            onImportGames = { importLauncher.launch(arrayOf(BackupCodec.MIME_TYPE, "text/plain", "application/octet-stream")) },
            onResetSettings = viewModel::resetSettings,
            onClearHistory = viewModel::clearHistory,
            onDeleteAllData = viewModel::deleteAllData,
        ),
        snackbarHostState = snackbarHostState,
    )
}

private fun SettingsMessage.text(context: Context): String = when (this) {
    is SettingsMessage.Exported -> context.resources.getQuantityString(R.plurals.export_done, games, games)
    is SettingsMessage.Imported -> if (skipped > 0) {
        context.resources.getQuantityString(R.plurals.import_done_with_skipped, imported, imported, skipped)
    } else {
        context.resources.getQuantityString(R.plurals.import_done, imported, imported)
    }
    SettingsMessage.ExportFailed -> context.getString(R.string.export_failed)
    SettingsMessage.ImportNotABackup -> context.getString(R.string.import_not_a_backup)
    SettingsMessage.ImportFailed -> context.getString(R.string.import_failed)
    SettingsMessage.AllDataDeleted -> context.getString(R.string.delete_all_done)
}

/**
 * Settings (Material 3 Expressive settings pattern): titled sections of grouped cards with inline controls. One page
 * on phones; a section sidebar with a detail pane on wide windows.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings?,
    onBack: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenLicenses: () -> Unit,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    dataActions: DataActions,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    var confirmDeleteAll by rememberSaveable { mutableStateOf(false) }
    val onResetSettings = dataActions.onResetSettings
    val onClearHistory = dataActions.onClearHistory
    // Tablets / desktop: list-detail with a section sidebar. Phones: one scrolling page.
    val listDetail = rememberWindowWidthClass() >= WidthClass.Expanded

    SettingsPage(
        title = stringResource(R.string.settings_title),
        subtitle = stringResource(R.string.settings_subtitle),
        onBack = onBack,
        scrollable = !listDetail,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) {
        if (settings == null) {
            Box(Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) { ContainedLoadingIndicator() }
            return@SettingsPage
        }
        val confirm = settings.confirmDestructiveActions
        val section: @Composable (SettingsSection) -> Unit = { which ->
            when (which) {
                SettingsSection.Appearance -> AppearanceSection(settings, onUpdate)
                SettingsSection.Teams -> TeamsSection(settings, onUpdate)
                SettingsSection.Gameplay -> GameplaySection(settings, onUpdate)
                SettingsSection.Feedback -> FeedbackSection(settings, onUpdate)
                SettingsSection.Data -> DataSection(
                    onExportGames = dataActions.onExportGames,
                    onImportGames = dataActions.onImportGames,
                    onResetSettings = { if (confirm) confirmReset = true else onResetSettings() },
                    onClearHistory = { if (confirm) confirmClear = true else onClearHistory() },
                    // Always confirmed, whatever the "confirm destructive actions" setting says.
                    onDeleteAllData = { confirmDeleteAll = true },
                )
                // The detail pane has room for the whole About page; phones link to it.
                SettingsSection.About -> if (listDetail) AboutContent(onOpenLicenses = onOpenLicenses) else AboutSection(onOpenAbout)
            }
        }

        if (listDetail) {
            SettingsListDetail(section)
        } else {
            Column { SettingsSection.entries.forEach { section(it) } }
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
    if (confirmDeleteAll) {
        ConfirmDialog(
            title = stringResource(R.string.delete_all_title),
            text = stringResource(R.string.delete_all_text),
            confirmLabel = stringResource(R.string.delete_all_confirm),
            icon = Icons.Outlined.DeleteForever,
            onConfirm = {
                confirmDeleteAll = false
                dataActions.onDeleteAllData()
            },
            onDismiss = { confirmDeleteAll = false },
        )
    }
}

// region List-detail (tablets)

private enum class SettingsSection(val title: Int, val icon: ImageVector) {
    Appearance(R.string.section_appearance, Icons.Outlined.Palette),
    Teams(R.string.section_teams, Icons.Outlined.Groups),
    Gameplay(R.string.section_gameplay, Icons.Outlined.SportsBasketball),
    Feedback(R.string.section_feedback, Icons.Outlined.Vibration),
    Data(R.string.section_data, Icons.Outlined.RestartAlt),
    About(R.string.section_about, Icons.Outlined.Info),
}

/**
 * Sidebar of sections (Material navigation drawer items) on the start side; the selected section on the end side,
 * cross-fading and sliding up when the selection changes.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsListDetail(section: @Composable (SettingsSection) -> Unit) {
    val feedback = LocalFeedback.current
    var selected by rememberSaveable { mutableStateOf(SettingsSection.Appearance) }
    val motion = MaterialTheme.motionScheme
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Column(
            Modifier
                .width(300.dp)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SettingsSection.entries.forEach { entry ->
                NavigationDrawerItem(
                    label = { Text(stringResource(entry.title), style = MaterialTheme.typography.titleMedium) },
                    icon = { Icon(entry.icon, contentDescription = null) },
                    selected = entry == selected,
                    onClick = {
                        if (entry != selected) feedback.perform(FeedbackKind.Selection)
                        selected = entry
                    },
                    modifier = Modifier.heightIn(min = 56.dp),
                )
            }
        }
        AnimatedContent(
            targetState = selected,
            transitionSpec = {
                (fadeIn(motion.defaultEffectsSpec()) + slideInVertically(motion.defaultSpatialSpec()) { it / 12 })
                    .togetherWith(fadeOut(motion.fastEffectsSpec()))
            },
            modifier = Modifier.weight(1f).fillMaxHeight(),
            label = "settingsSection",
        ) { which ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
                section(which)
            }
        }
    }
}

// endregion

// region Sections

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppearanceSection(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    val feedback = LocalFeedback.current
    SectionHeader(stringResource(R.string.section_appearance))
    SettingsGroup {
        GroupCard(0, 2) {
            SettingsRow(icon = Icons.Outlined.Contrast, title = stringResource(R.string.theme))
            val options = listOf(
                Triple(ThemeMode.System, R.string.theme_system, Icons.Outlined.BrightnessAuto),
                Triple(ThemeMode.Light, R.string.theme_light, Icons.Outlined.LightMode),
                Triple(ThemeMode.Dark, R.string.theme_dark, Icons.Outlined.DarkMode),
            )
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                options.forEachIndexed { index, (mode, label, icon) ->
                    val checked = settings.themeMode == mode
                    ToggleButton(
                        checked = checked,
                        onCheckedChange = {
                            if (!checked) {
                                feedback.perform(FeedbackKind.Selection)
                                onUpdate { it.copy(themeMode = mode) }
                            }
                        },
                        shapes = when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                        Text(stringResource(label), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        GroupCard(1, 2) {
            val selectedName = stringResource(if (settings.useDynamicColor) R.string.colour_wallpaper else R.string.colour_buckets)
            SettingsRow(icon = Icons.Outlined.Palette, title = stringResource(R.string.colour_theme), summary = selectedName)
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ColourSwatch(
                    label = stringResource(R.string.colour_buckets),
                    colors = BucketsSwatch,
                    selected = !settings.useDynamicColor,
                    onClick = {
                        feedback.perform(FeedbackKind.Selection)
                        onUpdate { it.copy(useDynamicColor = false) }
                    },
                )
                ColourSwatch(
                    label = stringResource(R.string.colour_wallpaper),
                    colors = wallpaperSwatch(settings),
                    selected = settings.useDynamicColor,
                    centerIcon = { Icon(Icons.Outlined.Wallpaper, contentDescription = null, tint = Color.White) },
                    onClick = {
                        feedback.perform(FeedbackKind.Selection)
                        onUpdate { it.copy(useDynamicColor = true) }
                    },
                )
            }
            Text(
                stringResource(R.string.colour_theme_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            )
        }
    }
}

/** Primary / surface / tertiary of the device's Material You scheme, for the Wallpaper swatch. */
@Composable
private fun wallpaperSwatch(settings: AppSettings): List<Color> {
    if (LocalInspectionMode.current) return listOf(Color(0xFF8BD0A0), Color(0xFF1C2B22), Color(0xFFD7A6F0))
    val context = LocalContext.current
    val scheme = if (settings.themeMode.isDark()) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    return listOf(scheme.primaryContainer, scheme.surfaceContainerHighest, scheme.tertiaryContainer)
}

/**
 * Colour theme swatch: a three-part circle (accent on top, surface and tertiary below). The selected one morphs into
 * an expressive cookie shape with an outline, like the system wallpaper & style picker.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ColourSwatch(
    label: String,
    colors: List<Color>,
    selected: Boolean,
    onClick: () -> Unit,
    centerIcon: (@Composable () -> Unit)? = null,
) {
    val shape: Shape = if (selected) MaterialShapes.Cookie9Sided.toShape() else CircleShape
    Column(
        modifier = Modifier
            .clip(MaterialTheme.shapes.large)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .size(72.dp)
                .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
                .padding(if (selected) 5.dp else 0.dp)
                .clip(shape),
            contentAlignment = Alignment.Center,
        ) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth().background(colors[0]))
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    Box(Modifier.weight(1f).fillMaxSize().background(colors[1]))
                    Box(Modifier.weight(1f).fillMaxSize().background(colors[2]))
                }
            }
            centerIcon?.invoke()
        }
        Text(
            label,
            style = if (selected) MaterialTheme.typography.labelLargeEmphasized else MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun TeamsSection(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    val feedback = LocalFeedback.current
    // Local copies so typing isn't fighting the DataStore round trip; saved on every keystroke like the RN screen.
    var teamA by rememberSaveable { mutableStateOf(settings.teamAName) }
    var teamB by rememberSaveable { mutableStateOf(settings.teamBName) }
    val save = { onUpdate { it.copy(teamAName = teamA, teamBName = teamB) } }

    SectionHeader(stringResource(R.string.section_teams))
    SettingsGroup {
        GroupCard(0, 1) {
            SettingsRow(
                icon = Icons.Outlined.Groups,
                title = stringResource(R.string.default_names),
                summary = stringResource(R.string.default_names_desc),
            )
            Column(
                Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                LimitedTextField(
                    value = teamA,
                    onValueChange = {
                        teamA = it
                        save()
                    },
                    label = stringResource(R.string.team_a),
                    maxLength = GameRules.MAX_TEAM_NAME_LENGTH,
                )
                LimitedTextField(
                    value = teamB,
                    onValueChange = {
                        teamB = it
                        save()
                    },
                    label = stringResource(R.string.team_b),
                    maxLength = GameRules.MAX_TEAM_NAME_LENGTH,
                )
                TextButton(
                    onClick = {
                        feedback.perform(FeedbackKind.Selection)
                        teamA = GameRules.defaultTeamName(Team.A)
                        teamB = GameRules.defaultTeamName(Team.B)
                        save()
                    },
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.reset_names))
                }
            }
        }
    }
}

private data class Toggle(
    val icon: ImageVector,
    val title: Int,
    val summary: Int,
    val checked: Boolean,
    val update: (AppSettings, Boolean) -> AppSettings,
)

@Composable
private fun ToggleGroup(toggles: List<Toggle>, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    val feedback = LocalFeedback.current
    SettingsGroup {
        toggles.forEachIndexed { index, toggle ->
            GroupCard(index, toggles.size) {
                SwitchRow(
                    icon = toggle.icon,
                    title = stringResource(toggle.title),
                    summary = stringResource(toggle.summary),
                    checked = toggle.checked,
                    onCheckedChange = { value ->
                        // RN: selection feedback only when a switch is turned on.
                        if (value) feedback.perform(FeedbackKind.Selection)
                        onUpdate { toggle.update(it, value) }
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GameplaySection(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    val feedback = LocalFeedback.current
    SectionHeader(stringResource(R.string.section_gameplay))
    // Scoring mode: which quick-score buttons the scoreboard shows. Regular (+1/+2/+3) is the default.
    SettingsGroup {
        GroupCard(0, 1) {
            SettingsRow(
                icon = Icons.Outlined.Scoreboard,
                title = stringResource(R.string.scoring_mode),
                summary = stringResource(R.string.scoring_mode_desc),
            )
            val options = listOf(
                Triple(ScoringMode.Regular, R.string.scoring_regular, R.string.scoring_regular_values),
                Triple(ScoringMode.OnesAndTwos, R.string.scoring_ones_twos, R.string.scoring_ones_twos_values),
            )
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                options.forEachIndexed { index, (mode, name, values) ->
                    val checked = settings.scoringMode == mode
                    ToggleButton(
                        checked = checked,
                        onCheckedChange = {
                            if (!checked) {
                                feedback.perform(FeedbackKind.Selection)
                                onUpdate { it.copy(scoringMode = mode) }
                            }
                        },
                        shapes = if (index == 0) {
                            ButtonGroupDefaults.connectedLeadingButtonShapes()
                        } else {
                            ButtonGroupDefaults.connectedTrailingButtonShapes()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 64.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(name), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                stringResource(values),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.size(12.dp))
    ToggleGroup(
        listOf(
            Toggle(Icons.Outlined.Timer, R.string.auto_start_timer, R.string.auto_start_timer_desc, settings.autoStartTimerOnScore) { s, v ->
                s.copy(autoStartTimerOnScore = v)
            },
            Toggle(Icons.Outlined.SportsBasketball, R.string.show_last_scorer, R.string.show_last_scorer_desc, settings.showLastScorerSummary) { s, v ->
                s.copy(showLastScorerSummary = v)
            },
            Toggle(Icons.Outlined.Edit, R.string.show_edit_hints, R.string.show_edit_hints_desc, settings.showEditHints) { s, v ->
                s.copy(showEditHints = v)
            },
            Toggle(Icons.Outlined.LinearScale, R.string.show_score_progress, R.string.show_score_progress_desc, settings.showScoreProgress) { s, v ->
                s.copy(showScoreProgress = v)
            },
            Toggle(Icons.Outlined.FilterList, R.string.show_history_filters, R.string.show_history_filters_desc, settings.showHistoryCategoryFilters) { s, v ->
                s.copy(showHistoryCategoryFilters = v)
            },
            Toggle(Icons.Outlined.Shield, R.string.confirm_destructive, R.string.confirm_destructive_desc, settings.confirmDestructiveActions) { s, v ->
                s.copy(confirmDestructiveActions = v)
            },
        ),
        onUpdate,
    )
}

@Composable
private fun FeedbackSection(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    SectionHeader(stringResource(R.string.section_feedback))
    ToggleGroup(
        listOf(
            Toggle(Icons.Outlined.TouchApp, R.string.haptics, R.string.haptics_desc, settings.hapticsEnabled) { s, v -> s.copy(hapticsEnabled = v) },
            Toggle(Icons.Outlined.Vibration, R.string.vibration, R.string.vibration_desc, settings.vibrationEnabled) { s, v -> s.copy(vibrationEnabled = v) },
        ),
        onUpdate,
    )
}

@Composable
private fun DataSection(
    onExportGames: () -> Unit,
    onImportGames: () -> Unit,
    onResetSettings: () -> Unit,
    onClearHistory: () -> Unit,
    onDeleteAllData: () -> Unit,
) {
    SectionHeader(stringResource(R.string.section_data))
    SettingsGroup {
        GroupCard(0, 2) {
            SettingsRow(
                icon = Icons.Outlined.FileUpload,
                title = stringResource(R.string.export_games_label),
                summary = stringResource(R.string.export_games_desc),
                onClick = onExportGames,
            )
        }
        GroupCard(1, 2) {
            SettingsRow(
                icon = Icons.Outlined.FileDownload,
                title = stringResource(R.string.import_games_label),
                summary = stringResource(R.string.import_games_desc),
                onClick = onImportGames,
            )
        }
    }
    Text(
        stringResource(R.string.data_on_device_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
    )
    Spacer(Modifier.size(12.dp))
    SettingsGroup {
        GroupCard(0, 3) {
            SettingsRow(
                icon = Icons.Outlined.RestartAlt,
                title = stringResource(R.string.reset_settings_label),
                summary = stringResource(R.string.reset_settings_desc),
                onClick = onResetSettings,
            )
        }
        GroupCard(1, 3) {
            SettingsRow(
                icon = Icons.Outlined.DeleteSweep,
                title = stringResource(R.string.clear_matches_label),
                summary = stringResource(R.string.clear_matches_desc),
                iconTint = MaterialTheme.colorScheme.error,
                titleColor = MaterialTheme.colorScheme.error,
                onClick = onClearHistory,
            )
        }
        GroupCard(2, 3) {
            SettingsRow(
                icon = Icons.Outlined.DeleteForever,
                title = stringResource(R.string.delete_all_label),
                summary = stringResource(R.string.delete_all_desc),
                iconTint = MaterialTheme.colorScheme.error,
                titleColor = MaterialTheme.colorScheme.error,
                onClick = onDeleteAllData,
            )
        }
    }
}

@Composable
private fun AboutSection(onOpenAbout: () -> Unit) {
    SectionHeader(stringResource(R.string.section_about))
    SettingsGroup {
        GroupCard(0, 1) {
            SettingsRow(
                icon = Icons.Outlined.Info,
                title = stringResource(R.string.about_buckets),
                summary = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                onClick = onOpenAbout,
                trailing = {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )
        }
    }
}

// endregion

// region Previews

@Composable
private fun SettingsPreviewContent() = BucketsTheme(dynamicColor = false) {
    SettingsScreen(
        settings = AppSettings(teamAName = "Riverside"),
        onBack = {},
        onOpenAbout = {},
        onOpenLicenses = {},
        onUpdate = {},
        dataActions = DataActions.None,
    )
}

@PreviewLightDark
@Composable
private fun SettingsPreview() = SettingsPreviewContent()

@Preview(name = "Tablet", device = Devices.TABLET)
@Composable
private fun SettingsTabletPreview() = SettingsPreviewContent()

// endregion
