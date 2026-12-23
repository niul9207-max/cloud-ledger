package com.example.yunzhangben.data.sync

import com.example.yunzhangben.data.model.Bill
import com.example.yunzhangben.data.model.SyncState
import com.example.yunzhangben.data.remote.BillDto

enum class MergeAction {
    /** 云端只是墓碑且本地没有，忽略 */
    IGNORE,
    /** 云端更新且已删除：本地物理删除 */
    DELETE_LOCAL,
    /** 云端更新：用云端覆盖本地（没有则插入） */
    APPLY_REMOTE,
    /** 本地更新且已同步：标回 PENDING，让上传把本地版本推回去 */
    KEEP_LOCAL_PUSH,
    /** 本地还有待同步改动且更新：保持现状，稍后上传 */
    KEEP_LOCAL
}

/**
 * 多设备合并的冲突策略：Last-Write-Wins（按 updateTime 比较，时间相同以云端为准）。
 */
fun decideMerge(local: Bill?, remote: BillDto): MergeAction {
    if (local == null) {
        return if (remote.deleted) MergeAction.IGNORE else MergeAction.APPLY_REMOTE
    }
    if (remote.updateTime >= local.updateTime) {
        return if (remote.deleted) MergeAction.DELETE_LOCAL else MergeAction.APPLY_REMOTE
    }
    return if (local.syncState == SyncState.SYNCED) MergeAction.KEEP_LOCAL_PUSH else MergeAction.KEEP_LOCAL
}
