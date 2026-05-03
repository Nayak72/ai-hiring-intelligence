package com.hiringintelligence.app.core.common

/**
 * Sealed class representing the state of a UI operation.
 * Used by all ViewModels to communicate loading/success/error states.
 */
sealed class UiState<out T> {
    object Idle : UiState<Nothing>()
    object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(val message: String) : UiState<Nothing>()
}
