package com.example.yunzhangben.ui.page.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.yunzhangben.data.model.BillRow
import com.example.yunzhangben.data.model.MonthSummary
import com.example.yunzhangben.di.AppContainer
import com.example.yunzhangben.ui.component.AppCard
import com.example.yunzhangben.ui.component.CategoryBadge
import com.example.yunzhangben.ui.component.EmptyState
import com.example.yunzhangben.ui.component.MiniLineChart
import com.example.yunzhangben.ui.component.PageHeader
import com.example.yunzhangben.ui.component.SectionTitle
import com.example.yunzhangben.ui.component.SyncBadge
import com.example.yunzhangben.ui.format.formatAmount
import com.example.yunzhangben.ui.format.formatMoney
import com.example.yunzhangben.ui.format.formatSignedMoney
import com.example.yunzhangben.ui.format.parseAmountToCents
import com.example.yunzhangben.ui.theme.Background
import com.example.yunzhangben.ui.theme.ExpenseColor
import com.example.yunzhangben.ui.theme.IncomeColor
import com.example.yunzhangben.ui.theme.Primary
import com.example.yunzhangben.ui.theme.Surface
import com.example.yunzhangben.ui.theme.TextPrimary
import com.example.yunzhangben.ui.theme.TextSecondary
import com.example.yunzhangben.ui.theme.WarningColor

@Composable
fun HomeScreen(
    container: AppContainer,
    onOpenBills: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenBill: (Long) -> Unit
) {
    val vm: HomeViewModel = viewModel(
        factory = HomeViewModel.factory(container.billRepository, container.budgetRepository)
    )
    val summary by vm.summary.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()
    val daily by vm.daily.collectAsStateWithLifecycle()
    val budget by vm.budgetAmount.collectAsStateWithLifecycle()
    val pending by vm.pending.collectAsStateWithLifecycle()

    var showBudgetDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PageHeader(
                title = "首页统计",
                subtitle = monthLabel(vm.month.value),
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SyncBadge(pending)
                        Spacer(Modifier.width(4.dp))
                        IconButton(onClick = onOpenStats) {
                            Icon(Icons.Outlined.BarChart, contentDescription = "统计报表", tint = TextSecondary)
                        }
                    }
                }
            )
        }
        item { BalanceCard(summary) }
        item {
            BudgetCard(
                budget = budget,
                expense = summary.expense,
                onSetBudget = { showBudgetDialog = true }
            )
        }
        item { TrendCard(daily.map { it.total.toFloat() }) }
        item { SectionTitle("最近账单", "查看全部", onOpenBills) }
        if (recent.isEmpty()) {
            item { AppCard { EmptyState("本月还没有账单，点底部「记一笔」开始") } }
        }
        items(recent, key = { it.bill.id }) { row -> BillListItem(row) { onOpenBill(row.bill.id) } }
        item { Spacer(Modifier.height(6.dp)) }
    }

    if (showBudgetDialog) {
        BudgetDialog(
            current = budget,
            onDismiss = { showBudgetDialog = false },
            onSave = { vm.saveBudget(it); showBudgetDialog = false }
        )
    }
}

private fun monthLabel(month: String): String {
    val parts = month.split("-")
    return if (parts.size == 2) parts[0] + "年" + parts[1].toInt() + "月" else month
}

@Composable
private fun BalanceCard(summary: MonthSummary) {
    AppCard(color = Color(0xFFEAF1FF)) {
        Column {
            Text("本月结余", fontSize = 12.sp, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            Text(
                formatMoney(summary.income - summary.expense),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(Modifier.height(14.dp))
            Row {
                Column(modifier = Modifier.weight(1f)) {
                    Text("收入", fontSize = 12.sp, color = TextSecondary)
                    Text("+ " + formatAmount(summary.income), fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold, color = IncomeColor)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("支出", fontSize = 12.sp, color = TextSecondary)
                    Text("- " + formatAmount(summary.expense), fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold, color = ExpenseColor)
                }
            }
        }
    }
}

@Composable
private fun BudgetCard(budget: Long, expense: Long, onSetBudget: () -> Unit) {
    val fraction = if (budget <= 0) 0f else (expense.toFloat() / budget).coerceIn(0f, 1f)
    AppCard {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("本月预算", fontSize = 13.sp, color = TextSecondary, modifier = Modifier.weight(1f))
                Text(if (budget > 0) "修改" else "设置", fontSize = 12.sp, color = Primary,
                    modifier = Modifier.clickable(onClick = onSetBudget))
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    if (budget > 0) formatMoney(budget) else "未设置",
                    fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary
                )
                Spacer(Modifier.weight(1f))
                if (budget > 0) {
                    Text((fraction * 100).toInt().toString() + "%", fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (fraction >= 0.9f) ExpenseColor else WarningColor)
                }
            }
            if (budget > 0) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = if (fraction >= 0.9f) ExpenseColor else Primary,
                    trackColor = Color(0xFFE8EDF7)
                )
                Spacer(Modifier.height(6.dp))
                Text("已用 " + formatAmount(expense) + " / " + formatAmount(budget),
                    fontSize = 11.sp, color = TextSecondary)
            } else {
                Spacer(Modifier.height(4.dp))
                Text("设置预算后，首页会显示进度", fontSize = 11.sp, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun TrendCard(values: List<Float>) {
    AppCard {
        Column {
            SectionTitle("近 7 日支出")
            Spacer(Modifier.height(6.dp))
            MiniLineChart(values = values.takeLast(7))
            if (values.isEmpty()) {
                Text("暂无支出", fontSize = 11.sp, color = TextSecondary,
                    modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}

@Composable
private fun BillListItem(row: BillRow, onClick: () -> Unit) {
    val income = row.categoryType == 1
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryBadge(row.categoryIcon)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                buildString {
                    append(row.categoryName)
                    if (row.bill.note.isNotBlank()) append(" · ").append(row.bill.note)
                },
                fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(row.bill.date + " · " + if (income) "收入" else "支出",
                fontSize = 11.sp, color = TextSecondary)
        }
        Text(
            formatSignedMoney(row.bill.amount, income),
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (income) IncomeColor else ExpenseColor
        )
    }
}

@Composable
private fun BudgetDialog(current: Long, onDismiss: () -> Unit, onSave: (Long) -> Unit) {
    var text by remember {
        mutableStateOf(if (current > 0) String.format("%.0f", current / 100.0) else "")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("设置本月预算") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("预算金额（元）") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = {
                val cents = parseAmountToCents(text)
                if (cents != null && cents > 0) onSave(cents)
            }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
