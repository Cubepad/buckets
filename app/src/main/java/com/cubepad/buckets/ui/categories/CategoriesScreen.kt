package com.cubepad.buckets.ui.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cubepad.buckets.R
import com.cubepad.buckets.game.CategoryRules
import com.cubepad.buckets.game.DefaultCategories
import com.cubepad.buckets.game.GameCategory
import com.cubepad.buckets.game.GameRules
import com.cubepad.buckets.ui.components.BucketsFlexibleTopAppBar
import com.cubepad.buckets.ui.components.EmptyState
import com.cubepad.buckets.ui.components.LimitedTextField
import com.cubepad.buckets.ui.components.TooltipIconButton
import com.cubepad.buckets.ui.components.rememberCollapsingScrollBehavior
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
    val listState = rememberLazyListState()
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }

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
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                state = listState,
                modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 8.dp,
                    // Room for the FAB.
                    bottom = padding.calculateBottomPadding() + 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                if (state.categories.isEmpty()) {
                    item(key = "empty") { EmptyState(Icons.Outlined.FolderOff, stringResource(R.string.no_categories)) }
                }
                itemsIndexed(state.categories, key = { _, it -> it.id }) { index, category ->
                    SegmentedListItem(
                        shapes = ListItemDefaults.segmentedShapes(index = index, count = state.categories.size),
                        leadingContent = { CategoryBadge() },
                        supportingContent = { Text(category.description) },
                        trailingContent = {
                            Row {
                                TooltipIconButton(Icons.Outlined.Edit, stringResource(R.string.rename), { editorTarget = category.id })
                                TooltipIconButton(
                                    Icons.Outlined.Delete,
                                    stringResource(R.string.delete),
                                    { deletingId = category.id },
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        },
                        modifier = Modifier.animateItem(),
                    ) {
                        Text(category.name)
                    }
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

@Composable
private fun CategoryBadge() {
    Box(
        Modifier.size(40.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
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
        icon = { Icon(Icons.Outlined.Folder, contentDescription = null) },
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

@PreviewLightDark
@Composable
private fun CategoriesPreview() = BucketsTheme(dynamicColor = false) {
    CategoriesScreen(
        state = CategoriesUiState(isLoading = false, categories = DefaultCategories.all),
        onAdd = { _, _ -> },
        onUpdate = { _, _, _ -> },
        onDelete = { _, _ -> },
    )
}
