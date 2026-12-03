package com.example.ghichu.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ghichu.*
import com.example.ghichu.R

private const val DAY_MS = 24L * 60 * 60 * 1000

/** Thùng rác: sổ và trang đã xóa, giữ [TRASH_DAYS] ngày rồi tự xóa vĩnh viễn. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(vm: NotesViewModel) {
    BackHandler { vm.showTrash.value = false }
    val notebooks by vm.trashedNotebooks.collectAsStateWithLifecycle()
    val pages by vm.trashedPages.collectAsStateWithLifecycle()
    val liveNotebooks by vm.notebooks.collectAsStateWithLifecycle()
    val lockedIds = remember(liveNotebooks) { liveNotebooks.filter { it.notebook.locked }.map { it.notebook.id }.toSet() }
    val snackbar = remember { SnackbarHostState() }
    val msg by vm.message.collectAsStateWithLifecycle()
    val msgText = msg?.let { stringResource(it) }
    LaunchedEffect(msgText) { if (msgText != null) { snackbar.showSnackbar(msgText); vm.message.value = null } }

    var confirmEmpty by remember { mutableStateOf(false) }
    var confirmPage by remember { mutableStateOf<Note?>(null) }
    var confirmNotebook by remember { mutableStateOf<NotebookInfo?>(null) }
    val empty = notebooks.isEmpty() && pages.isEmpty()
    val now = System.currentTimeMillis()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.trash_title)) },
                navigationIcon = {
                    IconButton({ vm.showTrash.value = false }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    if (!empty) TextButton({ confirmEmpty = true }) {
                        Text(stringResource(R.string.trash_empty_btn), color = MaterialTheme.colorScheme.error)
                    }
                }
            )
        }
    ) { pad ->
        if (empty) {
            Box(Modifier.fillMaxSize().padding(pad).padding(32.dp), Alignment.Center) {
                Text(stringResource(R.string.trash_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(pad),
                contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(stringResource(R.string.trash_hint, TRASH_DAYS), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
                }
                items(notebooks, key = { "nb" + it.notebook.id }) { info ->
                    TrashCard(
                        title = info.notebook.name,
                        subtitle = pluralStringResource(R.plurals.page_count, info.pageCount, info.pageCount),
                        daysLeft = daysLeft(info.notebook.deletedAt, now),
                        notebook = true,
                        onRestore = { vm.restoreNotebook(info) },
                        onPurge = { confirmNotebook = info }
                    )
                }
                items(pages, key = { "p" + it.id }) { n ->
                    val locked = n.notebookId in lockedIds
                    val body = if (n.checklist) fromChecklist(n.content) else n.content
                    val title = when {
                        locked -> stringResource(R.string.trash_locked_page)
                        n.title.isNotBlank() -> n.title
                        body.isNotBlank() -> body.trim().lineSequence().first()
                        else -> stringResource(R.string.untitled)
                    }
                    TrashCard(
                        title = title, subtitle = null, daysLeft = daysLeft(n.deletedAt, now), notebook = false,
                        onRestore = { vm.restorePage(n) },
                        onPurge = { confirmPage = n }
                    )
                }
            }
        }
    }

    if (confirmEmpty) {
        ConfirmDialog(R.string.trash_empty_btn, stringResource(R.string.trash_empty_confirm), { confirmEmpty = false }) {
            vm.emptyTrash(); confirmEmpty = false
        }
    }
    confirmPage?.let { n ->
        ConfirmDialog(R.string.delete_forever, stringResource(R.string.delete_forever_msg), { confirmPage = null }) {
            vm.purgePage(n); confirmPage = null
        }
    }
    confirmNotebook?.let { info ->
        ConfirmDialog(R.string.delete_forever, stringResource(R.string.delete_forever_msg), { confirmNotebook = null }) {
            vm.purgeNotebook(info); confirmNotebook = null
        }
    }
}

private fun daysLeft(deletedAt: Long, now: Long): Int =
    (TRASH_DAYS - ((now - deletedAt) / DAY_MS).toInt()).coerceIn(0, TRASH_DAYS)

@Composable
private fun TrashCard(
    title: String, subtitle: String?, daysLeft: Int, notebook: Boolean, onRestore: () -> Unit, onPurge: () -> Unit
) {
    Card(
        Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(16.dp, 12.dp, 8.dp, 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (notebook) "📓" else "📄", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(subtitle, pluralStringResource(R.plurals.trash_days_left, daysLeft, daysLeft)).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onPurge) { Text(stringResource(R.string.delete_forever), color = MaterialTheme.colorScheme.error) }
                TextButton(onRestore) { Text(stringResource(R.string.trash_restore)) }
            }
        }
    }
}

@Composable
private fun ConfirmDialog(titleRes: Int, text: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(titleRes)) },
        text = { Text(text) },
        confirmButton = { TextButton(onConfirm) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
