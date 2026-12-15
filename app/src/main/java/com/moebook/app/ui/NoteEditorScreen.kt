package com.moebook.app.ui

import com.moebook.app.i18n.tr
import com.moebook.app.i18n.trf

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moebook.app.MoebookViewModel
import com.moebook.app.data.Note
import java.util.UUID

@Composable
fun NoteEditorScreen(
    vm: MoebookViewModel,
    noteId: String?,
    bookId: String?,
    bookTitle: String?,
    chapter: String?,
    initialQuote: String?,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val existing = remember(noteId, vm.notes) { noteId?.let { id -> vm.notes.firstOrNull { it.id == id } } }
    var title by remember(noteId) { mutableStateOf(existing?.title ?: "") }
    var content by remember(noteId) { mutableStateOf(existing?.content ?: "") }
    var collectionId by remember(noteId) { mutableStateOf(existing?.collectionId) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    val quote = existing?.quote ?: initialQuote
    val resolvedBookTitle = existing?.bookTitle ?: bookTitle
    val resolvedChapter = existing?.chapter ?: chapter
    val resolvedBookId = existing?.bookId ?: bookId
    val isDirty = if (existing != null) {
        title != existing.title || content != existing.content || collectionId != existing.collectionId
    } else {
        title.isNotBlank() || content.isNotBlank() || !initialQuote.isNullOrBlank()
    }

    BackHandler(enabled = isDirty) { showDiscardDialog = true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
    ) {
        SubPageTopBar(
            title = if (existing == null) tr("新建摘记") else tr("编辑摘记"),
            onBack = { if (isDirty) showDiscardDialog = true else onBack() },
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            if (!quote.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                ) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.FormatQuote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(16.dp).height(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            val source = buildString {
                                append(tr("摘自"))
                                if (!resolvedBookTitle.isNullOrBlank()) append("《$resolvedBookTitle》")
                                if (!resolvedChapter.isNullOrBlank()) append(" · $resolvedChapter")
                            }
                            Text(
                                text = source,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "“${quote.trim()}”",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = FontFamily.Serif,
                            fontSize = 15.sp,
                            lineHeight = 25.sp,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(80) },
                label = { Text(tr("标题")) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = content,
                onValueChange = { content = it.take(4000) },
                label = { Text(tr("我的想法")) },
                minLines = 5,
                maxLines = 12,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (existing != null) {
                    trf("编辑于 %1\$s", formatNoteTime(existing.updatedAt))
                } else {
                    tr("保存后会出现在「全部摘记」")
                },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${content.length} / 4000",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().height(36.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(tr("归入收藏夹"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (vm.collections.isEmpty()) {
                Text(
                    text = tr("还没有收藏夹。保存后可以在摘记页创建并收藏。"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 19.sp,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    vm.collections.forEach { collection ->
                        val tone = toneFor(collection.colorKey).adaptive()
                        val selected = collectionId == collection.id
                        Surface(
                            selected = selected,
                            onClick = { collectionId = if (selected) null else collection.id },
                            shape = RoundedCornerShape(15.dp),
                            color = tone.soft,
                            border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) tone.color else tone.soft),
                        ) {
                            Row(
                                modifier = Modifier.height(48.dp).padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(shape = CircleShape, color = tone.color, content = {}, modifier = Modifier.width(9.dp).height(9.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(collection.name, color = tone.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        Surface(color = MaterialTheme.colorScheme.background, tonalElevation = 2.dp, modifier = Modifier.navigationBarsPadding()) {
            Button(
                onClick = {
                    val finalTitle = title.trim()
                    val finalContent = content.trim()
                    val finalQuote = quote?.trim()?.takeIf { it.isNotBlank() }
                    if (finalTitle.isBlank() && finalContent.isBlank() && finalQuote.isNullOrBlank()) {
                        Toast.makeText(context, tr("写点什么再保存吧"), Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val now = System.currentTimeMillis()
                    val note = existing?.copy(
                        title = finalTitle.ifBlank { tr("未命名摘记") },
                        content = finalContent,
                        quote = finalQuote,
                        collectionId = collectionId,
                        updatedAt = now,
                    ) ?: Note(
                        id = UUID.randomUUID().toString(),
                        title = finalTitle.ifBlank { finalContent.take(14).ifBlank { tr("未命名摘记") } },
                        content = finalContent,
                        quote = finalQuote,
                        bookId = resolvedBookId,
                        bookTitle = resolvedBookTitle,
                        chapter = resolvedChapter,
                        collectionId = collectionId,
                        createdAt = now,
                        updatedAt = now,
                    )
                    vm.saveNote(note)
                    onBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .height(50.dp),
            ) {
                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.width(18.dp).height(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("保存摘记"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(tr("内容未保存")) },
            text = {
                Text(
                    text = tr("当前修改尚未保存，确定退出编辑吗？"),
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onBack()
                }) {
                    Text(tr("确定退出"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text(tr("继续编辑")) }
            },
        )
    }
}
