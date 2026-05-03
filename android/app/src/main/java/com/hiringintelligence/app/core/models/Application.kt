package com.hiringintelligence.app.core.models

import com.google.gson.annotations.SerializedName

data class JobApplication(
    val id: String = "",
    @SerializedName("job_id") val jobId: String = "",
    @SerializedName("resume_id") val resumeId: String = "",
    val status: String = "applied",
    @SerializedName("created_at") val createdAt: String = ""
)

data class ApplicationDetail(
    val id: String = "",
    @SerializedName("job_id") val jobId: String = "",
    @SerializedName("resume_id") val resumeId: String = "",
    val status: String = "applied",
    @SerializedName("created_at") val createdAt: String = "",
    @SerializedName("screening_result") val screeningResult: ScreeningResult? = null
)

data class ApplicationSummary(
    val id: String = "",
    @SerializedName("job_id") val jobId: String = "",
    @SerializedName("job_title") val jobTitle: String = "",
    val status: String = "applied",
    @SerializedName("final_score") val finalScore: Float? = null,
    @SerializedName("explanation_text") val explanationText: String? = null,
    @SerializedName("skill_gap_text") val skillGapText: String? = null,
    @SerializedName("created_at") val createdAt: String = ""
)

data class StatusUpdateRequest(
    val status: String
)
