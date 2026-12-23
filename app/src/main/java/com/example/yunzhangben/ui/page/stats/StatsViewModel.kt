package com.example.yunzhangben.ui.page.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yunzhangben.data.model.CategorySum
import com.example.yunzhangben.data.model.DailySum
import com.example.yunzhangben.data.model.MonthSummary
import com.example.yunzhangben.data.repository.BillRepository
import com.example.yunzhangben.ui.format.nowMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModel(private val billRepository: BillRepository) : ViewModel() {

    val month = MutableStateFlow(nowMonth())
    val chartType = MutableStateFlow(0)

    val months: List<String> = run {
        val now = YearMonth.now()
        (0..3).map { now.minusMonths(it.toLong()).toString() }
    }

    val sums: StateFlow<List<CategorySum>> = combine(month, chartType) { m, t -> m to t }
        .flatMapLatest { (m, t) -> billRepository.categorySums(m, t) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val maxExpense: StateFlow<Long> = month
        .flatMapLatest { billRepository.maxExpense(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val daily: StateFlow<List<DailySum>> = month
        .flatMapLatest { billRepository.dailyExpense(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val summary: StateFlow<MonthSummary> = month
        .flatMapLatest { billRepository.monthSummary(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MonthSummary(0, 0))

    fun selectMonth(value: String) { month.value = value }
    fun selectType(value: Int) { chartType.value = value }

    companion object {
        fun factory(billRepository: BillRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { StatsViewModel(billRepository) }
        }
    }
}
