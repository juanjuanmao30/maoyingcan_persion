package com.example.libraryhomework.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "borrow_records")
data class BorrowRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "student_id") val studentId: Int,
    @ColumnInfo(name = "book_id") val bookId: Int,
    @ColumnInfo(name = "borrow_time") val borrowTime: Long,
    @ColumnInfo(name = "return_time") val returnTime: Long? = null,
    @ColumnInfo(name = "overdue_days") val overdueDays: Int = 0
)
