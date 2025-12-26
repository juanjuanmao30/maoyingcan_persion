package com.example.libraryhomework.repository

import com.example.libraryhomework.algorithm.HybridTree
import com.example.libraryhomework.data.dao.BookDao
import com.example.libraryhomework.data.model.Book
import com.example.libraryhomework.model.LibraryError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LibraryRepository(
    private val stockTree: HybridTree,
    private val bookDao: BookDao
) {
    suspend fun loadCategories(): List<Book> = withContext(Dispatchers.IO) {
        bookDao.getAllBooks()
    }

    suspend fun queryCategoryStock(categoryId: Int): Int = withContext(Dispatchers.Default) {
        stockTree.queryRange(categoryId, categoryId)
    }

    suspend fun borrowBook(categoryId: Int): Result<Int> = withContext(Dispatchers.Default) {
        val current = stockTree.queryRange(categoryId, categoryId)
        if (current <= 0) {
            return@withContext Result.failure(LibraryError.InsufficientStock(categoryId))
        }
        stockTree.updatePoint(categoryId, -1)
        syncBookStock(categoryId, current - 1)
        Result.success(current - 1)
    }

    suspend fun returnBook(categoryId: Int): Result<Int> = withContext(Dispatchers.Default) {
        val current = stockTree.queryRange(categoryId, categoryId)
        stockTree.updatePoint(categoryId, 1)
        syncBookStock(categoryId, current + 1)
        Result.success(current + 1)
    }

    private suspend fun syncBookStock(categoryId: Int, newStock: Int) {
        withContext(Dispatchers.IO) {
            val books = bookDao.getBooksByCategory(categoryId)
            if (books.isNotEmpty()) {
                val first = books.first()
                bookDao.updateBook(first.copy(stock = newStock))
            }
        }
    }
}
