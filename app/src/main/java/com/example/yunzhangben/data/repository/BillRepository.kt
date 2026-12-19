package com.example.yunzhangben.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.example.yunzhangben.data.db.BillDao
import com.example.yunzhangben.data.model.Bill
import com.example.yunzhangben.data.model.BillRow
import com.example.yunzhangben.data.model.CategorySum
import com.example.yunzhangben.data.model.DailySum
import com.example.yunzhangben.data.model.MonthSummary
import com.example.yunzhangben.data.model.SyncState
import kotlinx.coroutines.flow.Flow

class BillRepository(private val dao: BillDao) {

    fun paging(month: String, categoryId: Long?, keyword: String? = null): Flow<PagingData<BillRow>> =
        Pager(
            config = PagingConfig(
                pageSize = 20,
                prefetchDistance = 5,
                enablePlaceholders = false
            ),
            pagingSourceFactory = {
                dao.pagingByMonth("$month%", categoryId, keyword?.let { "%$it%" })
            }
        ).flow

    fun recent(month: String, limit: Int = 5): Flow<List<BillRow>> =
        dao.observeRecent("$month%", limit)

    fun monthSummary(month: String): Flow<MonthSummary> = dao.observeMonthSummary("$month%")

    fun expenseByCategory(month: String): Flow<List<CategorySum>> =
        dao.sumExpenseByCategory("$month%")

    fun dailyExpense(month: String): Flow<List<DailySum>> = dao.observeDailyExpense("$month%")

    fun pendingCount(): Flow<Int> = dao.observeUnsyncedCount()

    fun syncedCount(): Flow<Int> = dao.observeCountByState(SyncState.SYNCED)

    fun failedCount(): Flow<Int> = dao.observeCountByState(SyncState.FAILED)

    suspend fun pendingTombstones(): List<com.example.yunzhangben.data.model.Bill> =
        dao.listPendingTombstones()

    suspend fun add(bill: Bill): Long = dao.insert(bill)

    suspend fun update(bill: Bill) = dao.update(bill)

    suspend fun softDelete(id: Long) = dao.deleteSoft(id)

    suspend fun getById(id: Long): Bill? = dao.getById(id)

    suspend fun pendingBills(): List<Bill> = dao.listForUpload()

    suspend fun unsyncedCount(): Int = dao.countUnsynced()

    suspend fun markSyncing(id: Long) = dao.updateSyncState(id, SyncState.SYNCING)

    suspend fun markSynced(id: Long, cloudId: String) = dao.markSynced(id, cloudId)

    suspend fun markPending(id: Long) = dao.updateSyncState(id, SyncState.PENDING)

    suspend fun markFailed(id: Long) = dao.updateSyncState(id, SyncState.FAILED)

    suspend fun deleteHard(id: Long) = dao.deleteHard(id)
}
