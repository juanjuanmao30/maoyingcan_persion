package com.example.libraryhomework.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.libraryhomework.di.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed class PermissionUiState {
    object Loading : PermissionUiState()
    data class Ready(val students: List<StudentUiModel>, val message: String? = null) : PermissionUiState()
    data class Error(val message: String) : PermissionUiState()
}

data class StudentUiModel(val id: Int, val name: String, val hasOverdue: Boolean)

class PermissionViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow<PermissionUiState>(PermissionUiState.Loading)
    val state: StateFlow<PermissionUiState> = _state

    private val repo get() = ServiceLocator.permissionRepository

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            ServiceLocator.initialize(getApplication())
            val students = repo.loadStudents().map { StudentUiModel(it.id, it.name, it.hasOverdue) }
            _state.value = PermissionUiState.Ready(students)
        }
    }

    fun markOverdue(studentId: Int) {
        viewModelScope.launch {
            ServiceLocator.initialize(getApplication())
            val result = repo.markStudentOverdue(studentId)
            if (result.isSuccess) {
                refresh()
            } else {
                _state.value = PermissionUiState.Error("标记失败")
            }
        }
    }

    fun checkPermission(studentId: Int) {
        viewModelScope.launch {
            ServiceLocator.initialize(getApplication())
            val allowed = repo.checkBorrowPermission(studentId)
            val message = if (allowed) "无逾期记录，可借阅" else "存在逾期记录"
            val current = (_state.value as? PermissionUiState.Ready)?.students ?: emptyList()
            _state.value = PermissionUiState.Ready(current, message)
        }
    }
}
