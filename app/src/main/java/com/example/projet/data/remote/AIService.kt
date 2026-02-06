// file: app/src/main/java/com/example/projet/data/remote/AIService.kt
package com.example.projet.data.remote

import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface AIService {
    @Multipart
    @POST("ai/generate-caption")
    suspend fun generateCaption(
        @Part video: MultipartBody.Part
    ): Response<AICaptionResponse>
}

data class AICaptionResponse(
    val statusCode: Int,
    val message: String,
    val data: AICaptionData
)

data class AICaptionData(
    val caption: String,
    val hashtags: List<String>,
    val categories: List<String>,
    val confidence: Double,
    val suggestions: List<String> = emptyList() // Valeur par défaut
)