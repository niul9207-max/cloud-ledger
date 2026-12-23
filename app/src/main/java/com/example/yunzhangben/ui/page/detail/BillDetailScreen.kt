package com.example.yunzhangben.ui.page.detail

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.yunzhangben.data.model.SyncState
import com.example.yunzhangben.di.AppContainer
import com.example.yunzhangben.ui.component.AppCard
import com.example.yunzhangben.ui.component.CategoryBadge
import com.example.yunzhangben.ui.component.EmptyState
import com.example.yunzhangben.ui.format.formatMoney
import com.example.yunzhangben.ui.format.formatSyncTime
import com.example.yunzhangben.ui.theme.Background
import com.example.yunzhangben.ui.theme.Divider
import com.example.yunzhangben.ui.theme.ExpenseColor
import com.example.yunzhangben.ui.theme.IncomeColor
import com.example.yunzhangben.ui.theme.Primary
import com.example.yunzhangben.ui.theme.Surface
import com.example.yunzhangben.ui.theme.TextPrimary
import com.example.yunzhangben.ui.theme.TextSecondary
import com.example.yunzhangben.worker.SyncScheduler
import kotlinx.coroutines.launch

@Composable
fun BillDetailScreen(
    container: AppContainer,
    billId: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit
) {
    val bill by remember(billId) { container.billRepository.observeById(billId) }
        .collectAsStateWithLifecycle(initialValue = null)
    val categories by container.categoryRepository.observeAll()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var showDelete by remember { mutableStateOf(false) }
    val category = categories.firstOrNull { it.id == bill?.categoryId }

    Column(modifier = Modifier.fillMaxSize().background(Background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("‹ 返回", fontSize = 14.sp, color = TextSecondary) }
            Text(
                "账单详情", modifier = Modifier.weight(1f),
                fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            TextButton(onClick = onEdit, enabled = bill != null) {
                Text("编辑", fontSize = 14.sp, color = Primary)
            }
        }

        val current = bill
        if (current == null) {
            EmptyState("账单不存在或已删除")
        } else {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppCard(color = Color(0xFFEAF1FF)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CategoryBadge(category?.icon ?: "📦", size = 52)
                        Spacer(Modifier.height(8.dp))
                        Text(category?.name ?: "未知分类", fontSize = 13.sp, color = TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            (if (category?.type == 1) "+ " else "- ") + formatMoney(current.amount),
                            fontSize = 30.sp, fontWeight = FontWeight.Bold,
                            color = if (category?.type == 1) IncomeColor else TextPrimary
                        )
                    }
                }

                AppCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DetailRow("类型", if (category?.type == 1) "收入" else "支出")
                        DetailRow("日期", current.date)
                        DetailRow("备注", current.note.ifBlank { "无" })
                        DetailRow("同步状态", syncStateText(current.syncState))
                        DetailRow("账单 ID", current.id.toString())
                        DetailRow("opId", current.opId)
                        DetailRow("云端 ID", current.cloudId ?: "未上传")
                        DetailRow("更新时间", formatSyncTime(current.updateTime))
                    }
                }

                Box(
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                        .clip(RoundedCornerShape(12.dp)).background(Color(0xFFFEECEC))
                        .clickable { showDelete = true },
                    contentAlignment = Alignment.Center
                ) {
                    Text("删除这笔账单", color = ExpenseColor, fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (showDelete && bill != null) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("删除这笔账单？") },
            text = { Text("删除后可在账单页 5 秒内撤销") },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    scope.launch {
                        container.billRepository.softDelete(billId)
                        SyncScheduler.enqueue(context)
                        runCatching { container.syncEngine.syncAll() }
                        Toast.makeText(context, "已删除", Toast.LENGTH_SHORT).show()
                        onBack()
                    }
                }) { Text("删除", color = ExpenseColor) }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("取消") } }
        )
    }
}

private fun syncStateText(state: Int): String = when (state) {
    SyncState.PENDING -> "待同步"
    SyncState.SYNCING -> "同步中"
    SyncState.SYNCED -> "已同步"
    SyncState.FAILED -> "同步失败（等待重试）"
    else -> "未知"
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(label, fontSize = 13.sp, color = TextSecondary, modifier = Modifier.width(84.dp))
        Text(value, fontSize = 13.sp, color = TextPrimary, modifier = Modifier.weight(1f))
    }
}
