package com.hiringintelligence.app.shared.viewmodels

import androidx.lifecycle.ViewModel
import com.hiringintelligence.app.core.datastore.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * ViewModel for Profile screen that exposes user data from DataStore.
 */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    userPreferences: UserPreferences
) : ViewModel() {
    val userNameFlow: Flow<String?> = userPreferences.userNameFlow
    val userEmailFlow: Flow<String?> = userPreferences.userEmailFlow
    val roleFlow: Flow<String?> = userPreferences.roleFlow
}
