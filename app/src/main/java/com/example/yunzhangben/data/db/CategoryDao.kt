package com.example.yunzhangben.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.yunzhangben.data.model.Category
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<Category>)

    @Query("SELECT * FROM category ORDER BY type, id")
    fun observeAll(): Flow<List<Category>>

    @Query("SELECT * FROM category ORDER BY type, id")
    suspend fun getAll(): List<Category>

    @Query("SELECT * FROM category WHERE type = :type ORDER BY id")
    suspend fun getByType(type: Int): List<Category>

    @Query("SELECT * FROM category WHERE id = :id")
    suspend fun getById(id: Long): Category?
}
