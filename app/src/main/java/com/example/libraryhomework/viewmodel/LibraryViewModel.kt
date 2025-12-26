package com.example.libraryhomework.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.libraryhomework.di.ServiceLocator
import com.example.libraryhomework.model.LibraryError
import com.example.libraryhomework.session.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class CategoryUiModel(val categoryId: Int, val name: String, val stock: Int)

sealed class LibraryUiState {
    object Loading : LibraryUiState()
    data class Ready(val categories: List<CategoryUiModel>) : LibraryUiState()
    data class Error(val message: String) : LibraryUiState()
}

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow<LibraryUiState>(LibraryUiState.Loading)
    val state: StateFlow<LibraryUiState> = _state

    private val repo get() = ServiceLocator.libraryRepository
    private val permissionRepo get() = ServiceLocator.permissionRepository

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            ServiceLocator.initialize(getApplication())
            _state.value = LibraryUiState.Loading
            val books = repo.loadCategories()
            val categories = books.map {
                val stock = repo.queryCategoryStock(it.categoryId)
                CategoryUiModel(it.categoryId, it.name, stock)
            }
            _state.value = LibraryUiState.Ready(categories)
        }
    }

    fun borrowBook(categoryId: Int) {
        viewModelScope.launch {
            val studentId = SessionManager.currentStudentId
            if (studentId == null) {
                _state.value = LibraryUiState.Error("请先登录")
                return@launch
            }
            ServiceLocator.initialize(getApplication())
            val hasPermission = permissionRepo.checkBorrowPermission(studentId)
            if (!hasPermission) {
                _state.value = LibraryUiState.Error("存在逾期记录，无借阅权限")
                return@launch
            }
            val result = repo.borrowBook(categoryId)
            if (result.isSuccess) {
                val newStock = result.getOrNull() ?: return@launch
                val current = (_state.value as? LibraryUiState.Ready)?.categories
                if (current == null) {
                    refresh()
                    return@launch
                }
                val updated = current.map {
                    if (it.categoryId == categoryId) it.copy(stock = newStock) else it
                }
                _state.value = LibraryUiState.Ready(updated)
            } else {
                val exception = result.exceptionOrNull()
                val msg = when (exception) {
                    is LibraryError.InsufficientStock -> "库存不足"
                    else -> exception?.message ?: "借书失败"
                }
                _state.value = LibraryUiState.Error(msg)
            }
        }
    }

    fun returnBook(categoryId: Int) {
        viewModelScope.launch {
            ServiceLocator.initialize(getApplication())
            val result = repo.returnBook(categoryId)
            if (result.isSuccess) {
                val newStock = result.getOrNull() ?: return@launch
                val current = (_state.value as? LibraryUiState.Ready)?.categories
                if (current == null) {
                    refresh()
                    return@launch
                }
                val updated = current.map {
                    if (it.categoryId == categoryId) it.copy(stock = newStock) else it
                }
                _state.value = LibraryUiState.Ready(updated)
            } else {
                refresh()
            }
        }
    }
}
