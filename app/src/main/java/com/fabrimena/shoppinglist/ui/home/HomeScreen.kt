package com.fabrimena.shoppinglist.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabrimena.shoppinglist.R
import com.fabrimena.shoppinglist.data.local.NoteType
import com.fabrimena.shoppinglist.ui.appViewModel
import com.fabrimena.shoppinglist.ui.components.ConfirmDeleteDialog
import com.fabrimena.shoppinglist.ui.theme.Accent
import com.fabrimena.shoppinglist.ui.theme.OnAccent
import com.fabrimena.shoppinglist.ui.theme.Outline
import com.fabrimena.shoppinglist.ui.theme.SurfaceCard
import com.fabrimena.shoppinglist.ui.theme.SurfaceRaised
import com.fabrimena.shoppinglist.ui.theme.TextMuted
import com.fabrimena.shoppinglist.ui.theme.TextPrimary
import com.fabrimena.shoppinglist.ui.theme.TextSecondary

@Composable
fun HomeRoute(onOpenNote: (id: Long, type: NoteType) -> Unit) {
    val viewModel = appViewModel { HomeViewModel(it.notesRepository) }
    val notes by viewModel.notes.collectAsStateWithLifecycle()

    HomeScreen(
        notes = notes,
        onOpenNote = { onOpenNote(it.id, it.type) },
        onCreateNote = { type -> viewModel.createNote(type) { id -> onOpenNote(id, type) } },
        onDeleteNote = viewModel::deleteNote,
    )
}

@Composable
fun HomeScreen(
    notes: List<NoteSummary>?,
    onOpenNote: (NoteSummary) -> Unit,
    onCreateNote: (NoteType) -> Unit,
    onDeleteNote: (Long) -> Unit,
) {
    var noteToDelete by remember { mutableStateOf<NoteSummary?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = { CreateButtons(onCreateNote) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 160.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "header", contentType = "header") {
                Text(
                    text = stringResource(R.string.home_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp),
                )
            }
            when {
                notes == null -> Unit
                notes.isEmpty() -> item(key = "empty", contentType = "empty") { EmptyHome() }
                else -> items(notes, key = { it.id }, contentType = { it.type }) { note ->
                    NoteCard(
                        note = note,
                        onClick = { onOpenNote(note) },
                        onLongClick = { noteToDelete = note },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }

    noteToDelete?.let { note ->
        ConfirmDeleteDialog(
            title = stringResource(
                if (note.type == NoteType.CHECKLIST) R.string.dialog_delete_list_title else R.string.dialog_delete_note_title,
            ),
            onConfirm = {
                onDeleteNote(note.id)
                noteToDelete = null
            },
            onDismiss = { noteToDelete = null },
        )
    }
}

@Composable
private fun CreateButtons(onCreateNote: (NoteType) -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SmallFloatingActionButton(
            onClick = { onCreateNote(NoteType.TEXT) },
            containerColor = SurfaceRaised,
            contentColor = TextPrimary,
        ) {
            Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.action_new_note))
        }
        // La lista de compras es lo más usado, por eso tiene el botón principal.
        FloatingActionButton(
            onClick = { onCreateNote(NoteType.CHECKLIST) },
            containerColor = Accent,
            contentColor = OnAccent,
        ) {
            Icon(Icons.Filled.ShoppingCart, contentDescription = stringResource(R.string.action_new_list))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteCard(
    note: NoteSummary,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SurfaceCard)
            .border(1.dp, Outline, shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        when (note.type) {
            NoteType.TEXT -> TextNotePreview(note)
            NoteType.CHECKLIST -> ChecklistPreview(note)
        }
    }
}

@Composable
private fun TextNotePreview(note: NoteSummary) {
    if (note.title.isNotEmpty()) {
        Text(
            text = note.title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
    when {
        note.preview.isNotEmpty() -> Text(
            text = note.preview,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = 6,
            overflow = TextOverflow.Ellipsis,
        )

        note.title.isEmpty() -> MutedLabel(stringResource(R.string.note_empty_preview))
    }
}

@Composable
private fun ChecklistPreview(note: NoteSummary) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Filled.ShoppingCart,
            contentDescription = null,
            tint = Accent,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = note.title.ifEmpty { stringResource(R.string.list_title_hint) },
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    if (note.pendingCount == 0 && note.checkedCount == 0) {
        MutedLabel(stringResource(R.string.list_empty_preview))
        return
    }
    note.pendingItems.forEach { item ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(12.dp)
                    .border(1.5.dp, TextMuted, CircleShape),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = item,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    val hiddenPending = note.pendingCount - note.pendingItems.size
    val footer = listOfNotNull(
        if (hiddenPending > 0) stringResource(R.string.list_more_pending, hiddenPending) else null,
        if (note.checkedCount > 0) stringResource(R.string.list_checked_count, note.checkedCount) else null,
    )
    if (footer.isNotEmpty()) {
        MutedLabel(footer.joinToString(separator = "  ·  "))
    }
}

@Composable
private fun MutedLabel(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
}

@Composable
private fun EmptyHome() {
    Text(
        text = stringResource(R.string.home_empty),
        style = MaterialTheme.typography.bodyLarge,
        color = TextMuted,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 64.dp),
    )
}
