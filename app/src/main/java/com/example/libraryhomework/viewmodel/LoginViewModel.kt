package com.example.libraryhomework.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.libraryhomework.data.local.CredentialsStore
import com.example.libraryhomework.data.model.Student
import com.example.libraryhomework.di.ServiceLocator
import com.example.libraryhomework.session.SessionManager
import com.example.libraryhomework.util.PasswordHasher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class LoginUiState {
    object Idle : LoginUiState()
    object Loading : LoginUiState()
    data class Success(val studentId: Int) : LoginUiState()
    data class Error(val message: String) : LoginUiState()
}

class LoginViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow<LoginUiState>(LoginUiState.Idle)
    val state: StateFlow<LoginUiState> = _state

    fun login(studentIdText: String, password: String, remember: Boolean, autoLogin: Boolean) {
        val studentId = studentIdText.toIntOrNull()
        if (studentId == null) {
            _state.value = LoginUiState.Error("学号格式不正确")
            return
        }
        viewModelScope.launch {
            _state.value = LoginUiState.Loading
            ServiceLocator.initialize(getApplication())
            val db = ServiceLocator.database
            val student = withContext(Dispatchers.IO) { db.studentDao().getStudentById(studentId) }
            val hashed = PasswordHasher.hash(password)
            if (student == null || student.passwordHash != hashed) {
                _state.value = LoginUiState.Error("学号或密码错误")
                return@launch
            }
            SessionManager.currentStudentId = studentId
            SessionManager.rememberCredentials = remember
            SessionManager.autoLoginEnabled = autoLogin
            if (remember) {
                CredentialsStore.save(getApplication(), studentId, password, autoLogin)
            } else {
                CredentialsStore.clear(getApplication())
            }
            _state.value = LoginUiState.Success(studentId)
        }
    }

    fun register(studentIdText: String, name: String, password: String, confirmPassword: String) {
        val studentId = studentIdText.toIntOrNull()
        if (studentId == null) {
            _state.value = LoginUiState.Error("学号格式不正确")
            return
        }
        if (name.isBlank()) {
            _state.value = LoginUiState.Error("姓名不能为空")
            return
        }
        if (password.isBlank()) {
            _state.value = LoginUiState.Error("密码不能为空")
            return
        }
        if (password != confirmPassword) {
            _state.value = LoginUiState.Error("两次输入的密码不一致")
            return
        }
        viewModelScope.launch {
            _state.value = LoginUiState.Loading
            ServiceLocator.initialize(getApplication())
            val db = ServiceLocator.database
            val existing = withContext(Dispatchers.IO) { db.studentDao().getStudentById(studentId) }
            if (existing != null) {
                _state.value = LoginUiState.Error("该学号已存在")
                return@launch
            }
            val hashed = PasswordHasher.hash(password)
            withContext(Dispatchers.IO) {
                db.studentDao().insertStudent(
                    Student(
                        id = studentId,
                        name = name,
                        passwordHash = hashed,
                        hasOverdue = false
                    )
                )
            }
            ServiceLocator.rebuildUnionFind()
            SessionManager.currentStudentId = studentId
            SessionManager.rememberCredentials = false
            SessionManager.autoLoginEnabled = false
            _state.value = LoginUiState.Success(studentId)
        }
    }

    fun tryAutoLogin() {
        viewModelScope.launch {
            ServiceLocator.initialize(getApplication())
            val saved = CredentialsStore.load(getApplication())
            if (saved != null && saved.autoLogin) {
                val student = withContext(Dispatchers.IO) {
                    ServiceLocator.database.studentDao().getStudentById(saved.studentId)
                }
                if (student != null && student.passwordHash == saved.passwordHash) {
                    SessionManager.currentStudentId = saved.studentId
                    SessionManager.autoLoginEnabled = true
                    _state.value = LoginUiState.Success(saved.studentId)
                    return@launch
                }
            }
            _state.value = LoginUiState.Idle
        }
    }
}
