package com.example.yunzhangben.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * 账单。金额统一用 Long 存「分」，避免浮点误差。
 * opId 是客户端生成的幂等键，服务端按它去重。
 */
@Entity(
    tableName = "bill",
    indices = [
        Index("date"),
        Index("syncState"),
        Index(value = ["opId"], unique = true)
    ]
)
data class Bill(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Long,
    val categoryId: Long,
    val date: String,
    val note: String = "",
    val syncState: Int = SyncState.PENDING,
    val cloudId: String? = null,
    val opId: String = UUID.randomUUID().toString(),
    val updateTime: Long = System.currentTimeMillis(),
    val deleted: Boolean = false
)

object SyncState {
    const val PENDING = 0
    const val SYNCING = 1
    const val SYNCED = 2
    const val FAILED = 3
}
