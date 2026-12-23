package com.example.yunzhangben.ui.page.bills

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.yunzhangben.data.model.BillRow
import com.example.yunzhangben.data.model.Category
import com.example.yunzhangben.di.AppContainer
import com.example.yunzhangben.ui.component.CategoryBadge
import com.example.yunzhangben.ui.component.EmptyState
import com.example.yunzhangben.ui.component.PageHeader
import com.example.yunzhangben.ui.component.SyncBadge
import com.example.yunzhangben.ui.format.formatSignedMoney
import com.example.yunzhangben.ui.theme.Background
import com.example.yunzhangben.ui.theme.Divider
import com.example.yunzhangben.ui.theme.ExpenseColor
import com.example.yunzhangben.ui.theme.IncomeColor
import com.example.yunzhangben.ui.theme.Primary
import com.example.yunzhangben.ui.theme.Surface
import com.example.yunzhangben.ui.theme.TextPrimary
import com.example.yunzhangben.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BillsScreen(container: AppContainer, onOpenDetail: (Long) -> Unit) {
    val vm: BillsViewModel = viewModel(
        factory = BillsViewModel.factory(
            container.billRepository, container.categoryRepository, container.syncEngine
        )
    )
    val month by vm.month.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val selectedCategory by vm.categoryId.collectAsStateWithLifecycle()
    val keyword by vm.keyword.collectAsStateWithLifecycle()
    val pending by vm.pending.collectAsStateWithLifecycle()
    val undo by vm.undoTarget.collectAsStateWithLifecycle()
    val items = vm.bills.collectAsLazyPagingItems()
    val context = androidx.compose.ui.platform.LocalContext.current
    var deleteTarget by remember { mutableStateOf<BillRow?>(null) }

    LaunchedEffect(undo?.bill?.opId) {
        if (undo != null) {
            delay(5000)
            vm.clearUndo()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Background)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            PageHeader("账单", subtitle = "长按账单可删除", trailing = { SyncBadge(pending) })
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = keyword,
                onValueChange = vm::setKeyword,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("搜索备注...", fontSize = 13.sp, color = TextSecondary) },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null,
                        tint = TextSecondary, modifier = Modifier.size(18.dp))
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Surface,
                    unfocusedContainerColor = Surface
                )
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vm.months) { m ->
                    MonthPill(
                        text = monthShort(m),
                        selected = m == month,
                        onClick = { vm.selectMonth(m) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    MonthPill("全部", selectedCategory == null, onClick = { vm.selectCategory(null) })
                }
                items(categories) { c ->
                    MonthPill(
                        (if (c.type == 0) "" else "+") + c.name,
                        selectedCategory == c.id,
                        onClick = { vm.selectCategory(c.id) }
                    )
                }
            }
        }

        if (undo != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF4E3))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("已删除 " + undo!!.text, fontSize = 12.sp, color = TextSecondary,
                    modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    vm.undoDelete()
                    com.example.yunzhangben.worker.SyncScheduler.enqueue(context)
                }) { Text("撤销", fontSize = 13.sp, color = Primary) }
            }
        }

        if (items.loadState.refresh is LoadState.Loading && items.itemCount == 0) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Primary)
            }
        } else if (items.loadState.refresh is LoadState.NotLoading && items.itemCount == 0) {
            EmptyState("这个月还没有账单")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp)
            ) {
                items(
                    count = items.itemCount,
                    key = { index -> items.peek(index)?.bill?.id ?: ("row-" + index) }
                ) { index ->
                    val row = items[index]
                    if (row != null) {
                        val prev = if (index > 0) items.peek(index - 1) else null
                        if (prev == null || prev.bill.date != row.bill.date) {
                            DayHeader(row.bill.date)
                        }
                        BillCard(
                            row = row,
                            divider = prev != null && prev.bill.date == row.bill.date,
                            onClick = { onOpenDetail(row.bill.id) },
                            onLongClick = { deleteTarget = row }
                        )
                    }
                }
                item {
                    if (items.loadState.append is LoadState.Loading) {
                        Box(modifier = Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Primary)
                        }
                    }
                }
            }
        }
    }

    val target = deleteTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("删除这笔账单？") },
            text = {
                Text(target.categoryName + " · " + formatSignedMoney(target.bill.amount, target.categoryType == 1))
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(target)
                    com.example.yunzhangben.worker.SyncScheduler.enqueue(context)
                    deleteTarget = null
                }) { Text("删除", color = ExpenseColor) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("取消") } }
        )
    }
}

private fun monthShort(month: String): String {
    val parts = month.split("-")
    return if (parts.size == 2) parts[1].toInt().toString() + "月" else month
}

@Composable
private fun MonthPill(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Primary else Surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(
            text,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) Color.White else TextSecondary
        )
    }
}

@Composable
private fun DayHeader(date: String) {
    val label = runCatching {
        val d = LocalDate.parse(date)
        val week = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.CHINA)
        (d.monthValue.toString() + "月" + d.dayOfMonth + "日 · " + week)
    }.getOrDefault(date)
    Text(label, fontSize = 12.sp, color = TextSecondary, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
}

@Composable
private fun BillCard(row: BillRow, divider: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val income = row.categoryType == 1
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Surface)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryBadge(row.categoryIcon, size = 38)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                row.categoryName,
                fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                row.bill.note.ifBlank { "无备注" },
                fontSize = 11.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                formatSignedMoney(row.bill.amount, income),
                fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                color = if (income) IncomeColor else ExpenseColor
            )
            Spacer(Modifier.height(2.dp))
            Text(
                if (row.bill.syncState == 2) "已同步" else "待同步",
                fontSize = 10.sp,
                color = if (row.bill.syncState == 2) TextSecondary else Color(0xFFF59E0B)
            )
        }
    }
}
