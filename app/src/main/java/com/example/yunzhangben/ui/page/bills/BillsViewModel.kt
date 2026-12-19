package com.example.yunzhangben.ui.page.bills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.yunzhangben.data.model.BillRow
import com.example.yunzhangben.data.model.Category
import com.example.yunzhangben.data.repository.BillRepository
import com.example.yunzhangben.data.repository.CategoryRepository
import com.example.yunzhangben.ui.format.nowMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class BillsViewModel(
    private val billRepository: BillRepository,
    categoryRepository: CategoryRepository,
    private val syncEngine: com.example.yunzhangben.data.sync.SyncEngine
) : ViewModel() {

    val month = MutableStateFlow(nowMonth())
    val categoryId = MutableStateFlow<Long?>(null)
    private val keywordInput = MutableStateFlow("")
    val keyword: StateFlow<String> = keywordInput

    val months: List<String> = run {
        val now = YearMonth.now()
        (0..3).map { now.minusMonths(it.toLong()).toString() }
    }

    val categories: StateFlow<List<Category>> = categoryRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pending: StateFlow<Int> = billRepository.pendingCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val bills: StateFlow<PagingData<BillRow>> =
        combine(month, categoryId, keywordInput.debounce(250)) { m, c, k -> Triple(m, c, k) }
            .flatMapLatest { (m, c, k) ->
                billRepository.paging(m, c, k.ifBlank { null })
            }
            .cachedIn(viewModelScope)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PagingData.empty())

    fun delete(id: Long) {
        viewModelScope.launch {
            billRepository.softDelete(id)
            runCatching { syncEngine.syncAll() }
        }
    }

    fun selectMonth(value: String) { month.value = value }
    fun selectCategory(value: Long?) { categoryId.value = value }
    fun setKeyword(value: String) { keywordInput.value = value }

    companion object {
        fun factory(
            billRepository: BillRepository,
            categoryRepository: CategoryRepository,
            syncEngine: com.example.yunzhangben.data.sync.SyncEngine
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { BillsViewModel(billRepository, categoryRepository, syncEngine) }
        }
    }
}
