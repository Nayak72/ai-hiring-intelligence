package com.hiringintelligence.app.recruiter.repositories

import com.hiringintelligence.app.core.models.CreateJobRequest
import com.hiringintelligence.app.core.models.Job
import com.hiringintelligence.app.core.network.ApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JobRepository @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun getJobs(): List<Job> {
        return withContext(Dispatchers.IO) {
            apiService.getJobs()
        }
    }

    suspend fun getJob(jobId: String): Job {
        return withContext(Dispatchers.IO) {
            apiService.getJob(jobId)
        }
    }

    suspend fun createJob(request: CreateJobRequest): Job {
        return withContext(Dispatchers.IO) {
            apiService.createJob(request)
        }
    }

    suspend fun updateJob(jobId: String, request: CreateJobRequest): Job {
        return withContext(Dispatchers.IO) {
            apiService.updateJob(jobId, request)
        }
    }

    suspend fun deleteJob(jobId: String) {
        withContext(Dispatchers.IO) {
            apiService.deleteJob(jobId)
        }
    }
}
