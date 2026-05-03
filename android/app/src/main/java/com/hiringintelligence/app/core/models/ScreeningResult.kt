package com.hiringintelligence.app.core.models

import com.google.gson.annotations.SerializedName

data class ScreeningResult(
    val id: String = "",
    @SerializedName("job_application_id") val jobApplicationId: String = "",
    @SerializedName("skill_fit_score") val skillFitScore: Float = 0f,
    @SerializedName("experience_score") val experienceScore: Float = 0f,
    @SerializedName("education_score") val educationScore: Float = 0f,
    @SerializedName("final_score") val finalScore: Float = 0f,
    @SerializedName("explanation_text") val explanationText: String = "",
    @SerializedName("skill_gap_text") val skillGapText: String = "",
    @SerializedName("created_at") val createdAt: String = ""
)

data class ScreeningStarted(
    val message: String = "",
    @SerializedName("total_applications") val totalApplications: Int = 0
)

data class CandidateDetail(
    @SerializedName("application_id") val applicationId: String = "",
    @SerializedName("job_id") val jobId: String = "",
    @SerializedName("resume_id") val resumeId: String = "",
    val status: String = "",
    @SerializedName("candidate_name") val candidateName: String = "",
    @SerializedName("candidate_email") val candidateEmail: String = "",
    val skills: List<String> = emptyList(),
    val experiences: List<Experience> = emptyList(),
    val education: List<Education> = emptyList(),
    @SerializedName("total_experience_years") val totalExperienceYears: Float = 0f,
    @SerializedName("skill_fit_score") val skillFitScore: Float? = null,
    @SerializedName("experience_score") val experienceScore: Float? = null,
    @SerializedName("education_score") val educationScore: Float? = null,
    @SerializedName("final_score") val finalScore: Float? = null,
    @SerializedName("explanation_text") val explanationText: String? = null,
    @SerializedName("skill_gap_text") val skillGapText: String? = null,
    @SerializedName("created_at") val createdAt: String = ""
)

data class JobAnalytics(
    @SerializedName("job_id") val jobId: String = "",
    @SerializedName("job_title") val jobTitle: String = "",
    @SerializedName("total_applications") val totalApplications: Int = 0,
    @SerializedName("screened_count") val screenedCount: Int = 0,
    @SerializedName("shortlisted_count") val shortlistedCount: Int = 0,
    @SerializedName("rejected_count") val rejectedCount: Int = 0,
    @SerializedName("avg_final_score") val avgFinalScore: Float = 0f,
    @SerializedName("avg_skill_fit") val avgSkillFit: Float = 0f,
    @SerializedName("top_candidate_name") val topCandidateName: String? = null
)
