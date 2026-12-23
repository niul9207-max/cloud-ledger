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
import com.example.yunzhangben.data.remote.BillDto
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

    fun categorySums(month: String, type: Int): Flow<List<CategorySum>> =
        dao.sumByCategory("$month%", type)

    fun expenseByCategory(month: String): Flow<List<CategorySum>> = categorySums(month, 0)

    fun maxExpense(month: String): Flow<Long> = dao.observeMaxExpense("$month%")

    fun dailyExpense(month: String): Flow<List<DailySum>> = dao.observeDailyExpense("$month%")

    fun pendingCount(): Flow<Int> = dao.observeUnsyncedCount()

    fun syncedCount(): Flow<Int> = dao.observeCountByState(SyncState.SYNCED)

    fun failedCount(): Flow<Int> = dao.observeCountByState(SyncState.FAILED)

    suspend fun pendingTombstones(): List<Bill> = dao.listPendingTombstones()

    suspend fun add(bill: Bill): Long = dao.insert(bill)

    suspend fun update(bill: Bill) = dao.update(bill)

    suspend fun softDelete(id: Long) = dao.deleteSoft(id)

    suspend fun restoreDeleted(id: Long) = dao.restoreSoftDelete(id)

    suspend fun getById(id: Long): Bill? = dao.getById(id)

    fun observeById(id: Long): Flow<Bill?> = dao.observeById(id)

    suspend fun getByOpId(opId: String): Bill? = dao.getByOpId(opId)

    suspend fun allBills(): List<Bill> = dao.getAll()

    suspend fun pendingBills(): List<Bill> = dao.listForUpload()

    suspend fun unsyncedCount(): Int = dao.countUnsynced()

    suspend fun markSyncing(id: Long) = dao.updateSyncState(id, SyncState.SYNCING)

    suspend fun markSynced(id: Long, cloudId: String) = dao.markSynced(id, cloudId)

    suspend fun markPending(id: Long) = dao.updateSyncState(id, SyncState.PENDING)

    suspend fun markFailed(id: Long) = dao.updateSyncState(id, SyncState.FAILED)

    suspend fun deleteHard(id: Long) = dao.deleteHard(id)

    suspend fun clearAll() = dao.deleteAll()

    /** 拉取到本机没有的云端账单：直接标记已同步后插入 */
    suspend fun insertRemote(dto: BillDto) {
        dao.insert(
            Bill(
                amount = dto.amount,
                categoryId = dto.categoryId,
                date = dto.date,
                note = dto.note,
                syncState = SyncState.SYNCED,
                cloudId = dto.cloudId,
                opId = dto.opId,
                updateTime = dto.updateTime,
                deleted = false
            )
        )
    }

    /** 拉取到比本地更新的云端版本：覆盖本地并标记已同步 */
    suspend fun applyRemote(local: Bill, dto: BillDto) {
        dao.update(
            local.copy(
                amount = dto.amount,
                categoryId = dto.categoryId,
                date = dto.date,
                note = dto.note,
                cloudId = dto.cloudId ?: local.cloudId,
                updateTime = dto.updateTime,
                deleted = false,
                syncState = SyncState.SYNCED
            )
        )
    }
}
