package com.example.yunzhangben.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.yunzhangben.data.model.Budget
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {

    @Query("SELECT * FROM budget WHERE month = :month ORDER BY id DESC LIMIT 1")
    fun observeByMonth(month: String): Flow<Budget?>

    @Query("SELECT * FROM budget WHERE month = :month ORDER BY id DESC LIMIT 1")
    suspend fun getByMonth(month: String): Budget?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(budget: Budget): Long

    @Query("DELETE FROM budget")
    suspend fun deleteAll()
}
