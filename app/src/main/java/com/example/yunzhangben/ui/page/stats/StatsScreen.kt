package com.example.yunzhangben.ui.page.stats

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yunzhangben.data.model.CategorySum
import com.example.yunzhangben.di.AppContainer
import com.example.yunzhangben.ui.component.AppCard
import com.example.yunzhangben.ui.component.DonutChart
import com.example.yunzhangben.ui.component.DonutSlice
import com.example.yunzhangben.ui.component.EmptyState
import com.example.yunzhangben.ui.component.LineChart
import com.example.yunzhangben.ui.component.PageHeader
import com.example.yunzhangben.ui.component.SectionTitle
import com.example.yunzhangben.ui.format.formatAmount
import com.example.yunzhangben.ui.format.nowMonth
import com.example.yunzhangben.ui.theme.Background
import com.example.yunzhangben.ui.theme.ExpenseColor
import com.example.yunzhangben.ui.theme.IncomeColor
import com.example.yunzhangben.ui.theme.Primary
import com.example.yunzhangben.ui.theme.Surface
import com.example.yunzhangben.ui.theme.TextPrimary
import com.example.yunzhangben.ui.theme.TextSecondary

private val chartColors = listOf(
    Color(0xFF2563EB), Color(0xFFF59E0B), Color(0xFF10B981),
    Color(0xFF8B5CF6), Color(0xFFEF4444), Color(0xFF06B6D4),
    Color(0xFFEC4899), Color(0xFF64748B)
)

@Composable
fun StatsScreen(container: AppContainer) {
    val vm: StatsViewModel = viewModel(factory = StatsViewModel.factory(container.billRepository))
    val month by vm.month.collectAsStateWithLifecycle()
    val sums by vm.sums.collectAsStateWithLifecycle()
    val daily by vm.daily.collectAsStateWithLifecycle()
    val summary by vm.summary.collectAsStateWithLifecycle()
    val chartType by vm.chartType.collectAsStateWithLifecycle()
    val maxExpense by vm.maxExpense.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier.fillMaxSize().background(Background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PageHeader("统计报表", month.replace("-", "年") + "月")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(vm.months) { m ->
                val selected = m == month
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(50))
                        .background(if (selected) Primary else Surface)
                        .clickable { vm.selectMonth(m) }
                        .padding(horizontal = 13.dp, vertical = 7.dp)
                ) {
                    Text(
                        m.replace("-", "年") + "月",
                        fontSize = 12.sp,
                        color = if (selected) Color.White else TextSecondary,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
        CategoryCard(sums, chartType, vm::selectType)
        TrendCard(daily.map { it.total.toFloat() })
        SummaryCard(summary.expense, summary.income)
        MetricsCard(month, summary.expense, maxExpense)
        Spacer(Modifier.height(4.dp))
    }
}

private data class LegendItem(val name: String, val total: Long, val color: Color)

private fun buildLegend(sums: List<CategorySum>): List<LegendItem> {
    if (sums.size <= 5) {
        return sums.mapIndexed { i, s -> LegendItem(s.name, s.total, chartColors[i % chartColors.size]) }
    }
    val top = sums.take(4).mapIndexed { i, s ->
        LegendItem(s.name, s.total, chartColors[i % chartColors.size])
    }
    val others = sums.drop(4).sumOf { it.total }
    return top + LegendItem("其他", others, Color(0xFF94A3B8))
}

/** 最大余数法：显示出来的整数百分比一定合计 100 */
private fun percentLabels(items: List<LegendItem>): List<Int> {
    val total = items.sumOf { it.total }.coerceAtLeast(1L)
    val raw = items.map { it.total.toDouble() * 100.0 / total }
    val floors = raw.map { kotlin.math.floor(it).toInt() }.toMutableList()
    var remainder = 100 - floors.sum()
    val order = raw.indices.sortedByDescending { raw[it] - floors[it] }
    var i = 0
    while (remainder > 0 && order.isNotEmpty()) {
        floors[order[i % order.size]] += 1
        remainder--
        i++
    }
    return floors
}

@Composable
private fun CategoryCard(sums: List<CategorySum>, chartType: Int, onSelectType: (Int) -> Unit) {
    val total = sums.sumOf { it.total }.coerceAtLeast(1L)
    val legend = buildLegend(sums)
    val percents = percentLabels(legend)
    val isIncome = chartType == 1
    AppCard {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("分类占比", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary,
                    modifier = Modifier.weight(1f))
                listOf(0 to "支出", 1 to "收入").forEach { (v, label) ->
                    val selected = chartType == v
                    Box(
                        modifier = Modifier.padding(start = 6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) Primary else Color(0xFFEFF3FA))
                            .clickable { onSelectType(v) }
                            .padding(horizontal = 11.dp, vertical = 5.dp)
                    ) {
                        Text(label, fontSize = 11.sp,
                            color = if (selected) Color.White else TextSecondary,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (sums.isEmpty()) {
                EmptyState(if (isIncome) "本月暂无收入数据" else "本月暂无支出数据")
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DonutChart(
                        slices = legend.map { DonutSlice(it.total, it.color) },
                        centerTitle = if (isIncome) "本月收入" else "本月支出",
                        centerAmount = "¥ " + formatAmount(sums.sumOf { it.total })
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        legend.forEachIndexed { i, item ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(8.dp).clip(CircleShape)
                                        .background(item.color)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(item.name, fontSize = 12.sp, color = TextSecondary,
                                    modifier = Modifier.weight(1f))
                                Text(
                                    percents[i].toString() + "%",
                                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendCard(values: List<Float>) {
    AppCard {
        Column {
            SectionTitle("月度支出趋势")
            Spacer(Modifier.height(6.dp))
            LineChart(values = values, labels = emptyList())
            Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("1日", fontSize = 9.sp, color = TextSecondary)
                Text("月中", fontSize = 9.sp, color = TextSecondary)
                Text("月末", fontSize = 9.sp, color = TextSecondary)
            }
            if (values.isEmpty()) {
                Text("暂无数据", fontSize = 11.sp, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun MetricsCard(month: String, expense: Long, maxExpense: Long) {
    val days = runCatching {
        val ym = java.time.YearMonth.parse(month)
        if (month == nowMonth()) java.time.LocalDate.now().dayOfMonth else ym.lengthOfMonth()
    }.getOrDefault(30).coerceAtLeast(1)
    val avg = expense / days
    AppCard {
        Column {
            SectionTitle("本月指标")
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("日均支出", fontSize = 12.sp, color = TextSecondary)
                    Text("¥ " + formatAmount(avg), fontSize = 17.sp,
                        fontWeight = FontWeight.Bold, color = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("最大单笔", fontSize = 12.sp, color = TextSecondary)
                    Text(
                        if (maxExpense > 0) "¥ " + formatAmount(maxExpense) else "—",
                        fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(expense: Long, income: Long) {
    AppCard {
        Column {
            SectionTitle("本月收支")
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("本月支出", fontSize = 12.sp, color = TextSecondary)
                    Text("¥ " + formatAmount(expense), fontSize = 18.sp,
                        fontWeight = FontWeight.Bold, color = ExpenseColor)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("本月收入", fontSize = 12.sp, color = TextSecondary)
                    Text("¥ " + formatAmount(income), fontSize = 18.sp,
                        fontWeight = FontWeight.Bold, color = IncomeColor)
                }
            }
        }
    }
}
