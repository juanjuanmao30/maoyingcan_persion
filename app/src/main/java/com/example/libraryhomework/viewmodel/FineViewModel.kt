package com.example.libraryhomework.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.libraryhomework.di.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class FineRuleUiModel(val categoryId: Int, val dailyFine: Int)

sealed class FineUiState {
    object Loading : FineUiState()
    data class Ready(val rules: List<FineRuleUiModel>, val lastResult: String? = null) : FineUiState()
    data class Error(val message: String) : FineUiState()
}

class FineViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow<FineUiState>(FineUiState.Loading)
    val state: StateFlow<FineUiState> = _state

    private val repo get() = ServiceLocator.fineRepository

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            ServiceLocator.initialize(getApplication())
            val rules = repo.loadFineRules().map { FineRuleUiModel(it.categoryId, it.dailyFineAmount) }
            _state.value = FineUiState.Ready(rules)
        }
    }

    fun adjustFine(startCategoryId: Int, endCategoryId: Int, delta: Int) {
        viewModelScope.launch {
            ServiceLocator.initialize(getApplication())
            val result = repo.adjustFineRules(startCategoryId, endCategoryId, delta)
            if (result.isSuccess) {
                refresh()
            } else {
                _state.value = FineUiState.Error(result.exceptionOrNull()?.message ?: "调整失败")
            }
        }
    }

    fun calculateFine(categoryId: Int, overdueDays: Int) {
        viewModelScope.launch {
            ServiceLocator.initialize(getApplication())
            val total = repo.calculateTotalFine(categoryId, overdueDays)
            val daily = repo.queryFineAmount(categoryId)
            val formatted = formatAmount(total)
            val msg = "分类$categoryId：单日$daily 角，逾期$overdueDays 天，共 $formatted"
            val currentRules = (state.value as? FineUiState.Ready)?.rules ?: emptyList()
            _state.value = FineUiState.Ready(currentRules, msg)
        }
    }

    private fun formatAmount(amountInCents: Int): String {
        val yuan = amountInCents / 10.0
        return "${String.format("%.1f", yuan)} 元"
    }
}
