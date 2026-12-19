package com.example.yunzhangben.data.sync

import com.example.yunzhangben.data.local.SettingsStore
import com.example.yunzhangben.data.model.Bill
import com.example.yunzhangben.data.remote.ApiService
import com.example.yunzhangben.data.remote.BillDto
import com.example.yunzhangben.data.remote.UnauthorizedException
import com.example.yunzhangben.data.remote.unwrap
import com.example.yunzhangben.data.repository.BillRepository

data class SyncResult(
    val uploaded: Int,
    val failed: Int,
    val remaining: Int
)

class SyncEngine(
    private val billRepository: BillRepository,
    private val api: ApiService,
    private val settingsStore: SettingsStore
) {

    suspend fun syncAll(): SyncResult {
        var uploaded = 0
        var failed = 0

        // 先处理墓碑：本地已删的账单，服务端确认后物理删除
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
        return SyncResult(uploaded, failed, billRepository.unsyncedCount())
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
