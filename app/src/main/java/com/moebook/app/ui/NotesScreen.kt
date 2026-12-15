package com.moebook.app.ui

import com.moebook.app.i18n.tr
import com.moebook.app.i18n.trf

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moebook.app.MoebookViewModel
import com.moebook.app.data.AppFormat
import com.moebook.app.data.Collection
import com.moebook.app.data.Note
import com.moebook.app.data.NoteExporter
import java.time.LocalDate
import kotlinx.coroutines.delay

@Composable
fun NotesScreen(
    vm: MoebookViewModel,
    onOpenDrawer: () -> Unit,
    searching: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onToggleSearch: () -> Unit,
    onNewNote: () -> Unit,
    onOpenNote: (Note) -> Unit,
    onManageCollections: () -> Unit,
) {
    val context = LocalContext.current
    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var requestSearchFocus by remember { mutableStateOf(false) }
    var selectedCollectionId by rememberSaveable { mutableStateOf(vm.collections.firstOrNull()?.id) }
    var exportDialog by remember { mutableStateOf(false) }
    var exportFormat by remember { mutableStateOf(AppFormat.MARKDOWN) }
    var pendingFormat by remember { mutableStateOf<AppFormat?>(null) }
    var noteForCollection by remember { mutableStateOf<Note?>(null) }
    var noteToDelete by remember { mutableStateOf<Note?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val format = pendingFormat
        pendingFormat = null
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && uri != null && format != null) {
            vm.exportToUri(format, uri)
        }
    }

    fun export(format: AppFormat) {
        exportDialog = false
        if (vm.settings.exportTreeUri != null) {
            vm.exportToTree(format)
        } else {
            pendingFormat = format
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = format.mime
                putExtra(Intent.EXTRA_TITLE, NoteExporter.suggestedName(format))
            }
            exportLauncher.launch(intent)
        }
    }

    LaunchedEffect(vm.exportMessage) {
        vm.exportMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vm.clearExportMessage()
        }
    }

    val normalizedQuery = searchQuery.trim()
    val searchTerms = normalizedQuery.split(Regex("\\s+")).filter { it.isNotBlank() }
    val matchingNotes = remember(vm.notes, vm.collections, normalizedQuery) {
        val ordered = vm.notes.sortedWith(
            compareByDescending<Note> { it.pinned }.thenByDescending { it.createdAt }
        )
        if (searchTerms.isEmpty()) {
            ordered
        } else {
            val collectionNames = vm.collections.associate { it.id to it.name }
            ordered.filter { note ->
                searchTerms.all { term ->
                    note.title.contains(term, ignoreCase = true) ||
                        note.content.contains(term, ignoreCase = true) ||
                        note.quote.orEmpty().contains(term, ignoreCase = true) ||
                        note.bookTitle.orEmpty().contains(term, ignoreCase = true) ||
                        note.chapter.orEmpty().contains(term, ignoreCase = true) ||
                        collectionNames[note.collectionId].orEmpty().contains(term, ignoreCase = true)
                }
            }
        }
    }

    BackHandler(enabled = searching) { onToggleSearch() }

    LaunchedEffect(searching) {
        if (searching && requestSearchFocus) {
            requestSearchFocus = false
            searchFocusRequester.requestFocus()
            delay(120)
            keyboardController?.show()
        }
    }

    AppBackground {
        Column(Modifier.fillMaxSize()) {
            TopBar(
                nickname = vm.settings.nickname,
                avatarPath = vm.settings.avatarPath,
                onOpenDrawer = onOpenDrawer,
                action = {
                    IconButton(
                        onClick = {
                            if (!searching) requestSearchFocus = true
                            onToggleSearch()
                        },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = if (searching) Icons.Outlined.Close else Icons.Outlined.Search,
                            contentDescription = if (searching) tr("关闭搜索") else tr("搜索摘记"),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
            )
            if (searching) {
                SearchField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = tr("搜索标题、正文、书摘、书名或收藏夹"),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .focusRequester(searchFocusRequester),
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .padding(start = 16.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = tr("摘记"),
                        color = MaterialTheme.colorScheme.onBackground,
                        fontFamily = FontFamily.Serif,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = trf("%1\$s 条", vm.notes.size),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = { exportDialog = true },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = tr("导出摘记"), tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            val collectionNotes: Pair<Collection, List<Note>>? = selectedCollectionId?.let { id ->
                vm.collections.firstOrNull { it.id == id }?.let { col -> col to vm.orderedCollectionNotes(id) }
            }
            val allNotes = vm.uncollectedNotes()

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 110.dp),
            ) {
                if (searching) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (normalizedQuery.isBlank()) tr("全部摘记") else tr("搜索结果"),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = trf("%1\$s 条", matchingNotes.size),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                            )
                        }
                    }
                    if (matchingNotes.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 50.dp, bottom = 30.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = if (vm.notes.isEmpty()) tr("还没有摘记") else tr("没有找到匹配的摘记"),
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (vm.notes.isEmpty()) {
                                        tr("阅读时轻点页面唤出工具栏；长按一段文字，就可以复制或建成摘记。")
                                    } else {
                                        tr("换个关键词试试；标题、正文、书摘、书名和收藏夹名称都会参与搜索。")
                                    },
                                    fontSize = 13.sp,
                                    lineHeight = 21.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        items(matchingNotes, key = { it.id }) { note ->
                            NoteSwipeRow(
                                note = note,
                                onOpen = { onOpenNote(note) },
                                onPin = { vm.togglePin(note.id) },
                                onFavorite = { noteForCollection = note },
                                onDelete = { noteToDelete = note },
                            )
                        }
                    }
                } else {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = tr("收藏夹"),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onManageCollections) {
                            Text(tr("管理收藏夹"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                item {
                    if (vm.collections.isEmpty()) {
                        Text(
                            text = tr("还没有收藏夹，在「管理收藏夹」里按颜色整理你的摘记。"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            vm.collections.forEach { collection ->
                                val tone = toneFor(collection.colorKey).adaptive()
                                val isOpen = selectedCollectionId == collection.id
                                Surface(
                                    selected = isOpen,
                                    onClick = {
                                        selectedCollectionId = if (isOpen) null else collection.id
                                    },
                                    shape = RoundedCornerShape(15.dp),
                                    color = tone.soft,
                                    border = BorderStroke(
                                        if (isOpen) 1.5.dp else 1.dp,
                                        if (isOpen) tone.color else tone.soft,
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.height(48.dp).padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            Modifier
                                                .size(9.dp)
                                                .then(Modifier),
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = tone.color,
                                                content = {},
                                                modifier = Modifier.size(9.dp),
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = collection.name,
                                            color = tone.ink,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                        )
                                        Spacer(Modifier.width(2.dp))
                                        Icon(
                                            imageVector = Icons.Outlined.ExpandMore,
                                            contentDescription = null,
                                            tint = tone.color,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (collectionNotes != null) {
                    val (collection, notes) = collectionNotes
                    item {
                        val tone = toneFor(collection.colorKey).adaptive()
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = tone.soft,
                            border = BorderStroke(1.dp, tone.color.copy(alpha = 0.22f)),
                        ) {
                            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().height(26.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = tone.color,
                                        content = {},
                                        modifier = Modifier.size(9.dp),
                                    )
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        text = collection.name,
                                        color = tone.ink,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        text = trf("全部 %1\$s 条", notes.size),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp,
                                    )
                                }
                                if (notes.isEmpty()) {
                                    Text(
                                        text = tr("这个收藏夹还是空的。"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(vertical = 10.dp),
                                    )
                                } else {
                                    Column {
                                        notes.forEachIndexed { index, note ->
                                            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onOpenNote(note) }
                                                    .padding(vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Box(
                                                    Modifier
                                                        .width(2.dp)
                                                        .height(20.dp)
                                                        .then(Modifier),
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(2.dp),
                                                        color = tone.color.copy(alpha = 0.55f),
                                                        content = {},
                                                        modifier = Modifier.width(2.dp).height(20.dp),
                                                    )
                                                }
                                                Spacer(Modifier.width(9.dp))
                                                Text(
                                                    text = note.title.ifBlank { tr("未命名摘记") },
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Text(
                                                    text = formatNoteTime(note.createdAt),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontSize = 12.sp,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .height(44.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = tr("全部摘记"),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = tr("按时间"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                        )
                    }
                }
                if (vm.notes.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 50.dp, bottom = 30.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = tr("还没有摘记"),
                                fontFamily = FontFamily.Serif,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = tr("阅读时轻点页面唤出工具栏；长按一段文字，就可以复制或建成摘记。"),
                                fontSize = 13.sp,
                                lineHeight = 21.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    items(allNotes, key = { it.id }) { note ->
                        NoteSwipeRow(
                            note = note,
                            onOpen = { onOpenNote(note) },
                            onPin = { vm.togglePin(note.id) },
                            onFavorite = { noteForCollection = note },
                            onDelete = { noteToDelete = note },
                        )
                    }
                }
                }
            }
        }

        FloatingActionButton(
            onClick = onNewNote,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 18.dp),
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Icon(Icons.Outlined.Add, contentDescription = tr("新建摘记"))
        }
    }

    if (exportDialog) {
        AlertDialog(
            onDismissRequest = { exportDialog = false },
            title = { Text(tr("导出摘记")) },
            text = {
                Column {
                    Text(
                        text = trf("全部 %1\$s 条摘记与 %2\$s 个收藏夹", vm.notes.size, vm.collections.size),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    AppFormat.entries.forEach { format ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { exportFormat = format }
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = exportFormat == format,
                                onClick = { exportFormat = format },
                            )
                            Column {
                                Text(tr(format.label), fontWeight = FontWeight.Medium)
                                Text(
                                    text = when (format) {
                                        AppFormat.MARKDOWN -> tr(".md · 保留标题、引用与元数据")
                                        AppFormat.TXT -> tr(".txt · 适合快速粘贴与备份")
                                        AppFormat.PDF -> tr(".pdf · 排版成册，方便打印与分享")
                                        AppFormat.DOCX -> tr(".docx · 可继续编辑")
                                    },
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Text(
                        text = if (vm.settings.exportTreeUri != null) tr("将保存到设置中的导出位置") else tr("下一步会选择保存位置"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { export(exportFormat) }) { Text(tr("导出")) }
            },
            dismissButton = {
                TextButton(onClick = { exportDialog = false }) { Text(tr("取消")) }
            },
        )
    }

    val favoriteNote = noteForCollection
    if (favoriteNote != null) {
        AlertDialog(
            onDismissRequest = { noteForCollection = null },
            title = { Text(tr("收藏到收藏夹")) },
            text = {
                if (vm.collections.isEmpty()) {
                    Text(tr("还没有收藏夹。先创建一个，再回来整理这条摘记。"))
                } else {
                    Column {
                        vm.collections.forEach { collection ->
                            val tone = toneFor(collection.colorKey).adaptive()
                            val selected = favoriteNote.collectionId == collection.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        vm.setNoteCollection(favoriteNote.id, collection.id)
                                        noteForCollection = null
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(shape = CircleShape, color = tone.color, content = {}, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(collection.name, modifier = Modifier.weight(1f))
                                if (selected) Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        if (favoriteNote.collectionId != null) {
                            HorizontalDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        vm.setNoteCollection(favoriteNote.id, null)
                                        noteForCollection = null
                                    }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(tr("移出收藏夹"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (vm.collections.isEmpty()) {
                    TextButton(onClick = {
                        noteForCollection = null
                        onManageCollections()
                    }) { Text(tr("管理收藏夹")) }
                }
            },
            dismissButton = {
                TextButton(onClick = { noteForCollection = null }) { Text(tr("取消")) }
            },
        )
    }

    val deletingNote = noteToDelete
    if (deletingNote != null) {
        AlertDialog(
            onDismissRequest = { noteToDelete = null },
            title = { Text(tr("删除这条摘记？")) },
            text = { Text(trf("「%1\$s」删除后无法恢复。", deletingNote.title.ifBlank { tr("未命名摘记") })) },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteNote(deletingNote.id)
                    noteToDelete = null
                }) { Text(tr("删除"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { noteToDelete = null }) { Text(tr("取消")) }
            },
        )
    }
}

@Composable
private fun NoteSwipeRow(
    note: Note,
    onOpen: () -> Unit,
    onPin: () -> Unit,
    onFavorite: () -> Unit,
    onDelete: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
    ) {
        val cardWidth = maxWidth
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .height(96.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onOpen,
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .width(cardWidth)
                    .height(96.dp),
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = note.title.ifBlank { tr("未命名摘记") },
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = formatNoteTime(note.createdAt),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    val preview = note.quote?.takeIf { it.isNotBlank() }?.let { "“${it.replace('\n', ' ')}”" } ?: note.content
                    Text(
                        text = preview.ifBlank { tr("（没有正文）") },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.weight(1f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (note.pinned) {
                            Icon(
                                Icons.Outlined.PushPin,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(tr("置顶"), color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(5.dp))
                        }
                        Text(
                            text = note.bookTitle?.let { trf("《%1\$s》", it) } ?: tr("随手记"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Row(Modifier.height(96.dp)) {
                SwipeAction(tr("置顶"), Icons.Outlined.PushPin, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, onPin)
                SwipeAction(tr("收藏"), Icons.Outlined.Folder, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, onFavorite)
                SwipeAction(tr("删除"), Icons.Outlined.Delete, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, onDelete)
            }
        }
    }
}

@Composable
private fun SwipeAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    background: Color,
    foreground: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = background,
        modifier = Modifier.width(52.dp).fillMaxHeight(),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = label, tint = foreground, modifier = Modifier.size(19.dp))
            Spacer(Modifier.height(2.dp))
            Text(label, color = foreground, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}
