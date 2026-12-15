package com.moebook.app.data

data class Book(
    val id: String,
    val title: String,
    val author: String,
    val format: String,
    val filePath: String,
    val textPath: String? = null,
    val coverSeed: Int = 0,
    val importedAt: Long = 0L,
    val lastOpenedAt: Long = 0L,
    val progress: Float = 0f,
    val finished: Boolean = false,
) {
    val isFinished: Boolean get() = finished
}

data class Note(
    val id: String,
    val title: String,
    val content: String,
    val quote: String? = null,
    val bookId: String? = null,
    val bookTitle: String? = null,
    val chapter: String? = null,
    val collectionId: String? = null,
    val pinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

data class Collection(
    val id: String,
    val name: String,
    val colorKey: String,
    val createdAt: Long = System.currentTimeMillis(),
)

data class Bookmark(
    val id: String,
    val bookId: String,
    val position: Float,
    val createdAt: Long = System.currentTimeMillis(),
)

data class AppSettings(
    val language: String = "zh",
    val nickname: String = "晚风",
    val themeKey: String = "bamboo",
    val darkMode: Boolean = false,
    val readerTheme: String = "cream",
    val readerFont: String = "serif",
    val fontSize: Int = 19,
    val goalMinutes: Int = 60,
    val exportTreeUri: String? = null,
    val avatarPath: String? = null,
)

data class PersistedState(
    val books: List<Book> = emptyList(),
    val notes: List<Note> = emptyList(),
    val collections: List<Collection> = emptyList(),
    val bookmarks: List<Bookmark> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val dailySeconds: Map<String, Long> = emptyMap(),
    val librarySortMode: String = LibrarySortMode.RECENT,
    val libraryOrder: List<String> = emptyList(),
)

enum class AppFormat(val key: String, val label: String, val extension: String, val mime: String) {
    MARKDOWN("markdown", "Markdown", "md", "text/markdown"),
    TXT("txt", "纯文本", "txt", "text/plain"),
    PDF("pdf", "PDF", "pdf", "application/pdf"),
    DOCX("docx", "Word 文档", "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
}
