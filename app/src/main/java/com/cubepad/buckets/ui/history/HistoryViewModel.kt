package com.cubepad.buckets.ui.history

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cubepad.buckets.data.game.CategoryRepository
import com.cubepad.buckets.data.game.GameRepository
import com.cubepad.buckets.data.settings.SettingsRepository
import com.cubepad.buckets.game.GameCategory
import com.cubepad.buckets.game.SavedGame
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class HistoryUiState(
    val isLoading: Boolean = true,
    /** Games after the category filter. */
    val games: List<SavedGame> = emptyList(),
    val hasAnyGames: Boolean = false,
    val categories: List<GameCategory> = emptyList(),
    /** null = "All". */
    val selectedCategoryId: String? = null,
    val showCategoryFilters: Boolean = true,
    val confirmDestructiveActions: Boolean = true,
)

/** Saved games list (`app/(tabs)/history.tsx`). Reads Room through Flows, so it is never stale. */
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val gameRepository: GameRepository,
    categoryRepository: CategoryRepository,
    settingsRepository: SettingsRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val selectedCategory = savedStateHandle.getStateFlow<String?>(KEY_FILTER, null)

    val uiState: StateFlow<HistoryUiState> = combine(
        gameRepository.games,
        categoryRepository.categories,
        settingsRepository.settings,
        selectedCategory,
    ) { games, categories, settings, selected ->
        // Hidden chips or a deleted category mean "All", never an invisible filter (B12).
        val effective = selected.takeIf { settings.showHistoryCategoryFilters && categories.any { c -> c.id == it } }
        HistoryUiState(
            isLoading = false,
            games = if (effective == null) games else games.filter { it.categoryId == effective },
            hasAnyGames = games.isNotEmpty(),
            categories = categories,
            selectedCategoryId = effective,
            showCategoryFilters = settings.showHistoryCategoryFilters,
            confirmDestructiveActions = settings.confirmDestructiveActions,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun selectCategory(categoryId: String?) {
        savedStateHandle[KEY_FILTER] = categoryId
    }

    fun deleteGame(gameId: String) {
        viewModelScope.launch { gameRepository.delete(gameId) }
    }

    fun clearAll() {
        viewModelScope.launch { gameRepository.clearAll() }
    }

    /** History card category menu: `categories.find(id) ?? categories[0]`. */
    fun changeCategory(gameId: String, categoryId: String) {
        val categories = uiState.value.categories
        val category = categories.firstOrNull { it.id == categoryId } ?: categories.firstOrNull() ?: return
        viewModelScope.launch { gameRepository.setCategory(gameId, category) }
    }

    private companion object {
        const val KEY_FILTER = "historyFilter"
    }
}
