package com.cubepad.buckets.ui.categories

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.SportsBasketball
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cubepad.buckets.R
import com.cubepad.buckets.game.CategoryRules
import com.cubepad.buckets.game.DefaultCategories
import com.cubepad.buckets.game.GameCategory
import com.cubepad.buckets.game.GameRules
import com.cubepad.buckets.ui.components.BucketsFlexibleTopAppBar
import com.cubepad.buckets.ui.components.EmptyState
import com.cubepad.buckets.ui.components.EnterAnimated
import com.cubepad.buckets.ui.components.LimitedTextField
import com.cubepad.buckets.ui.components.TooltipIconButton
import com.cubepad.buckets.ui.components.pressScale
import com.cubepad.buckets.ui.components.rememberCollapsingScrollBehavior
import com.cubepad.buckets.ui.feedback.FeedbackKind
import com.cubepad.buckets.ui.feedback.LocalFeedback
import com.cubepad.buckets.ui.theme.BucketsTheme

@Composable
fun CategoriesRoute(viewModel: CategoriesViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CategoriesScreen(
        state = state,
        onAdd = viewModel::add,
        onUpdate = viewModel::update,
        onDelete = viewModel::delete,
    )
}

/** Marker for the "New category" dialog (any other value is the id of the category being edited). */
private const val ADD = "\u0000add"

/**
 * Categories as an adaptive grid of expressive collection cards (2 columns on phones, more on tablets). Each card
 * has a Material shape badge, the name, description and how many saved games it holds.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CategoriesScreen(
    state: CategoriesUiState,
    onAdd: (name: String, description: String) -> Unit,
    onUpdate: (id: String, name: String, description: String) -> Unit,
    onDelete: (id: String, replacementId: String?) -> Unit,
) {
    var editorTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingId by rememberSaveable { mutableStateOf<String?>(null) }
    val scrollBehavior = rememberCollapsingScrollBehavior()
    val gridState = rememberLazyGridState()
    val fabExpanded by remember { derivedStateOf { gridState.firstVisibleItemIndex == 0 } }
    val seen = remember { mutableSetOf<String>() }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            BucketsFlexibleTopAppBar(
                title = stringResource(R.string.categories_title),
                subtitle = if (state.isLoading) null else pluralStringResource(R.plurals.categories_subtitle, state.categories.size, state.categories.size),
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editorTarget = ADD },
                expanded = fabExpanded,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.add_category)) },
            )
        },
    ) { padding ->
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { ContainedLoadingIndicator() }
            return@Scaffold
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 168.dp),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                // Room for the FAB.
                bottom = padding.calculateBottomPadding() + 96.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.categories.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(Icons.Outlined.FolderOff, stringResource(R.string.no_categories))
                }
            }
            itemsIndexed(state.categories, key = { _, it -> it.id }) { index, category ->
                val firstTime = remember(category.id) { seen.add(category.id) }
                EnterAnimated(index = index, animate = firstTime, modifier = Modifier.animateItem()) {
                    CategoryCard(
                        category = category,
                        index = index,
                        gameCount = state.gameCounts[category.id] ?: 0,
                        onEdit = { editorTarget = category.id },
                        onDelete = { deletingId = category.id },
                    )
                }
            }
        }
    }

    editorTarget?.let { target ->
        val editing = state.categories.firstOrNull { it.id == target }
        if (target != ADD && editing == null) {
            editorTarget = null
        } else {
            CategoryEditorDialog(
                title = stringResource(if (editing == null) R.string.new_category_title else R.string.edit_category_title),
                initialName = editing?.name.orEmpty(),
                initialDescription = editing?.description.orEmpty(),
                onSave = { name, description ->
                    if (editing == null) onAdd(name, description) else onUpdate(editing.id, name, description)
                    editorTarget = null
                },
                onDismiss = { editorTarget = null },
            )
        }
    }
    deletingId?.let { id ->
        val category = state.categories.firstOrNull { it.id == id }
        if (category == null) {
            deletingId = null
        } else {
            DeleteCategoryDialog(
                category = category,
                categories = state.categories,
                onConfirm = { replacementId ->
                    onDelete(category.id, replacementId)
                    deletingId = null
                },
                onDismiss = { deletingId = null },
            )
        }
    }
}

/** Shapes and colours cycle per card so the grid reads as a lively, varied collection. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val badgeShapes: List<RoundedPolygon> = listOf(
    MaterialShapes.Cookie9Sided,
    MaterialShapes.Clover4Leaf,
    MaterialShapes.Sunny,
    MaterialShapes.SoftBurst,
    MaterialShapes.Cookie6Sided,
    MaterialShapes.Flower,
    MaterialShapes.Puffy,
    MaterialShapes.Gem,
)

@Composable
private fun badgeColors(index: Int): Pair<Color, Color> {
    val c = MaterialTheme.colorScheme
    return when (index % 3) {
        0 -> c.primaryContainer to c.onPrimaryContainer
        1 -> c.tertiaryContainer to c.onTertiaryContainer
        else -> c.secondaryContainer to c.onSecondaryContainer
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CategoryCard(
    category: GameCategory,
    index: Int,
    gameCount: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val feedback = LocalFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val scale = pressScale(interaction)
    val pressed by interaction.collectIsPressedAsState()
    val twist by animateFloatAsState(
        targetValue = if (pressed) -18f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "badgeTwist",
    )
    var menuOpen by remember { mutableStateOf(false) }
    val (badgeContainer, badgeContent) = badgeColors(index)

    Surface(
        onClick = {
            feedback.perform(FeedbackKind.Selection)
            onEdit()
        },
        interactionSource = interaction,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
    ) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    Modifier
                        .size(56.dp)
                        .graphicsLayer { rotationZ = twist }
                        .background(badgeContainer, badgeShapes[index % badgeShapes.size].toShape()),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = category.name.trim().take(1).uppercase(),
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = badgeContent,
                        modifier = Modifier.graphicsLayer { rotationZ = -twist },
                    )
                }
                Spacer(Modifier.weight(1f))
                Box {
                    TooltipIconButton(
                        Icons.Filled.MoreVert,
                        stringResource(R.string.more_options_for, category.name),
                        onClick = { menuOpen = true },
                    )
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.rename)) },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onEdit()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                menuOpen = false
                                onDelete()
                            },
                        )
                    }
                }
            }
            Column(Modifier.padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(category.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    category.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Outlined.SportsBasketball, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(
                        pluralStringResource(R.plurals.category_game_count, gameCount, gameCount),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryEditorDialog(
    title: String,
    initialName: String,
    initialDescription: String,
    onSave: (name: String, description: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var description by rememberSaveable { mutableStateOf(initialDescription) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LimitedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(R.string.category_name),
                    maxLength = GameRules.MAX_CATEGORY_NAME_LENGTH,
                )
                LimitedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = stringResource(R.string.category_description),
                    maxLength = null,
                    capitalization = KeyboardCapitalization.Sentences,
                )
            }
        },
        confirmButton = {
            // A blank name is ignored by the RN app; here Save is simply disabled.
            TextButton(onClick = { onSave(name, description) }, enabled = CategoryRules.normalizeName(name).isNotEmpty()) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DeleteCategoryDialog(
    category: GameCategory,
    categories: List<GameCategory>,
    onConfirm: (replacementId: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val others = categories.filter { it.id != category.id }
    var replacementId by rememberSaveable { mutableStateOf(CategoryRules.defaultReplacementId(categories, category.id)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.AutoMirrored.Outlined.DriveFileMove, contentDescription = null) },
        title = { Text(stringResource(R.string.delete_category_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.delete_category_text, category.name))
                Text(stringResource(R.string.move_to_category), style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    others.forEach { option ->
                        ToggleButton(
                            checked = replacementId == option.id,
                            onCheckedChange = { replacementId = option.id },
                        ) { Text(option.name) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(replacementId) }) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private val previewState = CategoriesUiState(
    isLoading = false,
    categories = DefaultCategories.all,
    gameCounts = mapOf("pickup" to 12, "duel" to 3, "league" to 1),
)

@PreviewLightDark
@Composable
private fun CategoriesPreview() = BucketsTheme {
    CategoriesScreen(state = previewState, onAdd = { _, _ -> }, onUpdate = { _, _, _ -> }, onDelete = { _, _ -> })
}

@Preview(name = "Tablet", device = Devices.TABLET)
@Composable
private fun CategoriesTabletPreview() = BucketsTheme {
    CategoriesScreen(state = previewState, onAdd = { _, _ -> }, onUpdate = { _, _, _ -> }, onDelete = { _, _ -> })
}
