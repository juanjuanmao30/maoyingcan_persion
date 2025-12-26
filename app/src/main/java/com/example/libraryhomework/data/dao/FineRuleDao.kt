package com.example.libraryhomework.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.libraryhomework.data.model.FineRule

@Dao
interface FineRuleDao {
    @Query("SELECT * FROM fine_rules")
    suspend fun getAllFineRules(): List<FineRule>

    @Query("SELECT * FROM fine_rules WHERE category_id = :categoryId")
    suspend fun getFineRuleByCategoryId(categoryId: Int): FineRule?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFineRule(fineRule: FineRule)
}
