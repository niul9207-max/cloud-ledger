package com.example.yunzhangben.ui.page.add

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backspace
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yunzhangben.data.model.Category
import com.example.yunzhangben.data.model.CategoryType
import com.example.yunzhangben.di.AppContainer
import com.example.yunzhangben.ui.component.AppCard
import com.example.yunzhangben.ui.theme.Background
import com.example.yunzhangben.ui.theme.Divider
import com.example.yunzhangben.ui.theme.ExpenseColor
import com.example.yunzhangben.ui.theme.Primary
import com.example.yunzhangben.ui.theme.Surface
import com.example.yunzhangben.ui.theme.TextPrimary
import com.example.yunzhangben.ui.theme.TextSecondary
import com.example.yunzhangben.worker.SyncScheduler

@Composable
fun AddScreen(container: AppContainer, billId: Long? = null, onClose: () -> Unit) {
    val vm: AddViewModel = viewModel(
        factory = AddViewModel.factory(container.billRepository, container.categoryRepository)
    )
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(billId) {
        if (billId != null) vm.loadForEdit(billId)
    }

    LaunchedEffect(Unit) {
        vm.events.collect {
            SyncScheduler.enqueue(context)
            Toast.makeText(context, "已保存，正在同步", Toast.LENGTH_SHORT).show()
            // 前台先立即试一次，断网时保留 WorkManager 的重试队列
            runCatching { container.syncEngine.syncAll() }
            onClose()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onClose) {
                Text("取消", fontSize = 14.sp, color = TextSecondary)
            }
            Text(
                if (state.editingId != null) "编辑账单" else "记一笔",
                modifier = Modifier.weight(1f),
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Text(
                "待同步",
                modifier = Modifier.width(64.dp),
                fontSize = 11.sp,
                color = TextSecondary
            )
        }

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            TypeSwitch(state.type, vm::setType)
            Spacer(Modifier.height(12.dp))
            AmountCard(state.amount)
            if (state.error != null) {
                Text(state.error!!, color = ExpenseColor, fontSize = 12.sp,
                    modifier = Modifier.padding(top = 6.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text("分类", fontSize = 13.sp, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
            CategoryGrid(state.visibleCategories(), state.categoryId, vm::selectCategory)
            Spacer(Modifier.height(14.dp))
            DateRow(state.date, vm::shiftDate)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = state.note,
                onValueChange = vm::onNoteChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("备注（可选）", fontSize = 13.sp, color = TextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Surface,
                    unfocusedContainerColor = Surface
                )
            )
            Spacer(Modifier.height(14.dp))
        }

        Keypad(onKey = vm::pressKey)
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                .height(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Primary)
                .clickable(enabled = !state.saving) { vm.save() },
            contentAlignment = Alignment.Center
        ) {
            if (state.saving) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
                Text("保存并同步", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun TypeSwitch(type: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(Color(0xFFEDF1F8))
            .padding(4.dp)
    ) {
        listOf(CategoryType.EXPENSE to "支出", CategoryType.INCOME to "收入").forEach { (value, label) ->
            val selected = type == value
            Box(
                modifier = Modifier.weight(1f).height(34.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) Surface else Color.Transparent)
                    .clickable { onSelect(value) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label, fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) Primary else TextSecondary
                )
            }
        }
    }
}

@Composable
private fun AmountCard(amount: String) {
    AppCard(color = Color(0xFFEAF1FF)) {
        Column {
            Text("金额", fontSize = 12.sp, color = TextSecondary)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("¥", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = Primary)
                Spacer(Modifier.width(4.dp))
                Text(
                    if (amount.isBlank()) "0.00" else amount,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End
                )
            }
        }
    }
}

@Composable
private fun CategoryGrid(
    categories: List<Category>,
    selectedId: Long?,
    onSelect: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        categories.chunked(4).forEach { rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { category ->
                    CategoryCell(category, category.id == selectedId, Modifier.weight(1f)) {
                        onSelect(category.id)
                    }
                }
                repeat(4 - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun CategoryCell(
    category: Category,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier.clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(46.dp).clip(CircleShape)
                .background(if (selected) Color(0xFFEAF1FF) else Surface)
                .border(if (selected) 1.5.dp else 0.dp,
                    if (selected) Primary else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(category.icon, fontSize = 21.sp)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            category.name, fontSize = 11.sp,
            color = if (selected) Primary else TextSecondary,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun DateRow(date: String, onShift: (Long) -> Unit) {
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("日期", fontSize = 13.sp, color = TextSecondary, modifier = Modifier.weight(1f))
            Text("‹", fontSize = 26.sp, color = TextSecondary,
                modifier = Modifier.clickable { onShift(-1) }.padding(horizontal = 12.dp))
            Text(date, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
            Text("›", fontSize = 26.sp, color = TextSecondary,
                modifier = Modifier.clickable { onShift(1) }.padding(horizontal = 12.dp))
        }
    }
}

@Composable
private fun Keypad(onKey: (String) -> Unit) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf(".", "0", "DEL")
    )
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { key ->
                    Box(
                        modifier = Modifier.weight(1f).height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Surface)
                            .clickable { onKey(key) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (key == "DEL") {
                            Icon(Icons.Outlined.Backspace, contentDescription = "删除",
                                tint = TextPrimary, modifier = Modifier.size(20.dp))
                        } else {
                            Text(key, fontSize = 20.sp, color = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}
