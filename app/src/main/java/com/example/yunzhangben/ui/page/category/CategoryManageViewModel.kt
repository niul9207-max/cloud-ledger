package com.example.yunzhangben.ui.page.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.yunzhangben.data.model.Category
import com.example.yunzhangben.data.repository.CategoryRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CategoryManageViewModel(private val repository: CategoryRepository) : ViewModel() {

    val categories: StateFlow<List<Category>> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun add(name: String, icon: String, type: Int) {
        viewModelScope.launch {
            repository.add(name, icon, type)
                .onSuccess { _messages.send("已新增分类") }
                .onFailure { _messages.send(it.message ?: "新增失败") }
        }
    }

    fun update(category: Category) {
        viewModelScope.launch {
            repository.update(category)
                .onSuccess { _messages.send("已保存") }
                .onFailure { _messages.send(it.message ?: "保存失败") }
        }
    }

    fun delete(category: Category) {
        viewModelScope.launch {
            repository.delete(category)
                .onSuccess { _messages.send("已删除分类") }
                .onFailure { _messages.send(it.message ?: "删除失败") }
        }
    }

    companion object {
        fun factory(repository: CategoryRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { CategoryManageViewModel(repository) }
        }
    }
}
