package com.moebook.app.ui

import com.moebook.app.i18n.tr

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import com.moebook.app.MoebookViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ImportScreen(
    vm: MoebookViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { vm.clearImportMessage() }
    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) vm.importUris(uris)
    }
    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            scope.launch {
                val uris = collectBookUris(context, uri)
                if (uris.isEmpty()) {
                    vm.showImportMessage(tr("这个文件夹里没有找到支持的文件（EPUB、TXT、PDF、MOBI、DOCX）。"))
                } else {
                    vm.importUris(uris)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SubPageTopBar(title = tr("导入书籍"), onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .navigationBarsPadding(),
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    FileStackArt()
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = tr("把书放进书架"),
                        fontFamily = FontFamily.Serif,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = tr("从手机文件里选择书籍，导入后自动识别书名与正文。EPUB、TXT、MOBI 会重排为可调字号的阅读版式，PDF 保留原版式，DOCX 转为可重排文本。"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { fileLauncher.launch(arrayOf("*/*")) },
                        enabled = !vm.importBusy,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    ) {
                        if (vm.importBusy) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (vm.importBusy) tr("正在导入…") else tr("选择文件"))
                        } else {
                            Icon(Icons.Outlined.AutoStories, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(tr("选择文件"))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = MoebookColors.success,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(tr("文件仅保存在本机"), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                }
            }

            SectionLabel(text = tr("支持的格式"), modifier = Modifier.padding(top = 14.dp))
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        FormatBadge("EPUB", tr("重排电子书"), Color(0xFF2F6A57), Modifier.weight(1f))
                        FormatBadge("TXT", tr("纯文本"), Color(0xFF6A716B), Modifier.weight(1f))
                        FormatBadge("PDF", tr("固定版式"), Color(0xFFAD4138), Modifier.weight(1f))
                        FormatBadge("MOBI", "Kindle", Color(0xFF866019), Modifier.weight(1f))
                        FormatBadge("DOCX", tr("Word 文档"), Color(0xFF3D5E96), Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    Row {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp).size(15.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tr("PDF 保留原版式；字体编码异常不影响显示，阅读时可用「取字」通过 OCR 复制文字。受密码或 DRM 保护的 PDF 不会自动破解，需先合法解除保护；MOBI 若使用 HUFF/CDIC 压缩，请先转为 EPUB。"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            lineHeight = 19.sp,
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = { folderLauncher.launch(null) },
                enabled = !vm.importBusy,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(54.dp),
                shape = RoundedCornerShape(20.dp),
            ) {
                Icon(Icons.Outlined.Folder, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr("从文件夹导入"), fontWeight = FontWeight.Medium)
            }

            val message = vm.importMessage
            if (!message.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                ) {
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 13.sp,
                        lineHeight = 21.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FileStackArt() {
    Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
        Surface(
            shape = RoundedCornerShape(11.dp),
            color = Color(0xFFF6DFD1),
            modifier = Modifier.size(54.dp, 70.dp).rotate(-13f),
            content = {},
        )
        Surface(
            shape = RoundedCornerShape(11.dp),
            color = Color(0xFFF1DFBD),
            modifier = Modifier.rotate(8f).padding(start = 16.dp).size(54.dp, 70.dp),
            content = {},
        )
        Surface(
            shape = RoundedCornerShape(11.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.size(54.dp, 70.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Outlined.AutoStories,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.BottomEnd).size(31.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(17.dp))
            }
        }
    }
}

@Composable
private fun FormatBadge(
    badge: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .background(color, RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(badge, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(7.dp))
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

private suspend fun collectBookUris(context: android.content.Context, treeUri: Uri): List<Uri> = withContext(Dispatchers.IO) {
    val supported = setOf("epub", "txt", "pdf", "mobi", "docx")
    val root = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext emptyList()
    val out = ArrayList<Uri>()
    fun walk(dir: DocumentFile, depth: Int) {
        if (depth > 6) return
        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (f in children) {
            if (f.isDirectory) {
                walk(f, depth + 1)
            } else {
                val name = f.name.orEmpty()
                val ext = name.substringAfterLast('.', "").lowercase()
                if (ext in supported) out.add(f.uri)
            }
        }
    }
    walk(root, 0)
    out
}
