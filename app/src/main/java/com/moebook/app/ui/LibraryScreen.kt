package com.moebook.app.ui

import com.moebook.app.i18n.Loc
import com.moebook.app.i18n.tr
import com.moebook.app.i18n.trf

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moebook.app.MoebookViewModel
import com.moebook.app.data.Book
import com.moebook.app.data.LibrarySortMode
import kotlinx.coroutines.delay
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    vm: MoebookViewModel,
    onOpenDrawer: () -> Unit,
    searching: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onToggleSearch: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenReader: (Book) -> Unit,
) {
    var bookToDelete by remember { mutableStateOf<Book?>(null) }
    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var requestSearchFocus by remember { mutableStateOf(false) }
    val normalizedQuery = searchQuery.trim()
    val searchTerms = normalizedQuery.split(Regex("\\s+")).filter { it.isNotBlank() }
    val displayedBooks = vm.orderedBooks
    val language = Loc.language
    val filteredBooks = remember(displayedBooks, normalizedQuery, language) {
        if (searchTerms.isEmpty()) {
            displayedBooks
        } else {
            displayedBooks.filter { book ->
                searchTerms.all { term ->
                    displayBookTitle(book.title).contains(term, ignoreCase = true) ||
                        displayBookAuthor(book.author).contains(term, ignoreCase = true) ||
                        book.format.contains(term, ignoreCase = true)
                }
            }
        }
    }
    val gridState = rememberLazyGridState()
    val reorderState = rememberReorderableLazyGridState(gridState) { from, to ->
        vm.moveLibraryBook(from.index, to.index)
    }
    val customSort = vm.librarySortMode == LibrarySortMode.CUSTOM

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
                            contentDescription = if (searching) tr("关闭搜索") else tr("搜索书籍"),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
            )
            if (searching) {
                SearchField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = tr("搜索书名、作者或格式"),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .focusRequester(searchFocusRequester),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (normalizedQuery.isBlank()) {
                            trf("全部藏书 %1\$s 本", vm.books.size)
                        } else {
                            trf("找到 %1\$s 本", filteredBooks.size)
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = tr("全部藏书"),
                        color = MaterialTheme.colorScheme.onBackground,
                        fontFamily = FontFamily.Serif,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = trf("%1\$s 本", vm.books.size),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    Row(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { vm.toggleLibrarySortMode() }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (customSort) Icons.Outlined.DragIndicator else Icons.Outlined.SwapVert,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(16.dp).height(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (customSort) tr("自定义") else tr("最近阅读"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            if (searching && filteredBooks.isEmpty() && normalizedQuery.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = tr("没有找到相关书籍"),
                        fontFamily = FontFamily.Serif,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = tr("换个书名、作者或格式试试。"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        lineHeight = 21.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            } else if (vm.books.isEmpty()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = tr("书架还是空的"),
                        fontFamily = FontFamily.Serif,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = tr("从手机里选一本开始吧。EPUB、TXT、PDF、MOBI 和 DOCX 都可以。"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        lineHeight = 21.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(18.dp))
                    Button(onClick = onOpenImport) {
                        Text(tr("选择文件"))
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    state = gridState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 110.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filteredBooks, key = { it.id }) { book ->
                        if (!searching && customSort) {
                            ReorderableItem(reorderState, key = book.id) { isDragging ->
                                BookGridItem(
                                    book = book,
                                    showDragHandle = true,
                                    isDragging = isDragging,
                                    dragHandleModifier = Modifier.draggableHandle(
                                        onDragStopped = { vm.commitLibraryOrder() },
                                    ),
                                    onClick = { onOpenReader(book) },
                                    onLongClick = { bookToDelete = book },
                                )
                            }
                        } else {
                            BookGridItem(
                                book = book,
                                showDragHandle = false,
                                isDragging = false,
                                dragHandleModifier = Modifier,
                                onClick = { onOpenReader(book) },
                                onLongClick = { bookToDelete = book },
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onOpenImport,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 18.dp),
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Icon(Icons.Outlined.Add, contentDescription = tr("添加书籍"))
        }
    }

    val deleting = bookToDelete
    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { bookToDelete = null },
            title = { Text(tr("删除这本书？")) },
            text = {
                Text(trf("《%1\$s》会从书架移除，和它关联的书签、摘记也会删除。此操作不可撤销。", displayBookTitle(deleting.title)))
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteBook(deleting.id)
                    bookToDelete = null
                }) { Text(tr("删除"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { bookToDelete = null }) { Text(tr("取消")) }
            },
        )
    }
}

/** Imported defaults may have been stored in whichever language was active then. */
private val unknownAuthorValues = setOf("未知作者", "Unknown author", "不明な著者")
private val unnamedBookTitles = setOf("未命名", "未命名书籍", "Unnamed Book", "無題の本")

private fun displayBookTitle(title: String): String =
    if (title in unnamedBookTitles) tr("未命名书籍") else title

private fun displayBookAuthor(author: String): String =
    if (author in unknownAuthorValues) tr("未知作者") else author

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BookGridItem(
    book: Book,
    showDragHandle: Boolean,
    isDragging: Boolean,
    dragHandleModifier: Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = if (isDragging) 1.04f else 1f
                scaleY = if (isDragging) 1.04f else 1f
            }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            BookCover(
                book = book,
                modifier = Modifier
                    .width(86.dp)
                    .height(114.dp),
            )
            if (showDragHandle) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(30.dp)
                        .then(dragHandleModifier),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    contentColor = MaterialTheme.colorScheme.primary,
                    shadowElevation = if (isDragging) 4.dp else 1.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.DragIndicator,
                            contentDescription = tr("拖动排序"),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = displayBookTitle(book.title),
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 18.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = displayBookAuthor(book.author),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
