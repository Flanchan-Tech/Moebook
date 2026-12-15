package com.moebook.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryOrderTest {
    private fun book(id: String, lastOpenedAt: Long = 0L) = Book(
        id = id,
        title = id,
        author = "作者",
        format = "TXT",
        filePath = "/tmp/$id.txt",
        lastOpenedAt = lastOpenedAt,
    )

    @Test
    fun recentModeSortsByLastOpenedAndKeepsTiesStable() {
        val books = listOf(
            book("a"),
            book("b", lastOpenedAt = 20L),
            book("c"),
            book("d", lastOpenedAt = 10L),
        )

        assertEquals(
            listOf("b", "d", "a", "c"),
            books.orderedForLibrary(LibrarySortMode.RECENT, emptyList()).map { it.id },
        )
    }

    @Test
    fun customModeUsesSavedOrderAndAppendsNewBooks() {
        val books = listOf(book("a"), book("b"), book("c"), book("new"))

        assertEquals(
            listOf("c", "a", "b", "new"),
            books.orderedForLibrary(
                LibrarySortMode.CUSTOM,
                listOf("c", "missing", "a", "b"),
            ).map { it.id },
        )
    }
}
