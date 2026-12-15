package com.moebook.app.ui

import com.moebook.app.i18n.tr
import com.moebook.app.i18n.trf

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.TextFormat
import androidx.compose.material.icons.outlined.TextSnippet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.moebook.app.MoebookViewModel
import com.moebook.app.data.Book
import com.moebook.app.data.PdfPageText
import com.moebook.app.data.PdfSupport
import com.moebook.app.data.PdfTextExtractor
import com.moebook.app.data.PdfTextOutcome
import com.moebook.app.data.PdfTextSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private enum class ReaderChrome { Immersive, Toolbar, Locked, LockedHidden }

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ReaderScreen(
    vm: MoebookViewModel,
    bookId: String,
    onBack: () -> Unit,
    onNewNote: (String?) -> Unit,
) {
    val book = vm.books.firstOrNull { it.id == bookId }
    val context = LocalContext.current
    if (book == null) {
        Box(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(tr("找不到这本书"), fontFamily = FontFamily.Serif, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                TextButton(onClick = onBack) { Text(tr("返回书架")) }
            }
        }
        return
    }

    val settings = vm.settings
    val palette = readerPaletteFor(settings.readerTheme)
    val isPdf = book.format.equals("PDF", ignoreCase = true)
    val initialProgress = remember(book.id) { book.progress.coerceIn(0f, 1f) }
    var chrome by remember(book.id) { mutableStateOf(ReaderChrome.Immersive) }
    var showTypography by remember(book.id) { mutableStateOf(false) }
    var quoteForDialog by remember(book.id) { mutableStateOf<String?>(null) }
    var currentProgress by remember(book.id) { mutableFloatStateOf(initialProgress) }
    var bookmarkAdded by remember(book.id) {
        mutableStateOf(vm.bookmarks.any { it.bookId == book.id })
    }
    var pdfPageIndex by remember(book.id) { mutableIntStateOf(0) }
    var pdfExtracting by remember(book.id) { mutableStateOf(false) }
    var pdfText by remember(book.id) { mutableStateOf<PdfPageText?>(null) }
    val pdfTextCache = remember(book.id) { mutableStateMapOf<Int, PdfPageText>() }
    val scope = rememberCoroutineScope()

    fun extractPdfText(forceOcr: Boolean) {
        if (pdfExtracting) return
        if (!forceOcr) {
            val cached = pdfTextCache[pdfPageIndex]
            if (cached != null) {
                pdfText = cached
                return
            }
            pdfText = null
        }
        pdfExtracting = true
        scope.launch {
            try {
                when (val outcome = PdfTextExtractor.extractPage(
                    context = context,
                    file = File(book.filePath),
                    pageIndex = pdfPageIndex,
                    forceOcr = forceOcr,
                )) {
                    is PdfTextOutcome.Success -> {
                        pdfText = outcome.page
                        pdfTextCache[pdfPageIndex] = outcome.page
                    }
                    is PdfTextOutcome.Failure -> Toast.makeText(
                        context,
                        outcome.message,
                        Toast.LENGTH_LONG,
                    ).show()
                }
            } finally {
                pdfExtracting = false
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, book.id) {
        var startedAt = 0L
        var running = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (!running) {
                    running = true
                    startedAt = SystemClock.elapsedRealtime()
                }
                Lifecycle.Event.ON_PAUSE -> if (running) {
                    vm.addReadingTime(SystemClock.elapsedRealtime() - startedAt)
                    running = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            running = true
            startedAt = SystemClock.elapsedRealtime()
        }
        onDispose {
            if (running) vm.addReadingTime(SystemClock.elapsedRealtime() - startedAt)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(book.id) { vm.markOpened(book.id) }

    fun toggleChrome() {
        chrome = when (chrome) {
            ReaderChrome.Immersive -> ReaderChrome.Toolbar
            ReaderChrome.Toolbar -> ReaderChrome.Immersive
            ReaderChrome.Locked -> ReaderChrome.LockedHidden
            ReaderChrome.LockedHidden -> ReaderChrome.Locked
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        if (isPdf) {
            PdfReaderContent(
                book = book,
                palette = palette,
                initialProgress = initialProgress,
                onTap = { toggleChrome() },
                onPageChanged = { pdfPageIndex = it },
                onProgress = {
                    currentProgress = it
                    vm.updateProgress(book.id, it)
                },
                onCompleted = {
                    currentProgress = 1f
                    vm.markFinished(book.id)
                },
            )
        } else {
            TextReaderContent(
                vm = vm,
                book = book,
                palette = palette,
                fontSize = settings.fontSize,
                fontKey = settings.readerFont,
                initialProgress = initialProgress,
                onTap = { toggleChrome() },
                onLongPress = {
                    if (chrome != ReaderChrome.Locked && chrome != ReaderChrome.LockedHidden) {
                        quoteForDialog = it
                    }
                },
                onProgress = {
                    currentProgress = it
                    vm.updateProgress(book.id, it)
                },
                onCompleted = {
                    currentProgress = 1f
                    vm.markFinished(book.id)
                },
            )
        }

        if (chrome == ReaderChrome.Toolbar || chrome == ReaderChrome.Locked) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                RoundGlassButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = tr("返回书架"),
                    onClick = onBack,
                    palette = palette,
                )
                if (chrome == ReaderChrome.Locked) {
                    RoundGlassButton(
                        icon = Icons.Outlined.LockOpen,
                        contentDescription = tr("解除锁定"),
                        onClick = { chrome = ReaderChrome.Immersive },
                        palette = palette,
                    )
                } else {
                    RoundGlassButton(
                        icon = Icons.Outlined.Lock,
                        contentDescription = tr("锁定阅读工具栏"),
                        onClick = { chrome = ReaderChrome.Locked },
                        palette = palette,
                    )
                }
            }
        }

        if (chrome == ReaderChrome.Toolbar) {
            GlassSurface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                shape = RoundedCornerShape(28.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ReaderTool(
                        icon = Icons.Outlined.TextFields,
                        label = tr("字号"),
                        enabled = !isPdf,
                        onClick = { showTypography = true },
                    )
                    ReaderTool(
                        icon = Icons.Outlined.TextFormat,
                        label = tr("字体"),
                        enabled = !isPdf,
                        onClick = { showTypography = true },
                    )
                    val readerIsDark = settings.readerTheme == "ink"
                    ReaderTool(
                        icon = if (readerIsDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        label = if (readerIsDark) tr("浅色") else tr("深色"),
                        onClick = {
                            vm.updateSettings {
                                if (readerIsDark) {
                                    it.copy(darkMode = false, readerTheme = "cream")
                                } else {
                                    it.copy(darkMode = true, readerTheme = "ink")
                                }
                            }
                        },
                    )
                    ReaderTool(
                        icon = if (bookmarkAdded) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        label = tr("书签"),
                        onClick = {
                            val added = vm.toggleBookmark(book.id, currentProgress)
                            bookmarkAdded = added
                            Toast.makeText(
                                context,
                                if (added) tr("已添加书签") else tr("已取消书签"),
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                    )
                    ReaderTool(
                        icon = if (isPdf) Icons.Outlined.TextSnippet else Icons.Outlined.NoteAdd,
                        label = if (isPdf) tr("取字") else tr("摘记"),
                        onClick = {
                            if (isPdf) extractPdfText(false) else onNewNote(null)
                        },
                    )
                }
            }
        }

        if (showTypography) {
            TypographySheet(
                vm = vm,
                palette = palette,
                onDismiss = { showTypography = false },
            )
        }

        if (pdfExtracting && pdfText == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.background.copy(alpha = 0.62f)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = tr("正在识别本页文字…"),
                                fontSize = 14.sp,
                            )
                            Text(
                                text = tr("首次 OCR 需要加载模型，请稍候"),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        pdfText?.let { pageText ->
            PdfTextSheet(
                pageText = pageText,
                pageNumber = pdfPageIndex + 1,
                busy = pdfExtracting,
                onDismiss = { if (!pdfExtracting) pdfText = null },
                onForceOcr = { extractPdfText(true) },
                onCopy = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText(tr("PDF 文字"), pageText.text))
                    Toast.makeText(context, tr("已复制本页文字"), Toast.LENGTH_SHORT).show()
                },
                onNewNote = { text ->
                    pdfText = null
                    onNewNote(text)
                },
            )
        }
    }

    val quote = quoteForDialog
    if (quote != null) {
        AlertDialog(
            onDismissRequest = { quoteForDialog = null },
            title = { Text(tr("阅读摘录")) },
            text = {
                Text(
                    text = "“${quote.trim()}”",
                    fontFamily = FontFamily.Serif,
                    fontSize = 15.sp,
                    lineHeight = 25.sp,
                )
            },
            confirmButton = {
                Row {
                    TextButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText(tr("摘记"), quote))
                        Toast.makeText(context, tr("已复制"), Toast.LENGTH_SHORT).show()
                        quoteForDialog = null
                    }) { Text(tr("复制")) }
                    TextButton(onClick = {
                        quoteForDialog = null
                        onNewNote(quote)
                    }) { Text(tr("新建摘记")) }
                }
            },
            dismissButton = {
                TextButton(onClick = { quoteForDialog = null }) { Text(tr("关闭")) }
            },
        )
    }
}

@Composable
private fun RoundGlassButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    palette: ReaderPalette,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(46.dp),
        shape = CircleShape,
        color = MoebookColors.glassStrong,
        border = BorderStroke(1.dp, MoebookColors.glassBorder),
        shadowElevation = 6.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(21.dp))
        }
    }
}

@Composable
private fun RowScope.ReaderTool(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(21.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.35f),
            modifier = Modifier.size(21.dp),
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.35f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun TextReaderContent(
    vm: MoebookViewModel,
    book: Book,
    palette: ReaderPalette,
    fontSize: Int,
    fontKey: String,
    initialProgress: Float,
    onTap: () -> Unit,
    onLongPress: (String) -> Unit,
    onProgress: (Float) -> Unit,
    onCompleted: () -> Unit,
) {
    var text by remember(book.id) { mutableStateOf<String?>(null) }
    var error by remember(book.id) { mutableStateOf(false) }
    LaunchedEffect(book.id) {
        val loaded = vm.loadBookText(book)
        if (loaded == null) error = true else text = loaded
    }
    val paragraphs = remember(text) {
        text?.split(Regex("\\n\\s*\\n"))
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()
    }
    val listState = rememberLazyListState()
    var restored by remember(book.id) { mutableStateOf(false) }
    LaunchedEffect(paragraphs.size) {
        if (!restored && paragraphs.isNotEmpty()) {
            val target = if (paragraphs.size <= 1) 0 else (initialProgress * (paragraphs.size - 1)).roundToInt()
            listState.scrollToItem(target.coerceIn(0, paragraphs.lastIndex))
            restored = true
        }
    }
    LaunchedEffect(paragraphs.size, book.id) {
        if (paragraphs.isEmpty()) return@LaunchedEffect
        snapshotFlow { listState.firstVisibleItemIndex }.collect { index ->
            if (!restored) return@collect
            if (paragraphs.size > 1) {
                val p = index.toFloat() / (paragraphs.size - 1)
                onProgress(p.coerceIn(0f, 1f))
            }
        }
    }
    LaunchedEffect(paragraphs.size, book.id) {
        if (paragraphs.isEmpty()) return@LaunchedEffect
        snapshotFlow {
            val layout = listState.layoutInfo
            val last = layout.visibleItemsInfo.lastOrNull()
            last != null &&
                last.index >= paragraphs.lastIndex &&
                last.offset + last.size <= layout.viewportEndOffset
        }.collectLatest { atEnd ->
            // The final paragraph must be visible down to its bottom edge.
            // This also covers short books (and single-paragraph books) that
            // fit on one screen, whose first-visible index never moves.
            if (atEnd) {
                delay(700)
                onCompleted()
            }
        }
    }
    DisposableEffect(paragraphs.size, book.id) {
        onDispose {
            if (paragraphs.size > 1) {
                val p = listState.firstVisibleItemIndex.toFloat() / (paragraphs.size - 1)
                onProgress(p.coerceIn(0f, 1f))
            }
        }
    }

    if (error) {
        Box(Modifier.fillMaxSize().statusBarsPadding(), contentAlignment = Alignment.Center) {
            Text(tr("正文读取失败"), color = palette.muted, fontSize = 14.sp)
        }
        return
    }
    if (text == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = palette.text, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
        }
        return
    }

    // Keep this constant: changing it with the toolbar visibility makes
    // the whole article jump up and down when the toolbar is toggled.
    val topPadding = 76.dp
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 28.dp, end = 28.dp, top = topPadding, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(paragraphs) { paragraph ->
            Text(
                text = "　　$paragraph",
                color = palette.text,
                fontFamily = readerFontFamily(fontKey),
                fontSize = fontSize.sp,
                lineHeight = (fontSize * 1.86f).sp,
                textAlign = TextAlign.Justify,
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onTap,
                        onLongClick = { onLongPress(paragraph) },
                    ),
            )
        }
    }
}

@Composable
private fun PdfReaderContent(
    book: Book,
    palette: ReaderPalette,
    initialProgress: Float,
    onTap: () -> Unit,
    onPageChanged: (Int) -> Unit,
    onProgress: (Float) -> Unit,
    onCompleted: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val widthPx = with(density) { (configuration.screenWidthDp.dp - 24.dp).roundToPx() }
    var pageCount by remember(book.id) { mutableIntStateOf(0) }
    var loadedCount by remember(book.id) { mutableStateOf(false) }
    LaunchedEffect(book.id) {
        pageCount = PdfSupport.pageCount(File(book.filePath))
        loadedCount = true
    }
    if (loadedCount && pageCount == 0) {
        Box(
            Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = tr("PDF 无法打开。\n可能受密码保护、已加密，或文件已损坏。\n萌书不会自动破解加密文件，请导入未加密副本。"),
                color = palette.muted,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )
        }
        return
    }
    if (pageCount == 0) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = palette.text, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
        }
        return
    }
    val listState = rememberLazyListState()
    var restored by remember(book.id) { mutableStateOf(false) }
    LaunchedEffect(pageCount) {
        if (!restored && pageCount > 0) {
            val target = if (pageCount <= 1) 0 else (initialProgress * (pageCount - 1)).roundToInt()
            listState.scrollToItem(target.coerceIn(0, pageCount - 1))
            restored = true
            onPageChanged(target.coerceIn(0, pageCount - 1))
        }
    }
    LaunchedEffect(pageCount, book.id) {
        snapshotFlow { listState.firstVisibleItemIndex }.collect { index ->
            onPageChanged(index.coerceIn(0, (pageCount - 1).coerceAtLeast(0)))
            if (!restored) return@collect
            if (pageCount > 1) {
                val p = index.toFloat() / (pageCount - 1)
                onProgress(p.coerceIn(0f, 1f))
            }
        }
    }
    LaunchedEffect(pageCount, book.id) {
        if (pageCount <= 0) return@LaunchedEffect
        snapshotFlow {
            val layout = listState.layoutInfo
            val last = layout.visibleItemsInfo.lastOrNull()
            last != null &&
                last.index >= pageCount - 1 &&
                last.offset + last.size <= layout.viewportEndOffset
        }.collectLatest { atEnd ->
            // A one-page PDF has no scroll index that can prove completion,
            // so use the last page's bottom edge being visible.
            if (atEnd) {
                delay(700)
                onCompleted()
            }
        }
    }
    // Constant padding keeps the page still when the reader chrome appears.
    val topPadding = 70.dp
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(top = topPadding, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        items(pageCount) { pageIndex ->
            PdfPageView(
                file = File(book.filePath),
                pageIndex = pageIndex,
                widthPx = widthPx,
                onTap = onTap,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            )
        }
    }
}

@Composable
private fun PdfPageView(
    file: File,
    pageIndex: Int,
    widthPx: Int,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, file.absolutePath, pageIndex) {
        value = withContext(Dispatchers.IO) {
            PdfSupport.renderPage(file, pageIndex, widthPx)?.asImageBitmap()
        }
    }
    Box(
        modifier = modifier
            .aspectRatio(0.707f)
            .clip(RoundedCornerShape(4.dp))
            .background(Color.White)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = trf("PDF 第 %1\$s 页", pageIndex + 1),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PdfTextSheet(
    pageText: PdfPageText,
    pageNumber: Int,
    busy: Boolean,
    onDismiss: () -> Unit,
    onForceOcr: () -> Unit,
    onCopy: () -> Unit,
    onNewNote: (String) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = tr("PDF 本页文字"),
                        fontFamily = FontFamily.Serif,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = trf(
                            "第 %1\$s 页 · %2\$s",
                            pageNumber,
                            if (pageText.source == PdfTextSource.OCR) tr("OCR 识别") else tr("嵌入文本"),
                        ),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = tr("关闭本页文字"))
                }
            }
            pageText.warning?.let { warning ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) {
                    Text(
                        text = warning,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp),
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    SelectionContainer {
                        Text(
                            text = pageText.text,
                            fontFamily = FontFamily.Serif,
                            fontSize = 15.sp,
                            lineHeight = 25.sp,
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = tr("字体加密导致文字乱码时，可点「OCR 重识别」重新读取本页。"),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (busy) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr("正在识别…"),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onForceOcr, enabled = !busy) { Text(tr("OCR 重识别")) }
                TextButton(onClick = onCopy, enabled = !busy) { Text(tr("复制")) }
                TextButton(onClick = { onNewNote(pageText.text) }, enabled = !busy) { Text(tr("新建摘记")) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypographySheet(
    vm: MoebookViewModel,
    palette: ReaderPalette,
    onDismiss: () -> Unit,
) {
    val settings = vm.settings
    var sizeDraft by remember(settings.fontSize) { mutableFloatStateOf(settings.fontSize.toFloat()) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().height(44.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = tr("阅读样式"),
                    fontFamily = FontFamily.Serif,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = tr("关闭阅读样式"))
                }
            }
            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("字号"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                Text(
                    text = sizeDraft.roundToInt().toString(),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = {
                    vm.updateSettings { it.copy(fontSize = (it.fontSize - 1).coerceIn(14, 28)) }
                }) { Text("A−", fontFamily = FontFamily.Serif, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
                Slider(
                    value = sizeDraft,
                    onValueChange = { sizeDraft = it },
                    onValueChangeFinished = {
                        vm.updateSettings { it.copy(fontSize = sizeDraft.roundToInt().coerceIn(14, 28)) }
                    },
                    valueRange = 14f..28f,
                    steps = 0,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = {
                    vm.updateSettings { it.copy(fontSize = (it.fontSize + 1).coerceIn(14, 28)) }
                }) { Text("A+", fontFamily = FontFamily.Serif, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
            }
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            Spacer(Modifier.height(12.dp))

            Text(tr("字体"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderFontOption(tr("宋体"), "serif", settings.readerFont, FontFamily.Serif, Modifier.weight(1f)) {
                    vm.updateSettings { it.copy(readerFont = "serif") }
                }
                ReaderFontOption(tr("黑体"), "sans", settings.readerFont, FontFamily.SansSerif, Modifier.weight(1f)) {
                    vm.updateSettings { it.copy(readerFont = "sans") }
                }
                ReaderFontOption(tr("圆体"), "rounded", settings.readerFont, FontFamily.SansSerif, Modifier.weight(1f)) {
                    vm.updateSettings { it.copy(readerFont = "rounded") }
                }
            }
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            Spacer(Modifier.height(12.dp))

            Text(tr("阅读背景"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                readerPalettes.forEach { option ->
                    val selected = option.key == settings.readerTheme
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { vm.updateSettings { it.copy(readerTheme = option.key) } },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 3.dp)
                                .size(42.dp)
                                .then(if (selected) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(15.dp)) else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(15.dp)))
                                .background(option.background, RoundedCornerShape(15.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Outlined.Check,
                                    contentDescription = trf("已选择%1\$s", tr(option.label)),
                                    tint = option.text,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = tr(option.label),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderFontOption(
    label: String,
    key: String,
    selectedKey: String,
    family: FontFamily,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val selected = key == selectedKey
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(15.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else Color.Transparent),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = family,
                fontSize = 15.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
    }
}

private fun readerFontFamily(key: String): FontFamily = when (key) {
    "sans" -> FontFamily.SansSerif
    "rounded" -> FontFamily.SansSerif
    else -> FontFamily.Serif
}
