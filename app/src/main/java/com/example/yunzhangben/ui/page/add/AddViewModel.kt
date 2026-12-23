package com.example.yunzhangben.ui.page.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yunzhangben.data.model.Bill
import com.example.yunzhangben.data.model.Category
import com.example.yunzhangben.data.model.CategoryType
import com.example.yunzhangben.data.model.SyncState
import com.example.yunzhangben.data.repository.BillRepository
import com.example.yunzhangben.data.repository.CategoryRepository
import com.example.yunzhangben.ui.format.parseAmountToCents
import com.example.yunzhangben.ui.format.todayIso
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate

data class AddUiState(
    val type: Int = CategoryType.EXPENSE,
    val amount: String = "",
    val categoryId: Long? = null,
    val date: String = todayIso(),
    val note: String = "",
    val categories: List<Category> = emptyList(),
    val editingId: Long? = null,
    val saving: Boolean = false,
    val error: String? = null
) {
    fun visibleCategories(): List<Category> = categories.filter { it.type == type }
}

sealed interface AddEvent {
    data object Saved : AddEvent
}

class AddViewModel(
    private val billRepository: BillRepository,
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AddUiState())
    val state: StateFlow<AddUiState> = _state.asStateFlow()

    private val _events = Channel<AddEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var editingBill: Bill? = null

    init {
        viewModelScope.launch {
            categoryRepository.observeAll().collect { cats ->
                _state.update { s ->
                    val visible = cats.filter { it.type == s.type }
                    val cid = s.categoryId?.takeIf { id -> visible.any { it.id == id } }
                        ?: visible.firstOrNull()?.id
                    s.copy(categories = cats, categoryId = cid)
                }
            }
        }
    }

    fun loadForEdit(billId: Long) {
        if (editingBill != null) return
        viewModelScope.launch {
            val bill = billRepository.getById(billId) ?: return@launch
            val category = categoryRepository.getById(bill.categoryId)
            editingBill = bill
            _state.update { s ->
                s.copy(
                    editingId = bill.id,
                    type = category?.type ?: CategoryType.EXPENSE,
                    amount = BigDecimal.valueOf(bill.amount, 2).stripTrailingZeros().toPlainString(),
                    categoryId = bill.categoryId,
                    date = bill.date,
                    note = bill.note,
                    error = null
                )
            }
        }
    }

    fun setType(type: Int) {
        _state.update { s ->
            val visible = s.categories.filter { it.type == type }
            s.copy(type = type, categoryId = visible.firstOrNull()?.id)
        }
    }

    fun selectCategory(id: Long) = _state.update { it.copy(categoryId = id, error = null) }

    fun onNoteChange(value: String) = _state.update { it.copy(note = value) }

    fun pressKey(key: String) {
        _state.update { s ->
            val cur = s.amount
            val next = when {
                key == "DEL" -> cur.dropLast(1)
                key == "." -> if (cur.contains('.')) cur else if (cur.isEmpty()) "0." else cur + "."
                else -> {
                    val dot = cur.indexOf('.')
                    when {
                        dot >= 0 && cur.length - dot > 2 -> cur
                        cur == "0" -> key
                        cur.length >= 8 -> cur
                        else -> cur + key
                    }
                }
            }
            s.copy(amount = next, error = null)
        }
    }

    fun shiftDate(days: Long) {
        _state.update {
            it.copy(date = LocalDate.parse(it.date).plusDays(days).toString())
        }
    }

    fun save() {
        val s = _state.value
        val cents = parseAmountToCents(s.amount)
        if (cents == null || cents <= 0) {
            _state.update { it.copy(error = "请输入有效金额") }
            return
        }
        val categoryId = s.categoryId
        if (categoryId == null) {
            _state.update { it.copy(error = "请选择分类") }
            return
        }
        _state.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            runCatching {
                val editing = editingBill
                if (editing != null) {
                    billRepository.update(
                        editing.copy(
                            amount = cents,
                            categoryId = categoryId,
                            date = s.date,
                            note = s.note.trim(),
                            updateTime = System.currentTimeMillis(),
                            syncState = SyncState.PENDING,
                            deleted = false
                        )
                    )
                } else {
                    billRepository.add(
                        Bill(
                            amount = cents,
                            categoryId = categoryId,
                            date = s.date,
                            note = s.note.trim(),
                            syncState = SyncState.PENDING
                        )
                    )
                }
            }.onSuccess {
                _events.send(AddEvent.Saved)
            }.onFailure { e ->
                _state.update { it.copy(saving = false, error = e.message ?: "保存失败") }
            }
        }
    }

    companion object {
        fun factory(
            billRepository: BillRepository,
            categoryRepository: CategoryRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { AddViewModel(billRepository, categoryRepository) }
        }
    }
}
