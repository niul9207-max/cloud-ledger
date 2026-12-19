package com.example.yunzhangben.ui.page.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yunzhangben.data.model.BillRow
import com.example.yunzhangben.data.model.DailySum
import com.example.yunzhangben.data.model.MonthSummary
import com.example.yunzhangben.data.repository.BillRepository
import com.example.yunzhangben.data.repository.BudgetRepository
import com.example.yunzhangben.ui.format.nowMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val billRepository: BillRepository,
    private val budgetRepository: BudgetRepository
) : ViewModel() {

    val month = MutableStateFlow(nowMonth())

    val summary: StateFlow<MonthSummary> = month
        .flatMapLatest { billRepository.monthSummary(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MonthSummary(0, 0))

    val recent: StateFlow<List<BillRow>> = month
        .flatMapLatest { billRepository.recent(it, 5) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val daily: StateFlow<List<DailySum>> = month
        .flatMapLatest { billRepository.dailyExpense(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgetAmount: StateFlow<Long> = month
        .flatMapLatest { budgetRepository.observe(it) }
        .map { it?.totalAmount ?: 0L }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val pending: StateFlow<Int> = billRepository.pendingCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun saveBudget(cents: Long) {
        viewModelScope.launch {
            budgetRepository.save(
                com.example.yunzhangben.data.model.Budget(month = month.value, totalAmount = cents)
            )
        }
    }

    companion object {
        fun factory(
            billRepository: BillRepository,
            budgetRepository: BudgetRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { HomeViewModel(billRepository, budgetRepository) }
        }
    }
}
