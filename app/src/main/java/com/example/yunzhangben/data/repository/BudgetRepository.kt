package com.example.yunzhangben.data.repository

import com.example.yunzhangben.data.db.BudgetDao
import com.example.yunzhangben.data.model.Budget
import kotlinx.coroutines.flow.Flow

class BudgetRepository(private val dao: BudgetDao) {
    fun observe(month: String): Flow<Budget?> = dao.observeByMonth(month)
    suspend fun get(month: String): Budget? = dao.getByMonth(month)
    suspend fun save(budget: Budget) = dao.upsert(budget)
    suspend fun clearAll() = dao.deleteAll()
}