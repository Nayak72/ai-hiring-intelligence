package com.hiringintelligence.app.recruiter.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hiringintelligence.app.core.common.UiState
import com.hiringintelligence.app.core.datastore.UserPreferences
import com.hiringintelligence.app.core.models.Job
import com.hiringintelligence.app.recruiter.repositories.JobRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class JobListViewModel @Inject constructor(
    private val repository: JobRepository,
    private val userPreferences: UserPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<List<Job>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<Job>>> = _uiState.asStateFlow()

    fun loadJobs() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                // Fetch all jobs, but filter for current recruiter
                val allJobs = repository.getJobs()
                val currentUserId = userPreferences.getUserId()
                val myJobs = allJobs.filter { it.recruiterId == currentUserId }
                _uiState.value = UiState.Success(myJobs)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to load jobs")
            }
        }
    }
}
