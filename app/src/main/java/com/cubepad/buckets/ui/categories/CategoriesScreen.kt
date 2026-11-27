package com.cubepad.buckets.ui.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cubepad.buckets.R
import com.cubepad.buckets.game.CategoryRules
import com.cubepad.buckets.game.DefaultCategories
import com.cubepad.buckets.game.GameCategory
import com.cubepad.buckets.game.GameRules
import com.cubepad.buckets.ui.components.BucketsTopAppBar
import com.cubepad.buckets.ui.components.LimitedTextField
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

/** Which dialog is open. Saved as a string so it survives rotation. */
private const val ADD = "\u0000add"

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CategoriesScreen(
    state: CategoriesUiState,
    onAdd: (name: String, description: String) -> Unit,
    onUpdate: (id: String, name: String, description: String) -> Unit,
    onDelete: (id: String, replacementId: String?) -> Unit,
) {
    // ADD for the "New category" dialog, otherwise the id of the category being edited.
    var editorTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingId by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(topBar = { BucketsTopAppBar(title = stringResource(R.string.categories_title)) }) { padding ->
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { ContainedLoadingIndicator() }
            return@Scaffold
        }
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "add") {
                    Button(
                        onClick = { editorTarget = ADD },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text(stringResource(R.string.add_category), modifier = Modifier.padding(start = ButtonDefaults.IconSpacing))
                    }
                }
                items(state.categories, key = { it.id }) { category ->
                    CategoryCard(
                        category = category,
                        onRename = { editorTarget = category.id },
                        onDelete = { deletingId = category.id },
                        modifier = Modifier.animateItem(),
                    )
                }
                if (state.categories.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            text = stringResource(R.string.no_categories),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 50.dp),
                        )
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
private fun CategoryCard(
    category: GameCategory,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        ListItem(
            modifier = Modifier.padding(vertical = 4.dp),
            supportingContent = { Text(category.description, style = MaterialTheme.typography.bodySmall) },
            trailingContent = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onRename) { Text(stringResource(R.string.rename)) }
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text(stringResource(R.string.delete)) }
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        ) {
            Text(category.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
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
            // Blank names are ignored by the RN app; here Save is simply disabled.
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
        title = { Text(stringResource(R.string.delete_category_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.delete_category_text, category.name))
                OutlinedTextField(
                    value = others.firstOrNull { it.id == replacementId }?.name.orEmpty(),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.move_to_category)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
private fun CategoriesPreview() {
    BucketsTheme(dynamicColor = false) {
        CategoriesScreen(
            state = CategoriesUiState(isLoading = false, categories = DefaultCategories.all),
            onAdd = { _, _ -> },
            onUpdate = { _, _, _ -> },
            onDelete = { _, _ -> },
        )
    }
}
