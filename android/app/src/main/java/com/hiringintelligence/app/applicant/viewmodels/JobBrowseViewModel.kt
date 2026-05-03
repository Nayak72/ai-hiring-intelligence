package com.hiringintelligence.app.applicant.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hiringintelligence.app.core.common.UiState
import com.hiringintelligence.app.core.models.Job
import com.hiringintelligence.app.applicant.repositories.JobBrowseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class JobBrowseViewModel @Inject constructor(
    private val repository: JobBrowseRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<List<Job>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<Job>>> = _uiState.asStateFlow()
    
    private var allJobs = listOf<Job>()

    fun loadJobs() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                allJobs = repository.getPublicJobs()
                _uiState.value = UiState.Success(allJobs)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Failed to load jobs")
            }
        }
    }
    
    fun searchJobs(query: String) {
        if (allJobs.isEmpty()) return
        
        if (query.isBlank()) {
            _uiState.value = UiState.Success(allJobs)
            return
        }
        
        val lowercaseQuery = query.lowercase()
        val filtered = allJobs.filter { 
            it.title.lowercase().contains(lowercaseQuery) || 
            it.requiredSkills.any { skill -> skill.lowercase().contains(lowercaseQuery) }
        }
        _uiState.value = UiState.Success(filtered)
    }
}
