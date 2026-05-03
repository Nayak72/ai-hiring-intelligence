package com.hiringintelligence.app.core.models

import com.google.gson.annotations.SerializedName

data class Resume(
    val id: String = "",
    @SerializedName("user_id") val userId: String = "",
    @SerializedName("file_url") val fileUrl: String = "",
    @SerializedName("raw_text") val rawText: String? = null,
    @SerializedName("parsed_profile") val parsedProfile: ParsedProfile? = null,
    @SerializedName("created_at") val createdAt: String = ""
)

data class ParsedProfile(
    val skills: List<String> = emptyList(),
    val experiences: List<Experience> = emptyList(),
    val education: List<Education> = emptyList(),
    val summary: String = "",
    @SerializedName("total_experience_years") val totalExperienceYears: Float = 0f
)

data class Experience(
    val company: String = "",
    val title: String = "",
    @SerializedName("start_date") val startDate: String = "",
    @SerializedName("end_date") val endDate: String = "",
    val responsibilities: String = ""
)

data class Education(
    val degree: String = "",
    val institute: String = "",
    @SerializedName("start_year") val startYear: Int = 0,
    @SerializedName("end_year") val endYear: Int = 0
)
