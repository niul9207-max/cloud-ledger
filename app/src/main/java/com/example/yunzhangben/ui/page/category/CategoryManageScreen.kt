package com.example.yunzhangben.ui.page.category

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yunzhangben.data.model.Category
import com.example.yunzhangben.data.model.CategoryType
import com.example.yunzhangben.di.AppContainer
import com.example.yunzhangben.ui.component.CategoryBadge
import com.example.yunzhangben.ui.theme.Background
import com.example.yunzhangben.ui.theme.Divider
import com.example.yunzhangben.ui.theme.ExpenseColor
import com.example.yunzhangben.ui.theme.Primary
import com.example.yunzhangben.ui.theme.Surface
import com.example.yunzhangben.ui.theme.TextPrimary
import com.example.yunzhangben.ui.theme.TextSecondary

private val emojiChoices = listOf(
    "🍜", "🍔", "☕", "🚌", "🛍", "🏠", "🎮", "💊", "📚", "📦",
    "💰", "🎁", "📈", "✈️", "🐱", "🎵", "🏋️", "💡", "🎬", "🧾"
)

@Composable
fun CategoryManageScreen(container: AppContainer, onBack: () -> Unit) {
    val vm: CategoryManageViewModel = viewModel(
        factory = CategoryManageViewModel.factory(container.categoryRepository)
    )
    val categories by vm.categories.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Category?>(null) }
    var deleteTarget by remember { mutableStateOf<Category?>(null) }

    LaunchedEffect(Unit) {
        vm.messages.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    Column(modifier = Modifier.fillMaxSize().background(Background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("‹ 返回", fontSize = 14.sp, color = TextSecondary) }
            Text(
                "分类管理", modifier = Modifier.weight(1f),
                fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.width(64.dp))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(categories, key = { it.id }) { c ->
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp)).background(Surface)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryBadge(c.icon, size = 40)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(c.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                        Text(
                            if (c.type == CategoryType.EXPENSE) "支出" else "收入",
                            fontSize = 11.sp, color = TextSecondary
                        )
                    }
                    IconButton(onClick = { editing = c; showEditor = true }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "编辑",
                            tint = TextSecondary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { deleteTarget = c }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "删除",
                            tint = ExpenseColor, modifier = Modifier.size(20.dp))
                    }
                }
            }
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                        .clip(RoundedCornerShape(12.dp)).background(Primary)
                        .clickable { editing = null; showEditor = true },
                    contentAlignment = Alignment.Center
                ) {
                    Text("＋ 新增分类", color = Color.White, fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showEditor) {
        CategoryEditDialog(
            initial = editing,
            onDismiss = { showEditor = false },
            onSave = { name, icon, type ->
                val current = editing
                if (current == null) vm.add(name, icon, type)
                else vm.update(current.copy(name = name, icon = icon, type = type))
                showEditor = false
            }
        )
    }

    val target = deleteTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("删除分类「" + target.name + "」？") },
            text = { Text("该分类下已有账单时不能删除。") },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(target)
                    deleteTarget = null
                }) { Text("删除", color = ExpenseColor) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("取消") } }
        )
    }
}

@Composable
private fun CategoryEditDialog(
    initial: Category?,
    onDismiss: () -> Unit,
    onSave: (String, String, Int) -> Unit
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name ?: "") }
    var icon by remember(initial?.id) { mutableStateOf(initial?.icon ?: "📦") }
    var type by remember(initial?.id) { mutableStateOf(initial?.type ?: CategoryType.EXPENSE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "新增分类" else "编辑分类") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 12) name = it },
                    label = { Text("分类名称") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Primary,
                        unfocusedBorderColor = Divider
                    )
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(CategoryType.EXPENSE to "支出", CategoryType.INCOME to "收入").forEach { (v, label) ->
                        val selected = type == v
                        Box(
                            modifier = Modifier.weight(1f).height(36.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) Primary else Color(0xFFEDF1F8))
                                .clickable { type = v },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, fontSize = 13.sp,
                                color = if (selected) Color.White else TextSecondary,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                        }
                    }
                }
                Text("图标", fontSize = 12.sp, color = TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    emojiChoices.forEach { e ->
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape)
                                .background(if (e == icon) Color(0xFFEAF1FF) else Color(0xFFF1F4FA))
                                .border(if (e == icon) 1.5.dp else 0.dp,
                                    if (e == icon) Primary else Color.Transparent, CircleShape)
                                .clickable { icon = e },
                            contentAlignment = Alignment.Center
                        ) { Text(e, fontSize = 19.sp) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, icon, type) }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
