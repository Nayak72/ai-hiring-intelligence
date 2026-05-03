package com.hiringintelligence.app.recruiter.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hiringintelligence.app.core.common.UiState
import com.hiringintelligence.app.core.models.CreateJobRequest
import com.hiringintelligence.app.core.models.Job
import com.hiringintelligence.app.recruiter.repositories.JobRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CreateJobViewModel @Inject constructor(
    private val repository: JobRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<Job>>(UiState.Idle)
    val uiState: StateFlow<UiState<Job>> = _uiState.asStateFlow()

    private val _jobState = MutableStateFlow<UiState<Job>>(UiState.Idle)
    val jobState: StateFlow<UiState<Job>> = _jobState.asStateFlow()

    fun loadJob(jobId: String) {
        viewModelScope.launch {
            _jobState.value = UiState.Loading
            try {
                val job = repository.getJob(jobId)
                _jobState.value = UiState.Success(job)
            } catch (e: Exception) {
                _jobState.value = UiState.Error(e.message ?: "Failed to load job")
            }
        }
    }

    fun saveJob(jobId: String?, request: CreateJobRequest) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val result = if (jobId.isNullOrEmpty()) {
                    repository.createJob(request)
                } else {
                    repository.updateJob(jobId, request)
                }
                _uiState.value = UiState.Success(result)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to save job")
            }
        }
    }
}
