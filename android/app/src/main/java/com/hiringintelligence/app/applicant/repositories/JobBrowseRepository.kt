package com.hiringintelligence.app.applicant.repositories

import com.hiringintelligence.app.core.models.Job
import com.hiringintelligence.app.core.network.ApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JobBrowseRepository @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun getPublicJobs(): List<Job> {
        return withContext(Dispatchers.IO) {
            apiService.getJobs()
        }
    }

    suspend fun getJobDetails(jobId: String): Job {
        return withContext(Dispatchers.IO) {
            apiService.getJob(jobId)
        }
    }
}
