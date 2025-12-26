package com.example.libraryhomework.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.libraryhomework.data.model.BorrowRecord

@Dao
interface BorrowRecordDao {
    @Query("SELECT * FROM borrow_records WHERE student_id = :studentId")
    suspend fun getRecordsByStudentId(studentId: Int): List<BorrowRecord>

    @Insert
    suspend fun insertRecord(record: BorrowRecord)

    @Update
    suspend fun updateRecord(record: BorrowRecord)
}
