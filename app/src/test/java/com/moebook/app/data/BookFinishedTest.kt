package com.moebook.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookFinishedTest {
    private fun book(progress: Float = 0f, finished: Boolean = false) = Book(
        id = "book",
        title = "测试",
        author = "作者",
        format = "TXT",
        filePath = "/tmp/book.txt",
        progress = progress,
        finished = finished,
    )

    @Test
    fun completionRequiresTheExplicitFinishedFlag() {
        assertFalse(book(progress = 1f, finished = false).isFinished)
        assertTrue(book(progress = 0.2f, finished = true).isFinished)
        assertTrue(book(progress = 1f, finished = true).isFinished)
    }
}
