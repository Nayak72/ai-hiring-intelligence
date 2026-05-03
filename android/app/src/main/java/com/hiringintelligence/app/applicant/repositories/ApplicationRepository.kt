package com.hiringintelligence.app.applicant.repositories

import com.hiringintelligence.app.core.models.ApplicationDetail
import com.hiringintelligence.app.core.models.ApplicationSummary
import com.hiringintelligence.app.core.models.JobApplication
import com.hiringintelligence.app.core.network.ApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ApplicationRepository @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun applyToJob(jobId: String): JobApplication {
        return withContext(Dispatchers.IO) {
            apiService.apply(jobId)
        }
    }

    suspend fun getMyApplicationForJob(jobId: String): ApplicationDetail {
        return withContext(Dispatchers.IO) {
            apiService.getMyApplication(jobId)
        }
    }

    suspend fun getMyApplications(): List<ApplicationSummary> {
        return withContext(Dispatchers.IO) {
            apiService.getMyApplications()
        }
    }
}
