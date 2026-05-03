package com.hiringintelligence.app.recruiter.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hiringintelligence.app.core.common.UiState
import com.hiringintelligence.app.core.models.JobAnalytics
import com.hiringintelligence.app.recruiter.repositories.AnalyticsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val repository: AnalyticsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<List<JobAnalytics>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<JobAnalytics>>> = _uiState.asStateFlow()

    fun loadAnalytics() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val analytics = repository.getJobAnalytics()
                _uiState.value = UiState.Success(analytics)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to load analytics")
            }
        }
    }
}
