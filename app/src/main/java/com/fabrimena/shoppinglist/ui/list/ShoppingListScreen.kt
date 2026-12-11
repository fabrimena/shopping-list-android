package com.fabrimena.shoppinglist.ui.list

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabrimena.shoppinglist.R
import com.fabrimena.shoppinglist.data.local.ListItemEntity
import com.fabrimena.shoppinglist.domain.Suggestion
import com.fabrimena.shoppinglist.ui.appViewModel
import com.fabrimena.shoppinglist.ui.components.ConfirmDeleteDialog
import com.fabrimena.shoppinglist.ui.components.EditorTopBar
import com.fabrimena.shoppinglist.ui.components.MenuAction
import com.fabrimena.shoppinglist.ui.components.PlainTextField
import com.fabrimena.shoppinglist.ui.theme.Accent
import com.fabrimena.shoppinglist.ui.theme.Background
import com.fabrimena.shoppinglist.ui.theme.EditorTextStyle
import com.fabrimena.shoppinglist.ui.theme.OnAccent
import com.fabrimena.shoppinglist.ui.theme.Outline
import com.fabrimena.shoppinglist.ui.theme.SurfaceCard
import com.fabrimena.shoppinglist.ui.theme.SurfaceRaised
import com.fabrimena.shoppinglist.ui.theme.TextMuted
import com.fabrimena.shoppinglist.ui.theme.TextPrimary
import com.fabrimena.shoppinglist.ui.theme.TextSecondary
import kotlinx.coroutines.launch

/**
 * @param onBack vuelve a la pantalla anterior y devuelve `true` si la navegación ocurrió.
 */
@Composable
fun ShoppingListRoute(noteId: Long, onBack: () -> Boolean) {
    val viewModel = appViewModel { ShoppingListViewModel(noteId, it.notesRepository, it.applicationScope) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    val alreadyPendingSuffix = stringResource(R.string.item_already_pending)
    val mergedSuffix = stringResource(R.string.item_merged)

    val exit: () -> Unit = { if (onBack()) viewModel.finish() }
    BackHandler(onBack = exit)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.saveNow() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ShoppingListEvent.AlreadyPending -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    launch { snackbarHostState.showSnackbar("${event.text} $alreadyPendingSuffix") }
                }

                is ShoppingListEvent.Merged -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    launch { snackbarHostState.showSnackbar("${event.text} $mergedSuffix") }
                }
            }
        }
    }

    ShoppingListScreen(
        title = viewModel.title,
        input = viewModel.input,
        state = state,
        snackbarHostState = snackbarHostState,
        onTitleChange = viewModel::onTitleChange,
        onInputChange = viewModel::onInputChange,
        onSubmit = viewModel::submitInput,
        onPickSuggestion = viewModel::pickSuggestion,
        onToggle = viewModel::toggle,
        onDeleteItem = viewModel::deleteItem,
        editingItemId = viewModel.editingItemId,
        onStartEdit = viewModel::startEditing,
        onFinishEdit = viewModel::finishEditing,
        onStopEdit = viewModel::stopEditing,
        onCommitEdit = viewModel::commitEdit,
        onBack = exit,
        onUncheckAll = viewModel::uncheckAll,
        onDeleteChecked = viewModel::deleteChecked,
        onDeleteList = { showDeleteDialog = true },
    )

    if (showDeleteDialog) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.dialog_delete_list_title),
            onConfirm = {
                showDeleteDialog = false
                viewModel.deleteList()
                onBack()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}

@Composable
fun ShoppingListScreen(
    title: String,
    input: String,
    state: ShoppingListUiState,
    snackbarHostState: SnackbarHostState,
    onTitleChange: (String) -> Unit,
    onInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onPickSuggestion: (Suggestion) -> Unit,
    onToggle: (ListItemEntity) -> Unit,
    onDeleteItem: (ListItemEntity) -> Unit,
    editingItemId: Long?,
    onStartEdit: (ListItemEntity) -> Unit,
    onFinishEdit: (ListItemEntity) -> Unit,
    onStopEdit: () -> Unit,
    onCommitEdit: (ListItemEntity, String) -> Unit,
    onBack: () -> Unit,
    onUncheckAll: () -> Unit,
    onDeleteChecked: () -> Unit,
    onDeleteList: () -> Unit,
) {
    val inputFocus = remember { FocusRequester() }
    var checkedExpanded by rememberSaveable { mutableStateOf(true) }
    val keyboardAware = WindowInsets.ime.union(WindowInsets.navigationBars)

    // Mientras se edita un artículo, "atrás" termina la edición en lugar de salir de la lista.
    BackHandler(enabled = editingItemId != null, onBack = onStopEdit)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(keyboardAware),
        ) {
            EditorTopBar(
                onBack = onBack,
                actions = buildList<MenuAction> {
                    if (state.checked.isNotEmpty()) {
                        add(MenuAction(stringResource(R.string.menu_uncheck_all), onClick = onUncheckAll))
                        add(MenuAction(stringResource(R.string.menu_delete_checked), onClick = onDeleteChecked))
                    }
                    add(MenuAction(stringResource(R.string.menu_delete_list), destructive = true, onClick = onDeleteList))
                },
            )
            PlainTextField(
                value = title,
                onValueChange = onTitleChange,
                placeholder = stringResource(R.string.list_title_hint),
                textStyle = MaterialTheme.typography.headlineSmall.copy(color = TextPrimary, fontWeight = FontWeight.SemiBold),
                maxLines = 2,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next,
                ),
                keyboardActions = KeyboardActions(onNext = { inputFocus.requestFocus() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(8.dp))
            ItemList(
                state = state,
                checkedExpanded = checkedExpanded,
                onToggleExpanded = { checkedExpanded = !checkedExpanded },
                actions = ItemActions(
                    editingItemId = editingItemId,
                    onToggle = onToggle,
                    onDelete = onDeleteItem,
                    onStartEdit = onStartEdit,
                    onFinishEdit = onFinishEdit,
                    onCommitEdit = onCommitEdit,
                ),
                modifier = Modifier.weight(1f),
            )
            SuggestionPanel(suggestions = state.suggestions, onPick = onPickSuggestion)
            AddItemBar(
                input = input,
                onInputChange = onInputChange,
                onSubmit = onSubmit,
                focusRequester = inputFocus,
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(keyboardAware)
                .padding(bottom = 76.dp),
        )
    }

    // Una lista nueva abre con el teclado listo para agregar artículos.
    LaunchedEffect(state.isLoaded) {
        if (state.isLoaded && state.isEmpty && title.isEmpty()) inputFocus.requestFocus()
    }
}

@Composable
private fun ItemList(
    state: ShoppingListUiState,
    checkedExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    actions: ItemActions,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 12.dp),
    ) {
        if (state.isLoaded && state.isEmpty) {
            item(key = "empty", contentType = "empty") {
                Text(
                    text = stringResource(R.string.list_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 48.dp),
                )
            }
        }

        items(state.pending, key = { it.id }, contentType = { "item" }) { item ->
            ItemRow(item = item, actions = actions, modifier = Modifier.animateItem())
        }

        if (state.checked.isNotEmpty()) {
            item(key = "checked-header", contentType = "header") {
                CheckedHeader(
                    count = state.checked.size,
                    expanded = checkedExpanded,
                    onClick = onToggleExpanded,
                    modifier = Modifier.animateItem(),
                )
            }
            if (checkedExpanded) {
                items(state.checked, key = { it.id }, contentType = { "item" }) { item ->
                    ItemRow(item = item, actions = actions, modifier = Modifier.animateItem())
                }
            }
        }
    }
}

/** Estado de edición y acciones que comparten todas las filas de la lista. */
@Immutable
private class ItemActions(
    val editingItemId: Long?,
    val onToggle: (ListItemEntity) -> Unit,
    val onDelete: (ListItemEntity) -> Unit,
    val onStartEdit: (ListItemEntity) -> Unit,
    val onFinishEdit: (ListItemEntity) -> Unit,
    val onCommitEdit: (ListItemEntity, String) -> Unit,
)

/** Tocar la fila marca o desmarca el artículo; mantenerla presionada permite editar su texto. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ItemRow(
    item: ListItemEntity,
    actions: ItemActions,
    modifier: Modifier = Modifier,
) {
    val isEditing = actions.editingItemId == item.id

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .then(if (isEditing) Modifier.background(SurfaceCard) else Modifier)
            .combinedClickable(
                onClick = { if (!isEditing) actions.onToggle(item) },
                onLongClick = { actions.onStartEdit(item) },
                onLongClickLabel = stringResource(R.string.item_edit),
            )
            .padding(start = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = item.checked,
            onCheckedChange = { actions.onToggle(item) },
            colors = CheckboxDefaults.colors(
                checkedColor = Accent,
                uncheckedColor = TextSecondary,
                checkmarkColor = OnAccent,
            ),
        )
        if (isEditing) {
            ItemEditField(
                initialText = item.text,
                onDone = { actions.onFinishEdit(item) },
                onSave = { text -> actions.onCommitEdit(item, text) },
                modifier = Modifier.weight(1f),
            )
        } else {
            Text(
                text = item.text,
                style = MaterialTheme.typography.bodyLarge,
                color = if (item.checked) TextMuted else TextPrimary,
                textDecoration = if (item.checked) TextDecoration.LineThrough else null,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp),
            )
        }
        IconButton(onClick = { actions.onDelete(item) }) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.item_delete),
                tint = TextMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Campo para editar un artículo en su propia fila. Se abre con el teclado y el cursor al final.
 * El texto se guarda una sola vez, cuando el campo desaparece: al confirmar con el teclado, al tocar
 * fuera, al presionar atrás, al editar otro artículo o al salir de la lista.
 */
@Composable
private fun ItemEditField(
    initialText: String,
    onDone: () -> Unit,
    onSave: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    var value by remember { mutableStateOf(TextFieldValue(initialText, TextRange(initialText.length))) }
    var hadFocus by remember { mutableStateOf(false) }
    val currentOnSave by rememberUpdatedState(onSave)

    BasicTextField(
        value = value,
        onValueChange = { value = it },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
        cursorBrush = SolidColor(Accent),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = modifier
            .padding(vertical = 12.dp)
            .focusRequester(focusRequester)
            .onFocusChanged { focus ->
                if (focus.isFocused) {
                    hadFocus = true
                } else if (hadFocus) {
                    onDone()
                }
            },
    )

    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    DisposableEffect(Unit) {
        onDispose { currentOnSave(value.text) }
    }
}

@Composable
private fun CheckedHeader(
    count: Int,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(color = Outline, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.list_checked_header, count),
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = TextSecondary,
            )
        }
    }
}

@Composable
private fun SuggestionPanel(
    suggestions: List<Suggestion>,
    onPick: (Suggestion) -> Unit,
) {
    if (suggestions.isEmpty()) return
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(shape)
            .background(SurfaceCard)
            .border(1.dp, Outline, shape),
    ) {
        suggestions.forEach { suggestion ->
            val isReuse = suggestion.source == Suggestion.Source.CHECKED_IN_LIST
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPick(suggestion) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (isReuse) Icons.Filled.Refresh else Icons.Filled.Add,
                    contentDescription = null,
                    tint = Accent,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = suggestion.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(if (isReuse) R.string.suggestion_checked else R.string.suggestion_other_list),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted,
                )
            }
        }
    }
}

@Composable
private fun AddItemBar(
    input: String,
    onInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
    focusRequester: FocusRequester,
) {
    val shape = RoundedCornerShape(24.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = input,
            onValueChange = onInputChange,
            singleLine = true,
            textStyle = EditorTextStyle,
            cursorBrush = SolidColor(Accent),
            // Al confirmar el teclado no se cierra, para agregar varios artículos seguidos.
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(SurfaceCard)
                        .border(1.dp, Outline, shape)
                        .padding(horizontal = 18.dp, vertical = 13.dp),
                ) {
                    if (input.isEmpty()) {
                        Text(
                            text = stringResource(R.string.list_add_hint),
                            style = EditorTextStyle.copy(color = TextMuted),
                        )
                    }
                    innerTextField()
                }
            },
        )
        Spacer(Modifier.width(8.dp))
        FilledIconButton(
            onClick = onSubmit,
            enabled = input.isNotBlank(),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = Accent,
                contentColor = OnAccent,
                disabledContainerColor = SurfaceRaised,
                disabledContentColor = TextMuted,
            ),
            modifier = Modifier.size(48.dp),
        ) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.list_add))
        }
    }
}
