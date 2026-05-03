package com.hiringintelligence.app.recruiter.repositories

import com.hiringintelligence.app.core.models.*
import com.hiringintelligence.app.core.network.ApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CandidateRepository @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun getCandidates(jobId: String): List<CandidateDetail> {
        return withContext(Dispatchers.IO) {
            apiService.getCandidates(jobId)
        }
    }

    suspend fun triggerScreening(jobId: String): ScreeningStarted {
        return withContext(Dispatchers.IO) {
            apiService.triggerScreening(jobId)
        }
    }

    suspend fun updateStatus(jobId: String, appId: String, status: String): JobApplication {
        return withContext(Dispatchers.IO) {
            apiService.updateCandidateStatus(jobId, appId, StatusUpdateRequest(status))
        }
    }
}
