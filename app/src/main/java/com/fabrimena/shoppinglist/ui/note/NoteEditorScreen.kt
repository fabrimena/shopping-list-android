package com.fabrimena.shoppinglist.ui.note

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.fabrimena.shoppinglist.R
import com.fabrimena.shoppinglist.ui.appViewModel
import com.fabrimena.shoppinglist.ui.components.ConfirmDeleteDialog
import com.fabrimena.shoppinglist.ui.components.EditorTopBar
import com.fabrimena.shoppinglist.ui.components.MenuAction
import com.fabrimena.shoppinglist.ui.components.PlainTextField
import com.fabrimena.shoppinglist.ui.theme.Background
import com.fabrimena.shoppinglist.ui.theme.EditorTextStyle
import com.fabrimena.shoppinglist.ui.theme.TextPrimary

/**
 * @param onBack vuelve a la pantalla anterior y devuelve `true` si la navegación ocurrió
 * (se ignora si ya hay una transición en curso).
 */
@Composable
fun NoteEditorRoute(noteId: Long, onBack: () -> Boolean) {
    val viewModel = appViewModel { NoteEditorViewModel(noteId, it.notesRepository, it.applicationScope) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    val exit: () -> Unit = { if (onBack()) viewModel.finish() }
    BackHandler(onBack = exit)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.saveNow() }

    NoteEditorScreen(
        title = viewModel.title,
        content = viewModel.content,
        isLoaded = viewModel.isLoaded,
        onTitleChange = viewModel::onTitleChange,
        onContentChange = viewModel::onContentChange,
        onBack = exit,
        onDelete = { showDeleteDialog = true },
    )

    if (showDeleteDialog) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.dialog_delete_note_title),
            onConfirm = {
                showDeleteDialog = false
                viewModel.delete()
                onBack()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}

@Composable
fun NoteEditorScreen(
    title: String,
    content: String,
    isLoaded: Boolean,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onBack: () -> Unit,
    onDelete: () -> Unit,
) {
    val contentFocus = remember { FocusRequester() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars)),
    ) {
        EditorTopBar(
            onBack = onBack,
            actions = listOf(
                MenuAction(stringResource(R.string.menu_delete_note), destructive = true, onClick = onDelete),
            ),
        )
        if (isLoaded) {
            NoteFields(
                title = title,
                content = content,
                onTitleChange = onTitleChange,
                onContentChange = onContentChange,
                contentFocus = contentFocus,
            )
        }
    }

    // Una nota nueva abre directamente con el teclado listo para escribir.
    LaunchedEffect(isLoaded) {
        if (isLoaded && title.isEmpty() && content.isEmpty()) contentFocus.requestFocus()
    }
}

@Composable
private fun ColumnScope.NoteFields(
    title: String,
    content: String,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    contentFocus: FocusRequester,
) {
    PlainTextField(
        value = title,
        onValueChange = onTitleChange,
        placeholder = stringResource(R.string.note_title_hint),
        textStyle = MaterialTheme.typography.headlineSmall.copy(color = TextPrimary, fontWeight = FontWeight.SemiBold),
        maxLines = 3,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Next,
        ),
        keyboardActions = KeyboardActions(onNext = { contentFocus.requestFocus() }),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
    )
    Spacer(Modifier.height(12.dp))
    PlainTextField(
        value = content,
        onValueChange = onContentChange,
        placeholder = stringResource(R.string.note_content_hint),
        textStyle = EditorTextStyle,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
            .focusRequester(contentFocus),
    )
}
