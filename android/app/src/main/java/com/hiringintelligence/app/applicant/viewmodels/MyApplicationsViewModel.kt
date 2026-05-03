package com.hiringintelligence.app.applicant.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hiringintelligence.app.core.common.UiState
import com.hiringintelligence.app.core.models.ApplicationSummary
import com.hiringintelligence.app.applicant.repositories.ApplicationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MyApplicationsViewModel @Inject constructor(
    private val repository: ApplicationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<List<ApplicationSummary>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<ApplicationSummary>>> = _uiState.asStateFlow()

    fun loadApplications() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val applications = repository.getMyApplications()
                _uiState.value = UiState.Success(applications)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to load applications")
            }
        }
    }
}
