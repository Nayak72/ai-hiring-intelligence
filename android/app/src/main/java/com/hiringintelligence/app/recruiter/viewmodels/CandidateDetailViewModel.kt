package com.hiringintelligence.app.recruiter.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hiringintelligence.app.core.common.UiState
import com.hiringintelligence.app.core.models.CandidateDetail
import com.hiringintelligence.app.recruiter.repositories.CandidateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CandidateDetailViewModel @Inject constructor(
    private val repository: CandidateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<CandidateDetail>>(UiState.Loading)
    val uiState: StateFlow<UiState<CandidateDetail>> = _uiState.asStateFlow()
    
    private val _actionState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val actionState: StateFlow<UiState<String>> = _actionState.asStateFlow()

    fun loadCandidate(jobId: String, applicationId: String) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                // The API returns all candidates, so we fetch and filter
                // In a production app, we'd have a specific GET /candidates/{appId} endpoint
                val candidates = repository.getCandidates(jobId)
                val candidate = candidates.find { it.applicationId == applicationId }
                
                if (candidate != null) {
                    _uiState.value = UiState.Success(candidate)
                } else {
                    _uiState.value = UiState.Error("Candidate not found")
                }
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to load candidate")
            }
        }
    }

    fun updateStatus(jobId: String, applicationId: String, newStatus: String) {
        viewModelScope.launch {
            _actionState.value = UiState.Loading
            try {
                repository.updateStatus(jobId, applicationId, newStatus)
                _actionState.value = UiState.Success("Status updated to $newStatus")
                
                // Refresh data
                val currentState = _uiState.value
                if (currentState is UiState.Success) {
                    val updatedCandidate = currentState.data.copy(status = newStatus)
                    _uiState.value = UiState.Success(updatedCandidate)
                }
            } catch (e: Exception) {
                _actionState.value = UiState.Error(e.message ?: "Failed to update status")
            }
        }
    }
    
    fun resetActionState() {
        _actionState.value = UiState.Idle
    }
}
