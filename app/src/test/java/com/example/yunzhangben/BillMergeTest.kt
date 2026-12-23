package com.example.yunzhangben

import com.example.yunzhangben.data.model.Bill
import com.example.yunzhangben.data.model.SyncState
import com.example.yunzhangben.data.remote.BillDto
import com.example.yunzhangben.data.sync.MergeAction
import com.example.yunzhangben.data.sync.decideMerge
import org.junit.Assert.assertEquals
import org.junit.Test

class BillMergeTest {

    private fun local(updateTime: Long, state: Int = SyncState.SYNCED) = Bill(
        id = 1, amount = 100, categoryId = 1, date = "2026-12-02",
        syncState = state, opId = "op", updateTime = updateTime
    )

    private fun remote(updateTime: Long, deleted: Boolean = false) = BillDto(
        cloudId = "c1", opId = "op", amount = 200, categoryId = 2,
        date = "2026-12-03", note = "remote", updateTime = updateTime, deleted = deleted
    )

    @Test
    fun remoteNewBillIsApplied() {
        assertEquals(MergeAction.APPLY_REMOTE, decideMerge(null, remote(100)))
    }

    @Test
    fun remoteTombstoneWithoutLocalIsIgnored() {
        assertEquals(MergeAction.IGNORE, decideMerge(null, remote(100, deleted = true)))
    }

    @Test
    fun newerRemoteWins() {
        assertEquals(MergeAction.APPLY_REMOTE, decideMerge(local(100), remote(200)))
        assertEquals(MergeAction.DELETE_LOCAL, decideMerge(local(100), remote(200, deleted = true)))
    }

    @Test
    fun olderRemoteLetsSyncedLocalPushBack() {
        assertEquals(MergeAction.KEEP_LOCAL_PUSH, decideMerge(local(300, SyncState.SYNCED), remote(200)))
    }

    @Test
    fun olderRemoteKeepsPendingLocal() {
        assertEquals(MergeAction.KEEP_LOCAL, decideMerge(local(300, SyncState.PENDING), remote(200)))
        assertEquals(MergeAction.KEEP_LOCAL, decideMerge(local(300, SyncState.FAILED), remote(200)))
    }

    @Test
    fun equalTimestampRemoteWins() {
        assertEquals(MergeAction.APPLY_REMOTE, decideMerge(local(100), remote(100)))
    }
}
