package com.example.yunzhangben.data.db

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.yunzhangben.data.model.Bill
import com.example.yunzhangben.data.model.BillRow
import com.example.yunzhangben.data.model.CategorySum
import com.example.yunzhangben.data.model.DailySum
import com.example.yunzhangben.data.model.MonthSummary
import kotlinx.coroutines.flow.Flow

@Dao
interface BillDao {

    @Insert
    suspend fun insert(bill: Bill): Long

    @Update
    suspend fun update(bill: Bill)

    @Query("UPDATE bill SET deleted = 1, syncState = 0, updateTime = :time WHERE id = :id")
    suspend fun deleteSoft(id: Long, time: Long = System.currentTimeMillis())

    @Query("UPDATE bill SET deleted = 0, syncState = 0, updateTime = :time WHERE id = :id")
    suspend fun restoreSoftDelete(id: Long, time: Long = System.currentTimeMillis())

    @Query("SELECT * FROM bill WHERE id = :id")
    suspend fun getById(id: Long): Bill?

    @Query("SELECT * FROM bill WHERE id = :id")
    fun observeById(id: Long): Flow<Bill?>

    @Query("SELECT * FROM bill WHERE opId = :opId LIMIT 1")
    suspend fun getByOpId(opId: String): Bill?

    @Query("SELECT * FROM bill ORDER BY id")
    suspend fun getAll(): List<Bill>

    @Query("SELECT COUNT(*) FROM bill WHERE categoryId = :categoryId AND deleted = 0")
    suspend fun countByCategory(categoryId: Long): Int

    @Query("SELECT COUNT(*) FROM bill WHERE categoryId = :categoryId")
    suspend fun countByCategoryAll(categoryId: Long): Int

    @Query(
        """
        SELECT bill.*, category.name AS categoryName, category.icon AS categoryIcon,
               category.type AS categoryType
        FROM bill INNER JOIN category ON bill.categoryId = category.id
        WHERE bill.deleted = 0
          AND bill.date LIKE :monthPrefix
          AND (:categoryId IS NULL OR bill.categoryId = :categoryId)
          AND (:keyword IS NULL OR bill.note LIKE :keyword OR category.name LIKE :keyword)
        ORDER BY bill.date DESC, bill.id DESC
        """
    )
    fun pagingByMonth(
        monthPrefix: String,
        categoryId: Long?,
        keyword: String?
    ): PagingSource<Int, BillRow>

    @Query(
        """
        SELECT bill.*, category.name AS categoryName, category.icon AS categoryIcon,
               category.type AS categoryType
        FROM bill INNER JOIN category ON bill.categoryId = category.id
        WHERE bill.deleted = 0 AND bill.date LIKE :monthPrefix
        ORDER BY bill.date DESC, bill.id DESC
        LIMIT :limit
        """
    )
    fun observeRecent(monthPrefix: String, limit: Int = 5): Flow<List<BillRow>>

    @Query(
        """
        SELECT category.id AS categoryId, category.name AS name, category.icon AS icon,
               SUM(bill.amount) AS total
        FROM bill INNER JOIN category ON bill.categoryId = category.id
        WHERE bill.deleted = 0 AND bill.date LIKE :monthPrefix AND category.type = :type
        GROUP BY category.id
        ORDER BY total DESC
        """
    )
    fun sumByCategory(monthPrefix: String, type: Int): Flow<List<CategorySum>>

    @Query(
        """
        SELECT COALESCE(MAX(bill.amount), 0)
        FROM bill INNER JOIN category ON bill.categoryId = category.id
        WHERE bill.deleted = 0 AND bill.date LIKE :monthPrefix AND category.type = 0
        """
    )
    fun observeMaxExpense(monthPrefix: String): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(CASE WHEN category.type = 0 THEN bill.amount ELSE 0 END), 0) AS expense,
               COALESCE(SUM(CASE WHEN category.type = 1 THEN bill.amount ELSE 0 END), 0) AS income
        FROM bill INNER JOIN category ON bill.categoryId = category.id
        WHERE bill.deleted = 0 AND bill.date LIKE :monthPrefix
        """
    )
    fun observeMonthSummary(monthPrefix: String): Flow<MonthSummary>

    @Query(
        """
        SELECT bill.date AS date, SUM(bill.amount) AS total
        FROM bill INNER JOIN category ON bill.categoryId = category.id
        WHERE bill.deleted = 0 AND bill.date LIKE :monthPrefix AND category.type = 0
        GROUP BY bill.date
        ORDER BY bill.date
        """
    )
    fun observeDailyExpense(monthPrefix: String): Flow<List<DailySum>>

    @Query("SELECT COUNT(*) FROM bill WHERE syncState = :state AND deleted = 0")
    fun observeCountByState(state: Int): Flow<Int>

    @Query("SELECT COUNT(*) FROM bill WHERE syncState IN (0, 3) AND deleted = 0")
    fun observeUnsyncedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM bill WHERE syncState IN (0, 3) AND deleted = 0")
    suspend fun countUnsynced(): Int

    @Query("SELECT COUNT(*) FROM bill WHERE syncState = :state AND deleted = 0")
    suspend fun countByState(state: Int): Int

    @Query("SELECT COUNT(*) FROM bill WHERE note LIKE :prefix")
    suspend fun countByNotePrefix(prefix: String): Int

    @Query("SELECT * FROM bill WHERE syncState = :state AND deleted = 0 ORDER BY id")
    suspend fun listByState(state: Int): List<Bill>

    @Query("SELECT * FROM bill WHERE syncState IN (0, 3) AND deleted = 0 ORDER BY id")
    suspend fun listForUpload(): List<Bill>

    @Query("SELECT * FROM bill WHERE deleted = 1 AND syncState = 0 ORDER BY id")
    suspend fun listPendingTombstones(): List<Bill>

    @Query("UPDATE bill SET syncState = :state, updateTime = :time WHERE id = :id")
    suspend fun updateSyncState(id: Long, state: Int, time: Long = System.currentTimeMillis())

    @Query("UPDATE bill SET syncState = 2, cloudId = :cloudId, updateTime = :time WHERE id = :id")
    suspend fun markSynced(id: Long, cloudId: String, time: Long = System.currentTimeMillis())

    @Query("DELETE FROM bill WHERE id = :id")
    suspend fun deleteHard(id: Long)

    @Query("DELETE FROM bill")
    suspend fun deleteAll()
}
