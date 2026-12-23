package com.example.yunzhangben.data.sync

import com.example.yunzhangben.data.local.SettingsStore
import com.example.yunzhangben.data.model.Bill
import com.example.yunzhangben.data.remote.ApiService
import com.example.yunzhangben.data.remote.BillDto
import com.example.yunzhangben.data.remote.UnauthorizedException
import com.example.yunzhangben.data.remote.unwrap
import com.example.yunzhangben.data.repository.BillRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class SyncResult(
    val uploaded: Int,
    val failed: Int,
    val remaining: Int,
    val pulled: Int = 0
)

class SyncEngine(
    private val billRepository: BillRepository,
    private val api: ApiService,
    private val settingsStore: SettingsStore
) {

    private val mutex = Mutex()

    /** 让外部（如撤销删除）在同步临界区内安全修改本地数据 */
    suspend fun <T> withLock(block: suspend () -> T): T = mutex.withLock { block() }

    suspend fun syncAll(): SyncResult = mutex.withLock { syncAllLocked() }

    private suspend fun syncAllLocked(): SyncResult {
        var uploaded = 0
        var failed = 0
        var pulled = 0

        // 1. 先拉取云端，与本地合并（LWW 冲突策略）
        val remote = api.pullBills(0).unwrap()
        val localByOp = billRepository.allBills().associateBy { it.opId }
        for (dto in remote) {
            val local = localByOp[dto.opId]
            when (decideMerge(local, dto)) {
                MergeAction.APPLY_REMOTE -> {
                    if (local == null) billRepository.insertRemote(dto)
                    else billRepository.applyRemote(local, dto)
                    pulled++
                }
                MergeAction.DELETE_LOCAL -> {
                    if (local != null) billRepository.deleteHard(local.id)
                    pulled++
                }
                MergeAction.KEEP_LOCAL_PUSH -> {
                    if (local != null) billRepository.markPending(local.id)
                }
                MergeAction.KEEP_LOCAL, MergeAction.IGNORE -> Unit
            }
        }

        // 2. 处理墓碑：本地已删的账单，服务端确认后物理删除
        billRepository.pendingTombstones().forEach { tomb ->
            try {
                if (tomb.cloudId == null) {
                    billRepository.deleteHard(tomb.id)
                } else {
                    api.uploadBill(tomb.toDto().copy(deleted = true)).unwrap()
                    billRepository.deleteHard(tomb.id)
                }
            } catch (e: UnauthorizedException) {
                throw e
            } catch (_: Exception) {
                // 留到下次重试
            }
        }

        // 3. 上传本地待同步 / 失败重试的账单
        val pending = billRepository.pendingBills()
        for (bill in pending) {
            billRepository.markSyncing(bill.id)
            try {
                val result = api.uploadBill(bill.toDto()).unwrap()
                billRepository.markSynced(bill.id, result.cloudId)
                uploaded++
            } catch (e: UnauthorizedException) {
                billRepository.markPending(bill.id)
                throw e
            } catch (e: Exception) {
                billRepository.markFailed(bill.id)
                failed++
            }
        }

        settingsStore.setLastSync(System.currentTimeMillis())
        return SyncResult(uploaded, failed, billRepository.unsyncedCount(), pulled)
    }
}

fun Bill.toDto(): BillDto = BillDto(
    cloudId = cloudId,
    opId = opId,
    amount = amount,
    categoryId = categoryId,
    date = date,
    note = note,
    updateTime = updateTime,
    deleted = deleted
)
