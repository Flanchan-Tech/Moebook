package com.moebook.app.data

object LibrarySortMode {
    const val RECENT = "recent"
    const val CUSTOM = "custom"
}

/**
 * Applies the library's display order without mutating the stored book list.
 * `books` stays in import order so "recent" can use a stable sort, while
 * "custom" honors the saved id order and appends books added after it was
 * created.
 */
fun List<Book>.orderedForLibrary(sortMode: String, customOrder: List<String>): List<Book> {
    if (sortMode != LibrarySortMode.CUSTOM) {
        return sortedByDescending { it.lastOpenedAt }
    }
    val byId = associateBy { it.id }
    val ordered = customOrder.mapNotNull { byId[it] }
    val included = ordered.mapTo(HashSet()) { it.id }
    return ordered + filter { it.id !in included }
}
