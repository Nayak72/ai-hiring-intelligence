package com.hiringintelligence.app.recruiter.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hiringintelligence.app.core.common.UiState
import com.hiringintelligence.app.core.models.CandidateDetail
import com.hiringintelligence.app.core.models.Job
import com.hiringintelligence.app.recruiter.repositories.CandidateRepository
import com.hiringintelligence.app.recruiter.repositories.JobRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class JobDetailViewModel @Inject constructor(
    private val jobRepository: JobRepository,
    private val candidateRepository: CandidateRepository
) : ViewModel() {

    private val _jobState = MutableStateFlow<UiState<Job>>(UiState.Loading)
    val jobState: StateFlow<UiState<Job>> = _jobState.asStateFlow()

    private val _candidatesState = MutableStateFlow<UiState<List<CandidateDetail>>>(UiState.Loading)
    val candidatesState: StateFlow<UiState<List<CandidateDetail>>> = _candidatesState.asStateFlow()
    
    private val _screeningState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val screeningState: StateFlow<UiState<String>> = _screeningState.asStateFlow()

    fun loadData(jobId: String) {
        loadJob(jobId)
        loadCandidates(jobId)
    }

    private fun loadJob(jobId: String) {
        viewModelScope.launch {
            _jobState.value = UiState.Loading
            try {
                val job = jobRepository.getJob(jobId)
                _jobState.value = UiState.Success(job)
            } catch (e: Exception) {
                _jobState.value = UiState.Error(e.message ?: "Failed to load job")
            }
        }
    }

    private fun loadCandidates(jobId: String) {
        viewModelScope.launch {
            _candidatesState.value = UiState.Loading
            try {
                val candidates = candidateRepository.getCandidates(jobId)
                _candidatesState.value = UiState.Success(candidates)
            } catch (e: Exception) {
                _candidatesState.value = UiState.Error(e.message ?: "Failed to load candidates")
            }
        }
    }
    
    fun triggerScreening(jobId: String) {
        viewModelScope.launch {
            _screeningState.value = UiState.Loading
            try {
                val response = candidateRepository.triggerScreening(jobId)
                _screeningState.value = UiState.Success(response.message)
                // Refresh candidates after starting screening
                // (Note: in a real app, we might poll or use websockets to know when it's done)
                loadCandidates(jobId)
            } catch (e: Exception) {
                _screeningState.value = UiState.Error(e.message ?: "Failed to trigger screening")
            }
        }
    }
    
    fun resetScreeningState() {
        _screeningState.value = UiState.Idle
    }
}
