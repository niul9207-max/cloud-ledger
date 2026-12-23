package com.example.yunzhangben.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.yunzhangben.di.AppContainer
import com.example.yunzhangben.ui.page.add.AddScreen
import com.example.yunzhangben.ui.page.bills.BillsScreen
import com.example.yunzhangben.ui.page.category.CategoryManageScreen
import com.example.yunzhangben.ui.page.detail.BillDetailScreen
import com.example.yunzhangben.ui.page.home.HomeScreen
import com.example.yunzhangben.ui.page.stats.StatsScreen
import com.example.yunzhangben.ui.page.sync.SyncScreen
import com.example.yunzhangben.ui.theme.Background
import com.example.yunzhangben.ui.theme.Primary
import com.example.yunzhangben.ui.theme.TextSecondary
import com.example.yunzhangben.worker.SyncScheduler

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "首页", Icons.Filled.Home),
    Tab("bills", "账单", Icons.AutoMirrored.Filled.ReceiptLong),
    Tab("add", "记一笔", Icons.Filled.AddCircle),
    Tab("profile", "我的", Icons.Filled.Person)
)

private fun hideBottomBar(route: String?): Boolean =
    route != null && (route.startsWith("add") || route.startsWith("detail/") || route == "categories")

@Composable
fun MainScaffold(container: AppContainer) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val context = LocalContext.current

    // 登录态进入主界面时补一次同步：WorkManager 负责后台，前台立即兜底
    LaunchedEffect(Unit) {
        SyncScheduler.enqueue(context)
        runCatching { container.syncEngine.syncAll() }
    }

    Scaffold(
        containerColor = Background,
        bottomBar = {
            if (!hideBottomBar(currentRoute)) {
                NavigationBar(containerColor = Color.White) {
                    tabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (tab.route == "add") {
                                    nav.navigate("add")
                                } else {
                                    nav.navigate(tab.route) {
                                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    tab.icon,
                                    contentDescription = tab.label,
                                    tint = if (selected) Primary else TextSecondary
                                )
                            },
                            label = {
                                Text(
                                    tab.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) Primary else TextSecondary
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = Primary.copy(alpha = 0.10f)
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = "home",
            modifier = Modifier.padding(padding).fillMaxSize()
        ) {
            composable("home") {
                HomeScreen(
                    container = container,
                    onOpenBills = { nav.navigate("bills") },
                    onOpenStats = { nav.navigate("stats") },
                    onOpenBill = { id -> nav.navigate("detail/" + id) }
                )
            }
            composable("bills") {
                BillsScreen(container, onOpenDetail = { id -> nav.navigate("detail/" + id) })
            }
            composable("stats") { StatsScreen(container) }
            composable(
                route = "add?billId={billId}",
                arguments = listOf(navArgument("billId") {
                    type = NavType.LongType
                    defaultValue = -1L
                })
            ) { entry ->
                val billId = entry.arguments?.getLong("billId")?.takeIf { it > 0 }
                AddScreen(container, billId) { nav.popBackStack() }
            }
            composable(
                route = "detail/{billId}",
                arguments = listOf(navArgument("billId") { type = NavType.LongType })
            ) { entry ->
                val id = entry.arguments?.getLong("billId") ?: 0L
                BillDetailScreen(
                    container = container,
                    billId = id,
                    onBack = { nav.popBackStack() },
                    onEdit = { nav.navigate("add?billId=" + id) }
                )
            }
            composable("categories") {
                CategoryManageScreen(container, onBack = { nav.popBackStack() })
            }
            composable("profile") {
                SyncScreen(
                    container,
                    onOpenStats = { nav.navigate("stats") },
                    onOpenCategories = { nav.navigate("categories") }
                )
            }
        }
    }
}
