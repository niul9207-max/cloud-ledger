package com.example.yunzhangben

import com.example.yunzhangben.data.model.Bill
import com.example.yunzhangben.data.model.SyncState
import com.example.yunzhangben.data.sync.toDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BillDtoTest {

    @Test
    fun dtoKeepsIdempotencyKeyAndTombstone() {
        val bill = Bill(
            id = 1,
            amount = 1234,
            categoryId = 2,
            date = "2026-12-02",
            note = "午餐",
            syncState = SyncState.SYNCED,
            cloudId = "c_abc",
            opId = "op-fixed",
            updateTime = 999,
            deleted = true
        )
        val dto = bill.toDto()
        assertEquals("op-fixed", dto.opId)
        assertEquals("c_abc", dto.cloudId)
        assertTrue(dto.deleted)
        assertEquals(1234L, dto.amount)
    }

    @Test
    fun eachNewBillGetsUniqueOpId() {
        val a = Bill(amount = 1, categoryId = 1, date = "2026-12-02")
        val b = Bill(amount = 1, categoryId = 1, date = "2026-12-02")
        assertTrue(a.opId.isNotBlank())
        assertNotEquals(a.opId, b.opId)
    }
}
