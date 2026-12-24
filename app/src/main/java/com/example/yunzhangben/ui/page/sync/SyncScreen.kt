package com.example.yunzhangben.ui.page.sync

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.yunzhangben.data.remote.toServerMessage
import kotlinx.coroutines.launch
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yunzhangben.data.model.CategoryType
import com.example.yunzhangben.di.AppContainer
import com.example.yunzhangben.ui.component.AppCard
import com.example.yunzhangben.ui.component.ClickRow
import com.example.yunzhangben.ui.component.PageHeader
import com.example.yunzhangben.ui.component.SectionTitle
import com.example.yunzhangben.ui.component.SyncBadge
import com.example.yunzhangben.ui.format.formatAmount
import com.example.yunzhangben.ui.format.formatSyncTime
import com.example.yunzhangben.ui.format.parseAmountToCents
import com.example.yunzhangben.ui.theme.Background
import com.example.yunzhangben.ui.theme.Divider
import com.example.yunzhangben.ui.theme.ExpenseColor
import com.example.yunzhangben.ui.theme.Primary
import com.example.yunzhangben.ui.theme.Surface
import com.example.yunzhangben.ui.theme.TextPrimary
import com.example.yunzhangben.ui.theme.TextSecondary
import com.example.yunzhangben.ui.theme.WarningColor

@Composable
fun SyncScreen(container: AppContainer, onOpenStats: () -> Unit, onOpenCategories: () -> Unit) {
    val vm: SyncViewModel = viewModel(
        factory = SyncViewModel.factory(
            container.billRepository, container.budgetRepository, container.categoryRepository,
            container.settingsStore, container.sessionManager, container.authRepository,
            container.syncEngine
        )
    )
    val pending by vm.pending.collectAsStateWithLifecycle()
    val synced by vm.synced.collectAsStateWithLifecycle()
    val failed by vm.failed.collectAsStateWithLifecycle()
    val lastSync by vm.lastSyncAt.collectAsStateWithLifecycle()
    val userId by vm.userId.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val budget by vm.budget.collectAsStateWithLifecycle()
    val syncing by vm.syncing.collectAsStateWithLifecycle()
    val serverUrl by vm.serverUrl.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var showServerDialog by remember { mutableStateOf(false) }
    var showCategories by remember { mutableStateOf(false) }
    var showBudget by remember { mutableStateOf(false) }
    var showLogout by remember { mutableStateOf(false) }
    var showChangePassword by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showClearData by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    LaunchedEffect(Unit) {
        vm.messages.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PageHeader("我的 · 云同步", trailing = { SyncBadge(pending) })

        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(52.dp).clip(CircleShape).background(Color(0xFFDBEAFE)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        userId.take(1).uppercase(),
                        fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Primary
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(userId, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Text("本地优先 · 登录后自动同步", fontSize = 12.sp, color = TextSecondary)
                }
            }
        }

        AppCard {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("同步状态", fontSize = 13.sp, color = TextSecondary, modifier = Modifier.weight(1f))
                    Text(
                        if (pending == 0) "已同步" else "待同步 " + pending + " 条",
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        color = if (pending == 0) Primary else WarningColor
                    )
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { if (pending == 0) 1f else 0.35f },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                    color = if (pending == 0) Primary else WarningColor,
                    trackColor = Color(0xFFE8EDF7)
                )
                Spacer(Modifier.height(8.dp))
                Row {
                    StatColumn("待同步", pending, Modifier.weight(1f))
                    StatColumn("已同步", synced, Modifier.weight(1f))
                    StatColumn("失败", failed, Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                Text("上次同步 " + formatSyncTime(lastSync), fontSize = 11.sp, color = TextSecondary)
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                        .clip(RoundedCornerShape(12.dp)).background(Primary)
                        .clickable(enabled = !syncing) { vm.sync() },
                    contentAlignment = Alignment.Center
                ) {
                    if (syncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp
                        )
                    } else {
                        Text("立即同步", color = Color.White, fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        AppCard {
            Column {
                ClickRow("统计报表", onClick = onOpenStats)
                DividerLine()
                ClickRow(
                    title = "服务器地址",
                    trailing = {
                        Text(
                            serverUrl.removePrefix("http://").removePrefix("https://"),
                            fontSize = 11.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.width(170.dp)
                        )
                    },
                    onClick = { showServerDialog = true }
                )
                DividerLine()
                ClickRow("分类管理", onClick = onOpenCategories)
                DividerLine()
                ClickRow("预算设置", onClick = { showBudget = true })
                DividerLine()
                ClickRow("修改密码", onClick = { showChangePassword = true })
                DividerLine()
                ClickRow("关于版本", onClick = { showAbout = true })
                DividerLine()
                ClickRow("清空本地数据", onClick = { showClearData = true })
                DividerLine()
                ClickRow("退出登录", titleColor = ExpenseColor, onClick = { showLogout = true })
            }
        }

        Text(
            "断网时照常记账，联网后自动上传；重复同步不会产生重复账单。",
            fontSize = 11.sp, color = TextSecondary,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
        )
        Spacer(Modifier.height(8.dp))
    }

    if (showServerDialog) {
        var text by remember(serverUrl) { mutableStateOf(serverUrl) }
        AlertDialog(
            onDismissRequest = { showServerDialog = false },
            title = { Text("服务器地址") },
            text = {
                Column {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("Base URL") },
                        placeholder = { Text("http://10.0.2.2:3000/") },
                        singleLine = true
                    )
                    Text(
                        "模拟器：http://10.0.2.2:3000/　真机：http://电脑局域网IP:3000/　云端：https://你的域名/",
                        fontSize = 11.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.saveServerUrl(text)
                    showServerDialog = false
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showServerDialog = false }) { Text("取消") } }
        )
    }

    if (showChangePassword) {
        var oldPwd by remember { mutableStateOf("") }
        var newPwd by remember { mutableStateOf("") }
        var confirmPwd by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showChangePassword = false },
            title = { Text("修改密码") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = oldPwd, onValueChange = { oldPwd = it; error = null },
                        label = { Text("原密码") }, singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()
                    )
                    OutlinedTextField(
                        value = newPwd, onValueChange = { newPwd = it; error = null },
                        label = { Text("新密码（6–64 位）") }, singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()
                    )
                    OutlinedTextField(
                        value = confirmPwd, onValueChange = { confirmPwd = it; error = null },
                        label = { Text("确认新密码") }, singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()
                    )
                    if (error != null) Text(error!!, color = ExpenseColor, fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    when {
                        newPwd.length < 6 -> error = "新密码至少 6 位"
                        newPwd != confirmPwd -> error = "两次输入的新密码不一致"
                        else -> scope.launch {
                            container.authRepository.changePassword(oldPwd, newPwd).fold(
                                onSuccess = {
                                    Toast.makeText(context, "密码已修改", Toast.LENGTH_SHORT).show()
                                    showChangePassword = false
                                },
                                onFailure = { e ->
                                    error = when (e) {
                                        is com.example.yunzhangben.data.remote.ApiException -> e.message
                                        else -> e.toServerMessage()
                                    }
                                }
                            )
                        }
                    }
                }) { Text("确认修改") }
            },
            dismissButton = { TextButton(onClick = { showChangePassword = false }) { Text("取消") } }
        )
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("关于 Cloud Ledger") },
            text = {
                Text(
                    "版本 v" + com.example.yunzhangben.BuildConfig.VERSION_NAME + "\n\n" +
                        "本地优先的个人记账 App：Room 离线存储、WorkManager 同步、Canvas 图表、Node + SQLite 服务端。\n\n" +
                        "服务端地址可在「服务器地址」中配置；数据默认保存在本机。",
                    fontSize = 13.sp, color = TextSecondary, lineHeight = 20.sp
                )
            },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text("知道了") } }
        )
    }

    if (showClearData) {
        AlertDialog(
            onDismissRequest = { showClearData = false },
            title = { Text("清空本地数据？") },
            text = { Text("会删除本机所有账单和预算设置（云端数据保留，下次同步会重新拉取）。") },
            confirmButton = {
                TextButton(onClick = {
                    vm.clearLocalData()
                    showClearData = false
                }) { Text("清空", color = ExpenseColor) }
            },
            dismissButton = { TextButton(onClick = { showClearData = false }) { Text("取消") } }
        )
    }

    if (showCategories) {
        AlertDialog(
            onDismissRequest = { showCategories = false },
            title = { Text("分类管理") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    categories.forEach { c ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(c.icon, fontSize = 20.sp)
                            Spacer(Modifier.width(10.dp))
                            Text(c.name, fontSize = 14.sp, color = TextPrimary,
                                modifier = Modifier.weight(1f))
                            Text(
                                if (c.type == CategoryType.EXPENSE) "支出" else "收入",
                                fontSize = 12.sp, color = TextSecondary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCategories = false }) { Text("关闭") }
            }
        )
    }

    if (showBudget) {
        var text by remember {
            mutableStateOf(if (budget > 0) String.format("%.0f", budget / 100.0) else "")
        }
        AlertDialog(
            onDismissRequest = { showBudget = false },
            title = { Text("预算设置") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("本月预算（元）") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val cents = parseAmountToCents(text)
                    if (cents != null && cents > 0) {
                        vm.saveBudget(cents)
                        showBudget = false
                    }
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showBudget = false }) { Text("取消") } }
        )
    }

    if (showLogout) {
        AlertDialog(
            onDismissRequest = { showLogout = false },
            title = { Text("退出登录") },
            text = { Text("退出后本地账单仍保留，下次登录会继续同步。") },
            confirmButton = {
                TextButton(onClick = { vm.logout(); showLogout = false }) {
                    Text("退出", color = ExpenseColor)
                }
            },
            dismissButton = { TextButton(onClick = { showLogout = false }) { Text("取消") } }
        )
    }
}

@Composable
private fun StatColumn(label: String, value: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value.toString(), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Text(label, fontSize = 11.sp, color = TextSecondary)
    }
}

@Composable
private fun DividerLine() {
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Divider.copy(alpha = 0.6f)))
}
