package com.hiringintelligence.app.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hiringintelligence.app.core.common.UiState
import com.hiringintelligence.app.core.models.LoginRequest
import com.hiringintelligence.app.core.models.RegisterRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val uiState: StateFlow<UiState<String>> = _uiState.asStateFlow()

    fun login(request: LoginRequest) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val role = repository.login(request)
                _uiState.value = UiState.Success(role)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Login failed")
            }
        }
    }

    fun register(request: RegisterRequest) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val role = repository.register(request)
                _uiState.value = UiState.Success(role)
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "Registration failed")
            }
        }
    }
    
    fun resetState() {
        _uiState.value = UiState.Idle
    }
}
