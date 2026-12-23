package com.example.yunzhangben.ui.page.bills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.yunzhangben.data.model.Bill
import com.example.yunzhangben.data.model.BillRow
import com.example.yunzhangben.data.model.SyncState
import com.example.yunzhangben.data.model.Category
import com.example.yunzhangben.data.repository.BillRepository
import com.example.yunzhangben.data.repository.CategoryRepository
import com.example.yunzhangben.data.sync.SyncEngine
import com.example.yunzhangben.ui.format.formatSignedMoney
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

data class UndoItem(val bill: Bill, val text: String)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class BillsViewModel(
    private val billRepository: BillRepository,
    categoryRepository: CategoryRepository,
    private val syncEngine: SyncEngine
) : ViewModel() {

    val month = MutableStateFlow(nowMonth())
    val categoryId = MutableStateFlow<Long?>(null)
    private val keywordInput = MutableStateFlow("")
    val keyword: StateFlow<String> = keywordInput

    private val _undoTarget = MutableStateFlow<UndoItem?>(null)
    val undoTarget: StateFlow<UndoItem?> = _undoTarget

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

    fun delete(row: BillRow) {
        viewModelScope.launch {
            billRepository.softDelete(row.bill.id)
            _undoTarget.value = UndoItem(
                bill = row.bill.copy(deleted = true, syncState = SyncState.PENDING),
                text = row.categoryName + " " + formatSignedMoney(row.bill.amount, row.categoryType == 1)
            )
            runCatching { syncEngine.syncAll() }
        }
    }

    fun undoDelete() {
        val item = _undoTarget.value ?: return
        viewModelScope.launch {
            // 删除时的同步可能正在进行（或已把账单硬删），在同步锁内按 opId 恢复/重建
            syncEngine.withLock {
                val existing = billRepository.getByOpId(item.bill.opId)
                if (existing != null) {
                    billRepository.restoreDeleted(existing.id)
                } else {
                    billRepository.add(
                        item.bill.copy(
                            id = 0,
                            deleted = false,
                            syncState = SyncState.PENDING,
                            updateTime = System.currentTimeMillis()
                        )
                    )
                }
            }
            _undoTarget.value = null
            runCatching { syncEngine.syncAll() }
        }
    }

    fun clearUndo() { _undoTarget.value = null }

    fun selectMonth(value: String) { month.value = value }
    fun selectCategory(value: Long?) { categoryId.value = value }
    fun setKeyword(value: String) { keywordInput.value = value }

    companion object {
        fun factory(
            billRepository: BillRepository,
            categoryRepository: CategoryRepository,
            syncEngine: SyncEngine
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { BillsViewModel(billRepository, categoryRepository, syncEngine) }
        }
    }
}
