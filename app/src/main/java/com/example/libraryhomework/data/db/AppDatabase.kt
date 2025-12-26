package com.example.libraryhomework.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.libraryhomework.data.dao.BookDao
import com.example.libraryhomework.data.dao.BorrowRecordDao
import com.example.libraryhomework.data.dao.FineRuleDao
import com.example.libraryhomework.data.dao.StudentDao
import com.example.libraryhomework.data.model.Book
import com.example.libraryhomework.data.model.BorrowRecord
import com.example.libraryhomework.data.model.FineRule
import com.example.libraryhomework.data.model.Student

@Database(
    entities = [Book::class, Student::class, FineRule::class, BorrowRecord::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun studentDao(): StudentDao
    abstract fun fineRuleDao(): FineRuleDao
    abstract fun borrowRecordDao(): BorrowRecordDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "library-db"
            )
                .fallbackToDestructiveMigration()
                .build()
                .also { INSTANCE = it }
        }
    }
}
