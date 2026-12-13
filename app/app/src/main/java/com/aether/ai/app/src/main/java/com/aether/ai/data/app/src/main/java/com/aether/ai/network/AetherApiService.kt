package com.aether.ai.network

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

data class HistoryDto(val text: String, val isUser: Boolean)
data class DeviceContextDto(val dateTime: String, val city: String = "New Delhi")
data class ChatRequestDto(
    val message: String,
    val history: List<HistoryDto>,
    val language: String,
    val userName: String,
    val deviceContext: DeviceContextDto
)
data class ChatResponseDto(val reply: String, val intent: String?, val intentData: Map<String, String>?)
data class HealthResponseDto(val status: String, val core: String, val geminiConfigured: Boolean)

interface AetherApiService {
    @GET("api/health")
    suspend fun checkHealth(): HealthResponseDto

    @POST("api/chat")
    suspend fun sendMessage(@Header("x-aether-token") token: String, @Body request: ChatRequestDto): ChatResponseDto
}

object RetrofitClientFactory {
    fun create(baseUrl: String): AetherApiService {
        val sanitizedUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(sanitizedUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AetherApiService::class.java)
    }
}
