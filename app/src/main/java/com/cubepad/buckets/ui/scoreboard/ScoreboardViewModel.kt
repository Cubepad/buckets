package com.cubepad.buckets.ui.scoreboard

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cubepad.buckets.core.DateLabelFormatter
import com.cubepad.buckets.core.TimeSource
import com.cubepad.buckets.data.game.ActiveGameRepository
import com.cubepad.buckets.data.game.CategoryRepository
import com.cubepad.buckets.data.game.GameRepository
import com.cubepad.buckets.data.settings.AppSettings
import com.cubepad.buckets.data.settings.SettingsRepository
import com.cubepad.buckets.game.CategoryRules
import com.cubepad.buckets.game.DurationFormat
import com.cubepad.buckets.game.GameEngine
import com.cubepad.buckets.game.GameRules
import com.cubepad.buckets.game.GameState
import com.cubepad.buckets.game.IdGenerator
import com.cubepad.buckets.game.SavedGame
import com.cubepad.buckets.game.SavedGameFactory
import com.cubepad.buckets.game.ScoringMode
import com.cubepad.buckets.game.Team
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class LastScorer(val team: Team, val points: Int)

@Immutable
data class ScoreboardUiState(
    val isLoading: Boolean = true,
    val teamAName: String = GameRules.defaultTeamName(Team.A),
    val teamBName: String = GameRules.defaultTeamName(Team.B),
    val scoreA: Int = 0,
    val scoreB: Int = 0,
    val elapsedSeconds: Int = 0,
    val timerRunning: Boolean = false,
    val canUndo: Boolean = false,
    val lastScorer: LastScorer? = null,
    val showEditHints: Boolean = true,
    val showScoreProgress: Boolean = true,
    val showLastScorerSummary: Boolean = true,
    val confirmDestructiveActions: Boolean = true,
    /** Quick-score buttons for the chosen scoring mode (+1/+2/+3 or +1/+2). */
    val pointValues: List<Int> = ScoringMode.Regular.pointValues,
) {
    val timerLabel: String get() = DurationFormat.format(elapsedSeconds)
    val leader: Team? get() = GameRules.leader(scoreA, scoreB)

    fun teamName(team: Team) = if (team == Team.A) teamAName else teamBName
}

sealed interface ScoreboardEvent {
    /** The game was saved to history; [game] is what was saved (the snackbar offers to share it). */
    data class GameSaved(val game: SavedGame) : ScoreboardEvent
}

/**
 * Live game screen (`app/(tabs)/index.tsx`). The game rules live in [GameEngine]; this class wires them to
 * settings, the clock and persistence. Every change is saved to disk, so the game survives rotation, process
 * death and the app being closed.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ScoreboardViewModel @Inject constructor(
    private val activeGameRepository: ActiveGameRepository,
    private val settingsRepository: SettingsRepository,
    private val gameRepository: GameRepository,
    private val categoryRepository: CategoryRepository,
    private val timeSource: TimeSource,
    private val idGenerator: IdGenerator,
    private val dateLabelFormatter: DateLabelFormatter,
) : ViewModel() {

    private val game = MutableStateFlow<GameState?>(null)
    private val settings: StateFlow<AppSettings> =
        settingsRepository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val eventChannel = Channel<ScoreboardEvent>(Channel.BUFFERED)
    val events: Flow<ScoreboardEvent> = eventChannel.receiveAsFlow()

    /** One-tap names for the rename dialog: team names from saved games, most recent first. */
    val recentTeamNames: StateFlow<List<String>> =
        gameRepository.recentTeamNames().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Ticks only while the clock runs, so a paused scoreboard does no work. */
    private val now: Flow<Long> = game
        .map { it?.clock?.isRunning == true }
        .distinctUntilChanged()
        .flatMapLatest { running ->
            if (running) {
                flow {
                    while (true) {
                        emit(timeSource.nowEpochMs())
                        delay(TICK_MS)
                    }
                }
            } else {
                flowOf(timeSource.nowEpochMs())
            }
        }

    val uiState: StateFlow<ScoreboardUiState> =
        combine(game, settingsRepository.settings, now) { state, s, nowMs ->
            state?.toUiState(s, nowMs) ?: ScoreboardUiState(isLoading = true)
        }
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScoreboardUiState())

    init {
        viewModelScope.launch {
            val initial = settingsRepository.settings.first()
            val restored = activeGameRepository.load()
            game.value = if (restored != null && restored.clock.isRunning) {
                // The app was closed with the clock running: pause it where the app stopped running.
                val paused = restored.copy(
                    clock = restored.clock.pausedAfterAppClosed(
                        activeGameRepository.lastAliveEpochMs(),
                        timeSource.nowEpochMs(),
                    ),
                )
                activeGameRepository.save(paused)
                paused
            } else {
                restored ?: GameState.fresh(initial.teamAName, initial.teamBName)
            }
            startHeartbeat()
            // Settings > Delete all data: drop the game held in memory and start fresh with the default names.
            launch {
                activeGameRepository.cleared.collect {
                    val defaults = AppSettings()
                    game.value = GameState.fresh(defaults.teamAName, defaults.teamBName)
                }
            }

            // Default names changed in Settings: follow them only where the game still shows the old default (B2).
            var previous = initial.teamAName to initial.teamBName
            settingsRepository.settings
                .map { it.teamAName to it.teamBName }
                .distinctUntilChanged()
                .collect { names ->
                    if (names != previous) {
                        val old = previous
                        mutate { GameEngine.applyDefaultNameChange(it, old.first, old.second, names.first, names.second) }
                        previous = names
                    }
                }
        }
    }

    /**
     * While the clock runs and the app is alive (foreground or background), record "still running" every few
     * seconds, independent of the UI. Stops with the ViewModel, i.e. when the app is closed, so at most
     * [HEARTBEAT_MS] of closed time can be counted.
     */
    private fun startHeartbeat() {
        viewModelScope.launch {
            game.map { it?.clock?.isRunning == true }
                .distinctUntilChanged()
                .collectLatest { running ->
                    while (running) {
                        activeGameRepository.markAlive(timeSource.nowEpochMs())
                        delay(HEARTBEAT_MS)
                    }
                }
        }
    }

    fun score(team: Team, points: Int) {
        val nowMs = timeSource.nowEpochMs()
        val autoStart = settings.value.autoStartTimerOnScore
        mutate { GameEngine.score(it, team, points, nowMs, autoStart, idGenerator.newId(nowMs)) }
    }

    fun undo() = mutate(GameEngine::undo)

    fun toggleTimer() {
        val nowMs = timeSource.nowEpochMs()
        mutate { GameEngine.toggleTimer(it, nowMs) }
    }

    fun newGame() = mutate(GameEngine::newGame)

    fun rename(team: Team, name: String) = mutate { GameEngine.rename(it, team, name) }

    /** Saves the current game to history. The live game keeps going, like the RN app (B6). */
    fun save() {
        val state = game.value ?: return
        viewModelScope.launch {
            val nowMs = timeSource.nowEpochMs()
            val category = CategoryRules.saveTarget(categoryRepository.categories.first())
            val saved = SavedGameFactory.create(
                state = state,
                id = idGenerator.newId(nowMs),
                nowEpochMs = nowMs,
                dateLabel = dateLabelFormatter.format(nowMs),
                category = category,
            )
            gameRepository.save(saved)
            eventChannel.send(ScoreboardEvent.GameSaved(saved))
        }
    }

    private fun mutate(transform: (GameState) -> GameState) {
        val updated = game.updateAndGet { current -> current?.let(transform) } ?: return
        viewModelScope.launch { activeGameRepository.save(updated) }
    }

    private fun GameState.toUiState(settings: AppSettings, nowMs: Long) = ScoreboardUiState(
        isLoading = false,
        teamAName = teamAName,
        teamBName = teamBName,
        scoreA = scoreA,
        scoreB = scoreB,
        elapsedSeconds = clock.elapsedSeconds(nowMs),
        timerRunning = clock.isRunning,
        canUndo = canUndo,
        lastScorer = lastScorer?.let { LastScorer(it.team, it.points) },
        showEditHints = settings.showEditHints,
        showScoreProgress = settings.showScoreProgress,
        showLastScorerSummary = settings.showLastScorerSummary,
        confirmDestructiveActions = settings.confirmDestructiveActions,
        pointValues = settings.scoringMode.pointValues,
    )

    private companion object {
        const val TICK_MS = 250L
        const val HEARTBEAT_MS = 3_000L
    }
}
