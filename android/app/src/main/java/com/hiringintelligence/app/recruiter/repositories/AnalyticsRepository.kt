package com.hiringintelligence.app.recruiter.repositories

import com.hiringintelligence.app.core.models.JobAnalytics
import com.hiringintelligence.app.core.network.ApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnalyticsRepository @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun getJobAnalytics(): List<JobAnalytics> {
        return withContext(Dispatchers.IO) {
            apiService.getJobAnalytics()
        }
    }
}
