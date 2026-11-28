package com.cubepad.buckets.ui.categories

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cubepad.buckets.data.game.CategoryRepository
import com.cubepad.buckets.data.game.GameRepository
import com.cubepad.buckets.game.GameCategory
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class CategoriesUiState(
    val isLoading: Boolean = true,
    val categories: List<GameCategory> = emptyList(),
    /** Saved games per category id (shown on each card). */
    val gameCounts: Map<String, Int> = emptyMap(),
)

/** Category management (`app/(tabs)/categories.tsx`). Edits cascade into saved games in one transaction. */
@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val categoryRepository: CategoryRepository,
    gameRepository: GameRepository,
) : ViewModel() {

    val uiState: StateFlow<CategoriesUiState> =
        combine(categoryRepository.categories, gameRepository.games) { categories, games ->
            CategoriesUiState(
                isLoading = false,
                categories = categories,
                gameCounts = games.groupingBy { it.categoryId }.eachCount(),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CategoriesUiState())

    fun add(name: String, description: String) {
        viewModelScope.launch { categoryRepository.add(name, description) }
    }

    fun update(id: String, name: String, description: String) {
        viewModelScope.launch { categoryRepository.update(id, name, description) }
    }

    fun delete(id: String, replacementId: String?) {
        viewModelScope.launch { categoryRepository.delete(id, replacementId) }
    }
}
