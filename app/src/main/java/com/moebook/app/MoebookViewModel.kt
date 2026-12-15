package com.moebook.app

import com.moebook.app.i18n.tr

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.documentfile.provider.DocumentFile
import com.moebook.app.data.AppFormat
import com.moebook.app.data.AppSettings
import com.moebook.app.data.Book
import com.moebook.app.data.BookImporter
import com.moebook.app.data.Bookmark
import com.moebook.app.data.Collection
import com.moebook.app.data.LibrarySortMode
import com.moebook.app.data.Note
import com.moebook.app.data.NoteExporter
import com.moebook.app.data.PersistedState
import com.moebook.app.data.SampleBooks
import com.moebook.app.data.Store
import com.moebook.app.data.orderedForLibrary
import com.moebook.app.i18n.AppLanguage
import com.moebook.app.i18n.Loc
import com.moebook.app.i18n.trf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.util.UUID

class MoebookViewModel(application: Application) : AndroidViewModel(application) {
    private val store = Store(application)
    private val saveMutex = Mutex()

    var books by mutableStateOf<List<Book>>(emptyList())
        private set
    var notes by mutableStateOf<List<Note>>(emptyList())
        private set
    var collections by mutableStateOf<List<Collection>>(emptyList())
        private set
    var bookmarks by mutableStateOf<List<Bookmark>>(emptyList())
        private set
    var settings by mutableStateOf(AppSettings())
        private set
    var dailySeconds by mutableStateOf<Map<String, Long>>(emptyMap())
        private set
    var librarySortMode by mutableStateOf(LibrarySortMode.RECENT)
        private set
    var libraryOrder by mutableStateOf<List<String>>(emptyList())
        private set
    val orderedBooks: List<Book> by derivedStateOf {
        books.orderedForLibrary(librarySortMode, libraryOrder)
    }

    var importBusy by mutableStateOf(false)
        private set
    var importMessage by mutableStateOf<String?>(null)
        private set
    var exportBusy by mutableStateOf(false)
        private set
    var exportMessage by mutableStateOf<String?>(null)
        private set

    init {
        val loaded = store.load()
        if (loaded == null) {
            val seeded = SampleBooks.seed(store)
            apply(PersistedState(books = seeded))
            persist()
        } else {
            apply(loaded)
        }
    }

    private fun apply(state: PersistedState) {
        books = state.books
        notes = state.notes
        collections = state.collections
        bookmarks = state.bookmarks
        settings = state.settings
        Loc.selectLanguage(AppLanguage.fromKey(state.settings.language))
        dailySeconds = state.dailySeconds
        librarySortMode = state.librarySortMode
        libraryOrder = state.libraryOrder
    }

    private fun snapshot() = PersistedState(
        books = books,
        notes = notes,
        collections = collections,
        bookmarks = bookmarks,
        settings = settings,
        dailySeconds = dailySeconds,
        librarySortMode = librarySortMode,
        libraryOrder = libraryOrder,
    )

    private fun persist() {
        val state = snapshot()
        viewModelScope.launch(Dispatchers.IO) {
            saveMutex.withLock { store.save(state) }
        }
    }

    fun clearImportMessage() {
        importMessage = null
    }

    fun showImportMessage(message: String) {
        importMessage = message
    }

    fun clearExportMessage() {
        exportMessage = null
    }

    // ── 导入与书籍 ─────────────────────────────────────────────
    fun importUris(uris: List<Uri>) {
        if (uris.isEmpty() || importBusy) return
        importBusy = true
        importMessage = null
        viewModelScope.launch {
            val messages = mutableListOf<String>()
            val imported = mutableListOf<Book>()
            val context = getApplication<Application>()
            withContext(Dispatchers.IO) {
                for (uri in uris) {
                    val id = UUID.randomUUID().toString()
                    try {
                        val result = BookImporter.import(context, uri, id)
                        var textPath: String? = null
                        result.text?.let { text ->
                            val f = File(store.textsDir, "$id.txt")
                            f.writeText(text, Charsets.UTF_8)
                            textPath = f.absolutePath
                        }
                        imported.add(
                            Book(
                                id = id,
                                title = result.title,
                                author = result.author,
                                format = result.format,
                                filePath = result.originalPath,
                                textPath = textPath,
                                coverSeed = result.coverSeed,
                                importedAt = System.currentTimeMillis(),
                                progress = 0f,
                            )
                        )
                        messages.add(trf("已导入《%1\$s》", result.title))
                    } catch (e: Exception) {
                        messages.add(
                            trf(
                                "《%1\$s》导入失败：%2\$s",
                                uri.lastPathSegment ?: tr("文件"),
                                e.message ?: tr("未知错误"),
                            ),
                        )
                    }
                }
            }
            if (imported.isNotEmpty()) {
                books = (books + imported).sortedByDescending { it.importedAt }
                persist()
            }
            importMessage = messages.joinToString("\n").ifBlank { tr("没有导入文件") }
            importBusy = false
        }
    }

    fun book(id: String): Book? = books.firstOrNull { it.id == id }

    suspend fun loadBookText(book: Book): String? {
        val path = book.textPath ?: return null
        return withContext(Dispatchers.IO) {
            try {
                File(path).readText(Charsets.UTF_8)
            } catch (_: Exception) {
                null
            }
        }
    }

    fun markOpened(id: String) {
        books = books.map { if (it.id == id) it.copy(lastOpenedAt = System.currentTimeMillis()) else it }
        persist()
    }

    fun updateProgress(id: String, progress: Float) {
        val p = progress.coerceIn(0f, 1f)
        val current = books.firstOrNull { it.id == id } ?: return
        if (kotlin.math.abs(current.progress - p) < 0.002f) return
        books = books.map { if (it.id == id) it.copy(progress = p) else it }
        persist()
    }

    /**
     * Marks completion when the reader actually reaches the end of the
     * content. The flag is sticky: re-reading the middle later must not make
     * a finished book vanish from the statistics.
     */
    fun markFinished(id: String) {
        val current = books.firstOrNull { it.id == id } ?: return
        if (current.finished && current.progress >= 0.995f) return
        books = books.map {
            if (it.id == id) it.copy(progress = 1f, finished = true) else it
        }
        persist()
    }

    fun toggleLibrarySortMode() {
        if (librarySortMode == LibrarySortMode.CUSTOM) {
            librarySortMode = LibrarySortMode.RECENT
        } else {
            val startingOrder = if (libraryOrder.isEmpty()) {
                books.orderedForLibrary(LibrarySortMode.RECENT, emptyList())
            } else {
                books.orderedForLibrary(LibrarySortMode.CUSTOM, libraryOrder)
            }
            libraryOrder = startingOrder.map { it.id }
            librarySortMode = LibrarySortMode.CUSTOM
        }
        persist()
    }

    /**
     * Called by the drag handler on every hovered cell. Persistence is deferred
     * to [commitLibraryOrder] when the drag gesture ends.
     */
    fun moveLibraryBook(fromIndex: Int, toIndex: Int) {
        val ordered = books.orderedForLibrary(LibrarySortMode.CUSTOM, libraryOrder)
        if (fromIndex !in ordered.indices || toIndex !in ordered.indices) return
        if (fromIndex == toIndex) return
        val ids = ordered.mapTo(ArrayList()) { it.id }
        val moved = ids.removeAt(fromIndex)
        ids.add(toIndex.coerceIn(0, ids.size), moved)
        libraryOrder = ids
        librarySortMode = LibrarySortMode.CUSTOM
    }

    fun commitLibraryOrder() {
        persist()
    }

    fun deleteBook(id: String) {
        val book = books.firstOrNull { it.id == id } ?: return
        books = books.filterNot { it.id == id }
        notes = notes.filterNot { it.bookId == id }
        bookmarks = bookmarks.filterNot { it.bookId == id }
        libraryOrder = libraryOrder.filterNot { it == id }
        persist()
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { File(book.filePath).delete() }
            book.textPath?.let { runCatching { File(it).delete() } }
        }
    }

    // ── 书签与阅读时间 ─────────────────────────────────────────
    fun toggleBookmark(bookId: String, position: Float): Boolean {
        val existing = bookmarks.firstOrNull { it.bookId == bookId && kotlin.math.abs(it.position - position) < 0.015f }
        if (existing != null) {
            bookmarks = bookmarks.filterNot { it.id == existing.id }
            persist()
            return false
        }
        bookmarks = bookmarks + Bookmark(UUID.randomUUID().toString(), bookId, position.coerceIn(0f, 1f))
        persist()
        return true
    }

    fun hasBookmark(bookId: String): Boolean = bookmarks.any { it.bookId == bookId }

    fun addReadingTime(milliseconds: Long) {
        val seconds = milliseconds / 1000
        if (seconds <= 0) return
        val key = LocalDate.now().toString()
        dailySeconds = dailySeconds + (key to ((dailySeconds[key] ?: 0L) + seconds))
        persist()
    }

    // ── 摘记与收藏夹 ───────────────────────────────────────────
    fun saveNote(note: Note) {
        val now = System.currentTimeMillis()
        val exists = notes.any { it.id == note.id }
        notes = if (exists) {
            notes.map { if (it.id == note.id) note.copy(updatedAt = now) else it }
        } else {
            notes + note.copy(createdAt = if (note.createdAt == 0L) now else note.createdAt, updatedAt = now)
        }
        persist()
    }

    fun deleteNote(id: String) {
        notes = notes.filterNot { it.id == id }
        persist()
    }

    fun togglePin(id: String) {
        notes = notes.map { if (it.id == id) it.copy(pinned = !it.pinned, updatedAt = System.currentTimeMillis()) else it }
        persist()
    }

    fun setNoteCollection(noteId: String, collectionId: String?) {
        notes = notes.map { if (it.id == noteId) it.copy(collectionId = collectionId, updatedAt = System.currentTimeMillis()) else it }
        persist()
    }

    fun addCollection(name: String, colorKey: String): Collection {
        val c = Collection(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifEmpty { tr("新收藏夹") },
            colorKey = colorKey,
            createdAt = System.currentTimeMillis(),
        )
        collections = collections + c
        persist()
        return c
    }

    fun setCollectionColor(id: String, colorKey: String) {
        collections = collections.map { if (it.id == id) it.copy(colorKey = colorKey) else it }
        persist()
    }

    fun deleteCollection(id: String) {
        collections = collections.filterNot { it.id == id }
        notes = notes.map { if (it.collectionId == id) it.copy(collectionId = null) else it }
        persist()
    }

    fun orderedCollectionNotes(collectionId: String): List<Note> =
        notes.filter { it.collectionId == collectionId }
            .sortedWith(compareByDescending<Note> { it.pinned }.thenByDescending { it.createdAt })

    fun uncollectedNotes(): List<Note> =
        notes.filter { it.collectionId == null }
            .sortedWith(compareByDescending<Note> { it.pinned }.thenByDescending { it.createdAt })

    // ── 设置 / 头像 / 导出位置 ─────────────────────────────────
    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        settings = transform(settings)
        Loc.selectLanguage(AppLanguage.fromKey(settings.language))
        persist()
    }

    fun setAvatarFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val f = File(getApplication<Application>().filesDir, "avatar_${System.currentTimeMillis()}.img")
            val ok = runCatching {
                getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                    f.outputStream().use { output -> input.copyTo(output) }
                } ?: error(tr("无法读取图片"))
            }.isSuccess
            if (ok) {
                withContext(Dispatchers.Main) {
                    settings = settings.copy(avatarPath = f.absolutePath)
                    persist()
                }
            }
        }
    }

    fun setExportTreeUri(uri: Uri) {
        runCatching {
            getApplication<Application>().contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
        settings = settings.copy(exportTreeUri = uri.toString())
        persist()
    }

    /**
     * Restores every preference to its default. Books, notes, collections,
     * bookmarks and reading statistics are intentionally preserved.
     */
    fun resetSettings() {
        val old = settings
        settings = AppSettings()
        Loc.selectLanguage(AppLanguage.CHINESE)
        persist()

        val appFiles = runCatching { getApplication<Application>().filesDir.canonicalFile }.getOrNull()
        if (appFiles != null && !old.avatarPath.isNullOrBlank()) {
            runCatching {
                val avatar = File(old.avatarPath).canonicalFile
                if (avatar.parentFile == appFiles) avatar.delete()
            }
        }
        if (!old.exportTreeUri.isNullOrBlank()) {
            runCatching {
                getApplication<Application>().contentResolver.releasePersistableUriPermission(
                    Uri.parse(old.exportTreeUri),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
        }
    }

    fun exportToUri(format: AppFormat, uri: Uri) {
        if (exportBusy) return
        exportBusy = true
        exportMessage = null
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val bytes = NoteExporter.build(format, notes, collections)
                    getApplication<Application>().contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) }
                        ?: error(tr("无法写入目标文件"))
                    true
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        exportMessage = trf("导出失败：%1\$s", e.message ?: tr("未知错误"))
                    }
                    false
                }
            }
            if (ok) exportMessage = trf("已导出为 %1\$s", tr(format.label))
            exportBusy = false
        }
    }

    fun exportToTree(format: AppFormat) {
        val tree = settings.exportTreeUri ?: return
        if (exportBusy) return
        exportBusy = true
        exportMessage = null
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val app = getApplication<Application>()
                    val dir = DocumentFile.fromTreeUri(app, Uri.parse(tree)) ?: error(tr("无法打开导出目录"))
                    if (!dir.canWrite()) error(tr("没有写入该目录的权限"))
                    val name = NoteExporter.suggestedName(format)
                    dir.findFile(name)?.delete()
                    val doc = dir.createFile(format.mime, name) ?: error(tr("无法创建导出文件"))
                    val bytes = NoteExporter.build(format, notes, collections)
                    app.contentResolver.openOutputStream(doc.uri, "wt")?.use { it.write(bytes) } ?: error(tr("无法写入导出文件"))
                    true
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        exportMessage = trf("导出失败：%1\$s", e.message ?: tr("未知错误"))
                    }
                    false
                }
            }
            if (ok) exportMessage = trf("已导出为 %1\$s", tr(format.label))
            exportBusy = false
        }
    }
}
