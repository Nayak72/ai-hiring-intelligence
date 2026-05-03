package com.hiringintelligence.app.core.network

import com.hiringintelligence.app.core.models.*
import okhttp3.MultipartBody
import retrofit2.http.*

/**
 * Single Retrofit interface for all API endpoints.
 */
interface ApiService {

    // ─── Auth ─────────────────────────────────────────────
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @GET("auth/me")
    suspend fun getMe(): User

    // ─── Jobs ─────────────────────────────────────────────
    @POST("jobs")
    suspend fun createJob(@Body body: CreateJobRequest): Job

    @GET("jobs")
    suspend fun getJobs(): List<Job>

    @GET("jobs/{id}")
    suspend fun getJob(@Path("id") id: String): Job

    @PUT("jobs/{id}")
    suspend fun updateJob(@Path("id") id: String, @Body body: CreateJobRequest): Job

    @DELETE("jobs/{id}")
    suspend fun deleteJob(@Path("id") id: String)

    // ─── Resumes ──────────────────────────────────────────
    @Multipart
    @POST("resumes")
    suspend fun uploadResume(@Part file: MultipartBody.Part): Resume

    @GET("resumes/me")
    suspend fun getMyResume(): Resume

    // ─── Applications ─────────────────────────────────────
    @POST("jobs/{jobId}/apply")
    suspend fun apply(@Path("jobId") jobId: String): JobApplication

    @GET("jobs/{jobId}/my-application")
    suspend fun getMyApplication(@Path("jobId") jobId: String): ApplicationDetail

    @GET("applications/me")
    suspend fun getMyApplications(): List<ApplicationSummary>

    // ─── Screening (Recruiter) ────────────────────────────
    @POST("jobs/{jobId}/screen")
    suspend fun triggerScreening(@Path("jobId") jobId: String): ScreeningStarted

    @GET("jobs/{jobId}/candidates")
    suspend fun getCandidates(@Path("jobId") jobId: String): List<CandidateDetail>

    @PATCH("jobs/{jobId}/candidates/{appId}/status")
    suspend fun updateCandidateStatus(
        @Path("jobId") jobId: String,
        @Path("appId") appId: String,
        @Body body: StatusUpdateRequest
    ): JobApplication

    // ─── Analytics ────────────────────────────────────────
    @GET("analytics/jobs")
    suspend fun getJobAnalytics(): List<JobAnalytics>
}
