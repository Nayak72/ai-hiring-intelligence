package com.hiringintelligence.app.applicant.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hiringintelligence.app.core.common.UiState
import com.hiringintelligence.app.core.models.ApplicationDetail
import com.hiringintelligence.app.core.models.Job
import com.hiringintelligence.app.applicant.repositories.ApplicationRepository
import com.hiringintelligence.app.applicant.repositories.JobBrowseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class JobApplyViewModel @Inject constructor(
    private val jobRepository: JobBrowseRepository,
    private val applicationRepository: ApplicationRepository
) : ViewModel() {

    private val _jobState = MutableStateFlow<UiState<Job>>(UiState.Loading)
    val jobState: StateFlow<UiState<Job>> = _jobState.asStateFlow()

    private val _applicationState = MutableStateFlow<UiState<ApplicationDetail?>>(UiState.Loading)
    val applicationState: StateFlow<UiState<ApplicationDetail?>> = _applicationState.asStateFlow()
    
    private val _applyActionState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val applyActionState: StateFlow<UiState<String>> = _applyActionState.asStateFlow()

    fun loadData(jobId: String) {
        loadJob(jobId)
        checkApplicationStatus(jobId)
    }

    private fun loadJob(jobId: String) {
        viewModelScope.launch {
            _jobState.value = UiState.Loading
            try {
                val job = jobRepository.getJobDetails(jobId)
                _jobState.value = UiState.Success(job)
            } catch (e: Exception) {
                _jobState.value = UiState.Error(e.message ?: "Failed to load job")
            }
        }
    }

    private fun checkApplicationStatus(jobId: String) {
        viewModelScope.launch {
            _applicationState.value = UiState.Loading
            try {
                val application = applicationRepository.getMyApplicationForJob(jobId)
                _applicationState.value = UiState.Success(application)
            } catch (e: Exception) {
                // 404 means not applied, which is a success state for UI
                if (e.message?.contains("404") == true || e.message?.contains("No application found") == true) {
                    _applicationState.value = UiState.Success(null)
                } else {
                    _applicationState.value = UiState.Error(e.message ?: "Failed to check status")
                }
            }
        }
    }
    
    fun applyToJob(jobId: String) {
        viewModelScope.launch {
            _applyActionState.value = UiState.Loading
            try {
                applicationRepository.applyToJob(jobId)
                _applyActionState.value = UiState.Success("Successfully applied!")
                // Refresh application status
                checkApplicationStatus(jobId)
            } catch (e: Exception) {
                _applyActionState.value = UiState.Error(e.message ?: "Failed to apply")
            }
        }
    }
    
    fun resetApplyState() {
        _applyActionState.value = UiState.Idle
    }
}
