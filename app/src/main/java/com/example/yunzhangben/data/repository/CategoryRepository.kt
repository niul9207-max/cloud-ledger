package com.example.yunzhangben.data.repository

import com.example.yunzhangben.data.db.BillDao
import com.example.yunzhangben.data.db.CategoryDao
import com.example.yunzhangben.data.model.Category
import kotlinx.coroutines.flow.Flow

class CategoryRepository(
    private val dao: CategoryDao,
    private val billDao: BillDao? = null
) {
    fun observeAll(): Flow<List<Category>> = dao.observeAll()
    suspend fun getAll(): List<Category> = dao.getAll()
    suspend fun getById(id: Long): Category? = dao.getById(id)
    suspend fun getByType(type: Int): List<Category> = dao.getByType(type)

    suspend fun add(name: String, icon: String, type: Int): Result<Unit> = runCatching {
        val n = name.trim()
        if (n.isEmpty() || n.length > 12) throw IllegalArgumentException("分类名称需为 1–12 个字")
        val all = dao.getAll()
        if (all.any { it.name == n && it.type == type }) throw IllegalArgumentException("该分类已存在")
        val newId = (all.maxOfOrNull { it.id } ?: 0L) + 1
        dao.insertOne(Category(id = newId, name = n, icon = icon.ifBlank { "📦" }, type = type))
    }

    suspend fun update(category: Category): Result<Unit> = runCatching {
        val n = category.name.trim()
        if (n.isEmpty() || n.length > 12) throw IllegalArgumentException("分类名称需为 1–12 个字")
        val all = dao.getAll()
        if (all.any { it.id != category.id && it.name == n && it.type == category.type }) {
            throw IllegalArgumentException("该分类已存在")
        }
        dao.update(category.copy(name = n, icon = category.icon.ifBlank { "📦" }))
    }

    suspend fun delete(category: Category): Result<Unit> = runCatching {
        val used = billDao?.countByCategoryAll(category.id) ?: 0
        if (used > 0) throw IllegalStateException("该分类下已有 $used 笔账单，不能删除")
        dao.deleteById(category.id)
    }
}
