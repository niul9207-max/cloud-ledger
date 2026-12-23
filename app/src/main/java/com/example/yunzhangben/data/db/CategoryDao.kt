package com.example.yunzhangben.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.yunzhangben.data.model.Category
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<Category>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOne(category: Category)

    @Update
    suspend fun update(category: Category)

    @Query("DELETE FROM category WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM category ORDER BY type, id")
    fun observeAll(): Flow<List<Category>>

    @Query("SELECT * FROM category ORDER BY type, id")
    suspend fun getAll(): List<Category>

    @Query("SELECT * FROM category WHERE type = :type ORDER BY id")
    suspend fun getByType(type: Int): List<Category>

    @Query("SELECT * FROM category WHERE id = :id")
    suspend fun getById(id: Long): Category?
}
