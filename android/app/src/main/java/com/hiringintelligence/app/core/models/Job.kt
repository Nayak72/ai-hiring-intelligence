package com.hiringintelligence.app.core.models

import com.google.gson.annotations.SerializedName

data class Job(
    val id: String = "",
    @SerializedName("recruiter_id") val recruiterId: String = "",
    val title: String = "",
    val description: String = "",
    @SerializedName("required_skills") val requiredSkills: List<String> = emptyList(),
    @SerializedName("min_experience") val minExperience: Int = 0,
    @SerializedName("required_degree") val requiredDegree: String = "",
    @SerializedName("w_skill") val wSkill: Float = 0.5f,
    @SerializedName("w_experience") val wExperience: Float = 0.3f,
    @SerializedName("w_education") val wEducation: Float = 0.2f,
    @SerializedName("created_at") val createdAt: String = ""
)

data class CreateJobRequest(
    val title: String,
    val description: String,
    @SerializedName("required_skills") val requiredSkills: List<String>,
    @SerializedName("min_experience") val minExperience: Int,
    @SerializedName("required_degree") val requiredDegree: String,
    @SerializedName("w_skill") val wSkill: Float,
    @SerializedName("w_experience") val wExperience: Float,
    @SerializedName("w_education") val wEducation: Float
)
