package com.hiringintelligence.app.applicant.repositories

import com.hiringintelligence.app.core.models.Resume
import com.hiringintelligence.app.core.network.ApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ResumeRepository @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun getMyResume(): Resume {
        return withContext(Dispatchers.IO) {
            apiService.getMyResume()
        }
    }

    suspend fun uploadResume(file: File): Resume {
        return withContext(Dispatchers.IO) {
            // Use generic binary stream MIME type to support both PDF and DOCX
            val mediaType = file.extension.lowercase().let {
                when (it) {
                    "pdf" -> "application/pdf"
                    "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                    "doc" -> "application/msword"
                    else -> "application/octet-stream"
                }
            }.toMediaTypeOrNull()
            val requestFile = file.asRequestBody(mediaType)
            val body = MultipartBody.Part.createFormData("resume", file.name, requestFile)
            apiService.uploadResume(body)
        }
    }
}
