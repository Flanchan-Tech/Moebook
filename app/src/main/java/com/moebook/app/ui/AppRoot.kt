package com.moebook.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.moebook.app.MoebookViewModel
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Library : Screen
    data object Notes : Screen
    data object Stats : Screen
    data object Settings : Screen
    data object Import : Screen
    data object Collections : Screen
    data class Reader(val bookId: String) : Screen
    data class NoteDetail(val noteId: String) : Screen
    data class NoteEditor(
        val noteId: String? = null,
        val bookId: String? = null,
        val bookTitle: String? = null,
        val chapter: String? = null,
        val quote: String? = null,
    ) : Screen
}

@Composable
fun MoebookApp(vm: MoebookViewModel) {
    val stack = remember { mutableStateListOf<Screen>(Screen.Library) }
    val current = stack.last()
    val settings = vm.settings
    var bookSearching by rememberSaveable { mutableStateOf(false) }
    var bookQuery by rememberSaveable { mutableStateOf("") }
    var notesSearching by rememberSaveable { mutableStateOf(false) }
    var notesQuery by rememberSaveable { mutableStateOf("") }

    val toggleBookSearch: () -> Unit = {
        if (bookSearching) {
            bookSearching = false
            bookQuery = ""
        } else {
            bookSearching = true
        }
    }
    val toggleNotesSearch: () -> Unit = {
        if (notesSearching) {
            notesSearching = false
            notesQuery = ""
        } else {
            notesSearching = true
        }
    }
    val isReaderDark = when (val s = current) {
        is Screen.Reader -> {
            val palette = readerPaletteFor(settings.readerTheme)
            palette.background.luminance() < 0.5f
        }
        else -> settings.darkMode
    }

    BackHandler(enabled = stack.size > 1) {
        stack.removeAt(stack.lastIndex)
    }

    MoebookTheme(settings) {
        SystemBarsAppearance(dark = isReaderDark)
        when (current) {
            is Screen.Library, is Screen.Notes, is Screen.Stats, is Screen.Settings -> {
                TopLevelHost(
                    vm = vm,
                    current = current,
                    onNavigateTop = { target ->
                        // Keep the library as the root so system back from a top-level
                        // page returns to the bookshelf instead of leaving the app.
                        bookSearching = false
                        bookQuery = ""
                        notesSearching = false
                        notesQuery = ""
                        stack.clear()
                        stack.add(Screen.Library)
                        if (target != Screen.Library) stack.add(target)
                    },
                    onPush = { stack.add(it) },
                    bookSearching = bookSearching,
                    bookQuery = bookQuery,
                    onBookQueryChange = { bookQuery = it },
                    onToggleBookSearch = toggleBookSearch,
                    notesSearching = notesSearching,
                    notesQuery = notesQuery,
                    onNotesQueryChange = { notesQuery = it },
                    onToggleNotesSearch = toggleNotesSearch,
                )
            }
            is Screen.Reader -> {
                val book = vm.book(current.bookId)
                ReaderScreen(
                    vm = vm,
                    bookId = current.bookId,
                    onBack = { if (stack.size > 1) stack.removeAt(stack.lastIndex) },
                    onNewNote = { quote ->
                        stack.add(
                            Screen.NoteEditor(
                                bookId = current.bookId,
                                bookTitle = book?.title,
                                quote = quote,
                            )
                        )
                    },
                )
            }
            is Screen.NoteDetail -> {
                NoteDetailScreen(
                    vm = vm,
                    noteId = current.noteId,
                    onBack = { if (stack.size > 1) stack.removeAt(stack.lastIndex) },
                    onEdit = { stack.add(Screen.NoteEditor(noteId = current.noteId)) },
                )
            }
            is Screen.NoteEditor -> {
                NoteEditorScreen(
                    vm = vm,
                    noteId = current.noteId,
                    bookId = current.bookId,
                    bookTitle = current.bookTitle,
                    chapter = current.chapter,
                    initialQuote = current.quote,
                    onBack = { if (stack.size > 1) stack.removeAt(stack.lastIndex) },
                )
            }
            is Screen.Import -> {
                ImportScreen(vm = vm, onBack = { if (stack.size > 1) stack.removeAt(stack.lastIndex) })
            }
            is Screen.Collections -> {
                CollectionsScreen(vm = vm, onBack = { if (stack.size > 1) stack.removeAt(stack.lastIndex) })
            }
        }
    }
}

@Composable
private fun TopLevelHost(
    vm: MoebookViewModel,
    current: Screen,
    onNavigateTop: (Screen) -> Unit,
    onPush: (Screen) -> Unit,
    bookSearching: Boolean,
    bookQuery: String,
    onBookQueryChange: (String) -> Unit,
    onToggleBookSearch: () -> Unit,
    notesSearching: Boolean,
    notesQuery: String,
    onNotesQueryChange: (String) -> Unit,
    onToggleNotesSearch: () -> Unit,
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val openDrawer: () -> Unit = { scope.launch { drawerState.open() }; Unit }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            DrawerPanel(
                vm = vm,
                current = current,
                onNavigate = { target ->
                    scope.launch { drawerState.close() }
                    onNavigateTop(target)
                },
            )
        },
    ) {
        when (current) {
            is Screen.Library -> LibraryScreen(
                vm = vm,
                onOpenDrawer = openDrawer,
                searching = bookSearching,
                searchQuery = bookQuery,
                onSearchQueryChange = onBookQueryChange,
                onToggleSearch = onToggleBookSearch,
                onOpenImport = { onPush(Screen.Import) },
                onOpenReader = { book -> onPush(Screen.Reader(book.id)) },
            )
            is Screen.Notes -> NotesScreen(
                vm = vm,
                onOpenDrawer = openDrawer,
                searching = notesSearching,
                searchQuery = notesQuery,
                onSearchQueryChange = onNotesQueryChange,
                onToggleSearch = onToggleNotesSearch,
                onNewNote = { onPush(Screen.NoteEditor()) },
                onOpenNote = { note -> onPush(Screen.NoteDetail(note.id)) },
                onManageCollections = { onPush(Screen.Collections) },
            )
            is Screen.Stats -> StatsScreen(
                vm = vm,
                onOpenDrawer = openDrawer,
            )
            is Screen.Settings -> SettingsScreen(
                vm = vm,
                onOpenDrawer = openDrawer,
            )
            else -> Box(Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun SystemBarsAppearance(dark: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context.findActivity() ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(activity.window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
