package com.example.libraryhomework.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "fine_rules")
data class FineRule(
    @PrimaryKey
    @ColumnInfo(name = "category_id") val categoryId: Int,
    @ColumnInfo(name = "daily_fine_amount") val dailyFineAmount: Int
)
