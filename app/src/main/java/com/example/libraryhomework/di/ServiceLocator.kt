package com.example.libraryhomework.di

import android.content.Context
import com.example.libraryhomework.algorithm.HybridTree
import com.example.libraryhomework.algorithm.UnionFind
import com.example.libraryhomework.data.db.AppDatabase
import com.example.libraryhomework.data.model.Book
import com.example.libraryhomework.data.model.FineRule
import com.example.libraryhomework.data.model.Student
import com.example.libraryhomework.repository.FineRepository
import com.example.libraryhomework.repository.LibraryRepository
import com.example.libraryhomework.repository.PermissionRepository
import com.example.libraryhomework.util.PasswordHasher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ServiceLocator {
    private var initialized = false
    private lateinit var appContext: Context
    private lateinit var stockTree: HybridTree
    private lateinit var fineTree: HybridTree
    private lateinit var unionFind: UnionFind

    lateinit var database: AppDatabase
        private set
    lateinit var libraryRepository: LibraryRepository
        private set
    lateinit var fineRepository: FineRepository
        private set
    lateinit var permissionRepository: PermissionRepository
        private set

    suspend fun initialize(context: Context) {
        if (initialized) return
        appContext = context.applicationContext
        database = withContext(Dispatchers.IO) { AppDatabase.getInstance(appContext) }
        seedDataIfEmpty()
        buildAlgorithms()
        libraryRepository = LibraryRepository(stockTree, database.bookDao())
        fineRepository = FineRepository(fineTree, database.fineRuleDao())
        permissionRepository = PermissionRepository(unionFind, database.studentDao())
        initialized = true
    }

    private suspend fun seedDataIfEmpty() = withContext(Dispatchers.IO) {
        val bookDao = database.bookDao()
        val studentDao = database.studentDao()
        val fineRuleDao = database.fineRuleDao()
        if (bookDao.getAllBooks().isEmpty()) {
            val demoBooks = listOf(
                Book(id = 1, categoryId = 1, name = "数据结构", stock = 30),
                Book(id = 2, categoryId = 2, name = "操作系统", stock = 24),
                Book(id = 3, categoryId = 3, name = "计算机网络", stock = 20),
                Book(id = 4, categoryId = 4, name = "编译原理", stock = 15),
                Book(id = 5, categoryId = 5, name = "人工智能导论", stock = 12)
            )
            demoBooks.forEach { bookDao.insertBook(it) }
        }
        if (fineRuleDao.getAllFineRules().isEmpty()) {
            val demoRules = listOf(
                FineRule(categoryId = 1, dailyFineAmount = 5),
                FineRule(categoryId = 2, dailyFineAmount = 5),
                FineRule(categoryId = 3, dailyFineAmount = 6),
                FineRule(categoryId = 4, dailyFineAmount = 6),
                FineRule(categoryId = 5, dailyFineAmount = 8)
            )
            demoRules.forEach { fineRuleDao.insertFineRule(it) }
        }
        if (studentDao.getAllStudents().isEmpty()) {
            val demoStudents = listOf(
                Student(id = 1001, name = "Alice", passwordHash = PasswordHasher.hash("password")),
                Student(id = 1002, name = "Bob", passwordHash = PasswordHasher.hash("password")),
                Student(id = 1003, name = "Cindy", passwordHash = PasswordHasher.hash("password"), hasOverdue = true)
            )
            demoStudents.forEach { studentDao.insertStudent(it) }
        }
    }

    private suspend fun buildAlgorithms() {
        val (books, fineRules, students) = withContext(Dispatchers.IO) {
            Triple(
                database.bookDao().getAllBooks(),
                database.fineRuleDao().getAllFineRules(),
                database.studentDao().getAllStudents()
            )
        }

        withContext(Dispatchers.Default) {
            val maxCategoryId = (books.maxOfOrNull { it.categoryId } ?: 10).coerceAtLeast(10)
            val size = maxCategoryId + 5
            stockTree = HybridTree(size)
            val stockByCategory = books.groupBy { it.categoryId }.mapValues { entry ->
                entry.value.sumOf { it.stock }
            }
            stockByCategory.forEach { (categoryId, stock) ->
                stockTree.updatePoint(categoryId, stock)
            }

            val fineSize = (fineRules.maxOfOrNull { it.categoryId } ?: size).coerceAtLeast(size)
            fineTree = HybridTree(fineSize)
            fineRules.forEach { rule ->
                fineTree.updatePoint(rule.categoryId, rule.dailyFineAmount)
            }

            val maxStudentId = (students.maxOfOrNull { it.id } ?: 1000) + 1
            unionFind = UnionFind(maxStudentId)
            students.filter { it.hasOverdue }.forEach { unionFind.markOverdue(it.id) }
        }
    }

    suspend fun rebuildUnionFind() {
        val students = withContext(Dispatchers.IO) { database.studentDao().getAllStudents() }
        withContext(Dispatchers.Default) {
            val maxStudentId = (students.maxOfOrNull { it.id } ?: 1000) + 1
            unionFind = UnionFind(maxStudentId)
            students.filter { it.hasOverdue }.forEach { unionFind.markOverdue(it.id) }
            permissionRepository = PermissionRepository(unionFind, database.studentDao())
        }
    }
}
