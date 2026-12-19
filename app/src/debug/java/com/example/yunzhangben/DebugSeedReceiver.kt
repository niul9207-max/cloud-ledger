package com.example.yunzhangben

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.yunzhangben.data.model.Bill
import com.example.yunzhangben.data.model.Budget
import com.example.yunzhangben.data.model.SyncState
import kotlinx.coroutines.runBlocking
import java.time.LocalDate

/**
 * 仅 Debug：灌入演示数据（跨 3 个月），方便验收首页/统计/同步。
 * adb shell am broadcast -a com.example.yunzhangben.DEBUG_SEED -p com.example.yunzhangben
 */
class DebugSeedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) return
        val container = (context.applicationContext as YunZhangBenApp).container
        runBlocking {
            val dao = container.database.billDao()
            if (dao.countByNotePrefix("种子%") > 0) return@runBlocking
            val today = LocalDate.now()
            val months = listOf(
                today,
                today.minusMonths(1),
                today.minusMonths(2)
            )
            val template = listOf(
                Triple(1, 12800L, "午餐"),
                Triple(2, 600L, "地铁"),
                Triple(3, 9400L, "日用品"),
                Triple(5, 4500L, "电影"),
                Triple(7, 6800L, "技术书"),
                Triple(4, 150000L, "房租"),
                Triple(6, 3200L, "感冒药")
            )
            months.forEachIndexed { monthIndex, month ->
                template.forEachIndexed { i, (cat, amount, note) ->
                    val day = (i * 3 + 1).coerceAtMost(month.lengthOfMonth())
                    val date = month.withDayOfMonth(day)
                    dao.insert(
                        Bill(
                            amount = amount + monthIndex * 700L,
                            categoryId = cat.toLong(),
                            date = date.toString(),
                            note = "种子-" + note,
                            syncState = if (monthIndex == 0) SyncState.PENDING else SyncState.SYNCED,
                            cloudId = if (monthIndex == 0) null else "seed-" + date + "-" + cat
                        )
                    )
                }
                dao.insert(
                    Bill(
                        amount = 800000L,
                        categoryId = 9,
                        date = month.withDayOfMonth(5).toString(),
                        note = "种子-工资",
                        syncState = if (monthIndex == 0) SyncState.PENDING else SyncState.SYNCED,
                        cloudId = if (monthIndex == 0) null else "seed-salary-" + month
                    )
                )
            }
            val month = today.toString().substring(0, 7)
            container.budgetRepository.save(Budget(month = month, totalAmount = 500000L))
        }
    }

    companion object {
        const val ACTION = "com.example.yunzhangben.DEBUG_SEED"
    }
}
