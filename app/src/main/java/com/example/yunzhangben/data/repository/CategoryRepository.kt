package com.example.yunzhangben.data.repository

import com.example.yunzhangben.data.db.CategoryDao
import com.example.yunzhangben.data.model.Category
import kotlinx.coroutines.flow.Flow

class CategoryRepository(private val dao: CategoryDao) {
    fun observeAll(): Flow<List<Category>> = dao.observeAll()
    suspend fun getAll(): List<Category> = dao.getAll()
    suspend fun getById(id: Long): Category? = dao.getById(id)
    suspend fun getByType(type: Int): List<Category> = dao.getByType(type)
}
