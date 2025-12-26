package com.example.libraryhomework.repository

import com.example.libraryhomework.algorithm.UnionFind
import com.example.libraryhomework.data.dao.StudentDao
import com.example.libraryhomework.data.model.Student
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PermissionRepository(
    private val unionFind: UnionFind,
    private val studentDao: StudentDao
) {
    suspend fun loadStudents(): List<Student> = withContext(Dispatchers.IO) {
        studentDao.getAllStudents()
    }

    suspend fun checkBorrowPermission(studentId: Int): Boolean = withContext(Dispatchers.Default) {
        unionFind.checkBorrowPermission(studentId)
    }

    suspend fun markStudentOverdue(studentId: Int): Result<Unit> = withContext(Dispatchers.Default) {
        unionFind.markOverdue(studentId)
        Result.success(Unit)
    }
}
