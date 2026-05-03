package com.hiringintelligence.app.applicant.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hiringintelligence.app.core.common.UiState
import com.hiringintelligence.app.core.models.Resume
import com.hiringintelligence.app.applicant.repositories.ResumeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class MyResumeViewModel @Inject constructor(
    private val repository: ResumeRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<Resume?>>(UiState.Loading)
    val uiState: StateFlow<UiState<Resume?>> = _uiState.asStateFlow()

    private val _uploadState = MutableStateFlow<UiState<Resume>>(UiState.Idle)
    val uploadState: StateFlow<UiState<Resume>> = _uploadState.asStateFlow()

    fun loadResume() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val resume = repository.getMyResume()
                _uiState.value = UiState.Success(resume)
            } catch (e: Exception) {
                // 404 means no resume yet, which is not necessarily an error state for the UI
                if (e.message?.contains("404") == true || e.message?.contains("No resume found") == true) {
                    _uiState.value = UiState.Success(null)
                } else {
                    _uiState.value = UiState.Error(e.message ?: "Failed to load resume")
                }
            }
        }
    }

    fun uploadResume(file: File) {
        viewModelScope.launch {
            _uploadState.value = UiState.Loading
            try {
                val resume = repository.uploadResume(file)
                _uploadState.value = UiState.Success(resume)
                // Refresh the resume display
                _uiState.value = UiState.Success(resume)
            } catch (e: Exception) {
                _uploadState.value = UiState.Error(e.message ?: "Upload failed")
            }
        }
    }
    
    fun resetUploadState() {
        _uploadState.value = UiState.Idle
    }
}
