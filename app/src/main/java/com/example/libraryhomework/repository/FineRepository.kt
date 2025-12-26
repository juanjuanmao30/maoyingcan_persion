package com.example.libraryhomework.repository

import com.example.libraryhomework.algorithm.HybridTree
import com.example.libraryhomework.data.dao.FineRuleDao
import com.example.libraryhomework.data.model.FineRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class FineRepository(
    private val fineTree: HybridTree,
    private val fineRuleDao: FineRuleDao
) {
    suspend fun loadFineRules(): List<FineRule> = withContext(Dispatchers.IO) {
        fineRuleDao.getAllFineRules()
    }

    suspend fun adjustFineRules(startCategoryId: Int, endCategoryId: Int, delta: Int): Result<Unit> =
        withContext(Dispatchers.Default) {
            fineTree.updateRange(startCategoryId, endCategoryId, delta)
            Result.success(Unit)
        }

    suspend fun queryFineAmount(categoryId: Int): Int = withContext(Dispatchers.Default) {
        fineTree.queryPoint(categoryId)
    }

    suspend fun calculateTotalFine(categoryId: Int, overdueDays: Int): Int = withContext(Dispatchers.Default) {
        val daily = fineTree.queryPoint(categoryId)
        daily * overdueDays
    }
}
