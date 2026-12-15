package com.moebook.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 本地 JSON 持久化。MVP 版本不依赖 Room，所有数据只保存在应用私有目录，
 * 写文件时先写临时文件再替换，避免中途杀死进程造成半截数据。
 */
class Store(private val context: Context) {
    private val root: File = context.filesDir
    private val stateFile = File(root, "moebook.json")
    val booksDir = File(root, "books").apply { mkdirs() }
    val textsDir = File(root, "books_text").apply { mkdirs() }
    val coversDir = File(root, "covers").apply { mkdirs() }

    fun load(): PersistedState? {
        if (!stateFile.exists()) return null
        return try {
            val json = JSONObject(stateFile.readText(Charsets.UTF_8))
            PersistedState(
                books = json.optJSONArray("books").mapObjects(::parseBook),
                notes = json.optJSONArray("notes").mapObjects(::parseNote),
                collections = json.optJSONArray("collections").mapObjects(::parseCollection),
                bookmarks = json.optJSONArray("bookmarks").mapObjects(::parseBookmark),
                settings = parseSettings(json.optJSONObject("settings")),
                dailySeconds = parseDaily(json.optJSONObject("dailySeconds")),
                librarySortMode = json.optString(
                    "librarySortMode",
                    LibrarySortMode.RECENT,
                ).takeIf { it == LibrarySortMode.CUSTOM } ?: LibrarySortMode.RECENT,
                libraryOrder = json.optJSONArray("libraryOrder").stringList(),
            )
        } catch (_: Exception) {
            null
        }
    }

    fun save(state: PersistedState) {
        try {
            val json = JSONObject().apply {
                put("books", JSONArray().apply { state.books.forEach { put(bookJson(it)) } })
                put("notes", JSONArray().apply { state.notes.forEach { put(noteJson(it)) } })
                put("collections", JSONArray().apply { state.collections.forEach { put(collectionJson(it)) } })
                put("bookmarks", JSONArray().apply { state.bookmarks.forEach { put(bookmarkJson(it)) } })
                put("settings", settingsJson(state.settings))
                put("dailySeconds", JSONObject().apply { state.dailySeconds.forEach { (k, v) -> put(k, v) } })
                put("librarySortMode", state.librarySortMode)
                put("libraryOrder", JSONArray().apply { state.libraryOrder.forEach { put(it) } })
            }
            val tmp = File(root, "moebook.json.tmp")
            tmp.writeText(json.toString(), Charsets.UTF_8)
            if (stateFile.exists()) stateFile.delete()
            tmp.renameTo(stateFile)
        } catch (_: Exception) {
            // 存储失败不阻断阅读；下一次状态变化会再试。
        }
    }

    private fun <T> JSONArray?.mapObjects(parse: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        val out = ArrayList<T>(length())
        for (i in 0 until length()) {
            val obj = optJSONObject(i) ?: continue
            out.add(parse(obj))
        }
        return out
    }

    private fun JSONArray?.stringList(): List<String> {
        if (this == null) return emptyList()
        val out = ArrayList<String>(length())
        for (i in 0 until length()) {
            val value = optString(i)
            if (value.isNotBlank()) out.add(value)
        }
        return out
    }

    private fun parseBook(o: JSONObject) = Book(
        id = o.optString("id"),
        title = o.optString("title", "未命名"),
        author = o.optString("author", "未知作者"),
        format = o.optString("format", "TXT"),
        filePath = o.optString("filePath"),
        textPath = o.optString("textPath").ifBlank { null },
        coverSeed = o.optInt("coverSeed", 0),
        importedAt = o.optLong("importedAt", 0L),
        lastOpenedAt = o.optLong("lastOpenedAt", 0L),
        progress = o.optDouble("progress", 0.0).toFloat(),
        // Books saved before 1.3.0 had no explicit completion flag; treat
        // their old 100% progress as finished once, then always use the flag.
        finished = if (o.has("finished")) {
            o.optBoolean("finished", false)
        } else {
            o.optDouble("progress", 0.0) >= 0.995
        },
    )

    private fun bookJson(b: Book) = JSONObject().apply {
        put("id", b.id)
        put("title", b.title)
        put("author", b.author)
        put("format", b.format)
        put("filePath", b.filePath)
        put("textPath", b.textPath ?: "")
        put("coverSeed", b.coverSeed)
        put("importedAt", b.importedAt)
        put("lastOpenedAt", b.lastOpenedAt)
        put("progress", b.progress.toDouble())
        put("finished", b.finished)
    }

    private fun parseNote(o: JSONObject) = Note(
        id = o.optString("id"),
        title = o.optString("title"),
        content = o.optString("content"),
        quote = o.optString("quote").ifBlank { null },
        bookId = o.optString("bookId").ifBlank { null },
        bookTitle = o.optString("bookTitle").ifBlank { null },
        chapter = o.optString("chapter").ifBlank { null },
        collectionId = o.optString("collectionId").ifBlank { null },
        pinned = o.optBoolean("pinned", false),
        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
        updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
    )

    private fun noteJson(n: Note) = JSONObject().apply {
        put("id", n.id)
        put("title", n.title)
        put("content", n.content)
        put("quote", n.quote ?: "")
        put("bookId", n.bookId ?: "")
        put("bookTitle", n.bookTitle ?: "")
        put("chapter", n.chapter ?: "")
        put("collectionId", n.collectionId ?: "")
        put("pinned", n.pinned)
        put("createdAt", n.createdAt)
        put("updatedAt", n.updatedAt)
    }

    private fun parseCollection(o: JSONObject) = Collection(
        id = o.optString("id"),
        name = o.optString("name"),
        colorKey = o.optString("colorKey", "rust"),
        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
    )

    private fun collectionJson(c: Collection) = JSONObject().apply {
        put("id", c.id)
        put("name", c.name)
        put("colorKey", c.colorKey)
        put("createdAt", c.createdAt)
    }

    private fun parseBookmark(o: JSONObject) = Bookmark(
        id = o.optString("id"),
        bookId = o.optString("bookId"),
        position = o.optDouble("position", 0.0).toFloat(),
        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
    )

    private fun bookmarkJson(b: Bookmark) = JSONObject().apply {
        put("id", b.id)
        put("bookId", b.bookId)
        put("position", b.position.toDouble())
        put("createdAt", b.createdAt)
    }

    private fun parseSettings(o: JSONObject?): AppSettings {
        if (o == null) return AppSettings()
        return AppSettings(
            language = o.optString("language", "zh").takeIf { it in setOf("zh", "en", "ja") } ?: "zh",
            nickname = o.optString("nickname", "晚风"),
            themeKey = o.optString("themeKey", "bamboo"),
            darkMode = o.optBoolean("darkMode", false),
            readerTheme = o.optString("readerTheme", "cream"),
            readerFont = o.optString("readerFont", "serif"),
            fontSize = o.optInt("fontSize", 19).coerceIn(14, 28),
            goalMinutes = o.optInt("goalMinutes", 60).coerceIn(15, 180),
            exportTreeUri = o.optString("exportTreeUri").ifBlank { null },
            avatarPath = o.optString("avatarPath").ifBlank { null },
        )
    }

    private fun settingsJson(s: AppSettings) = JSONObject().apply {
        put("language", s.language)
        put("nickname", s.nickname)
        put("themeKey", s.themeKey)
        put("darkMode", s.darkMode)
        put("readerTheme", s.readerTheme)
        put("readerFont", s.readerFont)
        put("fontSize", s.fontSize)
        put("goalMinutes", s.goalMinutes)
        put("exportTreeUri", s.exportTreeUri ?: "")
        put("avatarPath", s.avatarPath ?: "")
    }

    private fun parseDaily(o: JSONObject?): Map<String, Long> {
        if (o == null) return emptyMap()
        val out = LinkedHashMap<String, Long>()
        val keys = o.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            out[k] = o.optLong(k, 0L)
        }
        return out
    }
}
