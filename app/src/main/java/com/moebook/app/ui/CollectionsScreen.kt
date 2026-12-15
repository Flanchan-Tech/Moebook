package com.moebook.app.ui

import com.moebook.app.i18n.tr
import com.moebook.app.i18n.trf

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moebook.app.MoebookViewModel
import com.moebook.app.data.Collection
import com.moebook.app.data.Note

@Composable
fun CollectionsScreen(
    vm: MoebookViewModel,
    onBack: () -> Unit,
) {
    var showNewDialog by remember { mutableStateOf(false) }
    var collectionToDelete by remember { mutableStateOf<Collection?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SubPageTopBar(
            title = tr("收藏夹管理"),
            onBack = onBack,
            actionLabel = tr("新建"),
            onAction = { showNewDialog = true },
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    Icons.Outlined.PushPin,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = tr("收藏夹会固定在摘记页最上方；颜色只用于区分内容，不会改变摘记本身。"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 19.sp,
                )
            }

            vm.collections.sortedBy { it.createdAt }.forEach { collection ->
                val tone = toneFor(collection.colorKey).adaptive()
                val count = vm.notes.count { it.collectionId == collection.id }
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(14.dp), color = tone.color, modifier = Modifier.size(40.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Folder, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = collection.name,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = trf("%1\$s 条摘记 · 置顶显示", count),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp,
                                )
                            }
                            IconButton(onClick = { collectionToDelete = collection }) {
                                Icon(Icons.Outlined.Delete, contentDescription = trf("删除 %1\$s", collection.name), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = tone.soft,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = tr("颜色"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp,
                                    modifier = Modifier.width(32.dp),
                                )
                                collectionTones.forEach { sw ->
                                    val selected = sw.key == collection.colorKey
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clickable { vm.setCollectionColor(collection.id, sw.key) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .then(
                                                    if (selected) Modifier.border(4.dp, MaterialTheme.colorScheme.surface, CircleShape) else Modifier
                                                )
                                                .then(
                                                    if (selected) Modifier.border(1.5.dp, sw.color, CircleShape) else Modifier
                                                )
                                                .background(sw.color, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (selected) {
                                                Icon(Icons.Outlined.Check, contentDescription = trf("已选择%1\$s", tr(sw.label)), tint = Color.White, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { showNewDialog = true },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(20.dp),
            ) {
                Icon(Icons.Outlined.Folder, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr("新建收藏夹"), fontWeight = FontWeight.SemiBold)
            }
            Text(
                text = tr("删除收藏夹只会移除分类，不会删除其中的摘记。摘记会回到「全部摘记」中。"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 19.sp,
                modifier = Modifier.padding(top = 12.dp, bottom = 16.dp),
            )
        }
    }

    if (showNewDialog) {
        NewCollectionDialog(
            onDismiss = { showNewDialog = false },
            onCreate = { name, colorKey ->
                vm.addCollection(name, colorKey)
                showNewDialog = false
            },
        )
    }

    val deleting = collectionToDelete
    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { collectionToDelete = null },
            title = { Text(tr("删除收藏夹？")) },
            text = { Text(trf("「%1\$s」中的摘记不会被删除，它们会回到「全部摘记」。", deleting.name)) },
            confirmButton = {
                TextButton(onClick = { vm.deleteCollection(deleting.id); collectionToDelete = null }) {
                    Text(tr("删除"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { collectionToDelete = null }) { Text(tr("取消")) } },
        )
    }
}

@Composable
private fun NewCollectionDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(tr("新收藏夹")) }
    var colorKey by remember { mutableStateOf("rust") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("新建收藏夹")) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(20) },
                    label = { Text(tr("名称")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(14.dp))
                Text(tr("颜色"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    collectionTones.forEach { tone ->
                        val selected = tone.key == colorKey
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clickable { colorKey = tone.key },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .then(if (selected) Modifier.border(4.dp, MaterialTheme.colorScheme.surface, CircleShape) else Modifier)
                                    .then(if (selected) Modifier.border(1.5.dp, tone.color, CircleShape) else Modifier)
                                    .background(tone.color, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) Icon(Icons.Outlined.Check, contentDescription = trf("已选择%1\$s", tr(tone.label)), tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(name, colorKey) },
                enabled = name.isNotBlank(),
            ) { Text(tr("创建")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("取消")) } },
    )
}
