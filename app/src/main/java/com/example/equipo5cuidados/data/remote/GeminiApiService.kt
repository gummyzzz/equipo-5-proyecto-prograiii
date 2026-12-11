package com.example.equipo5cuidados.data.remote

import com.example.equipo5cuidados.data.remote.dto.GeminiRequest
import com.example.equipo5cuidados.data.remote.dto.GeminiResponse
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash-lite:generateContent")
    suspend fun generarContenido(
        @Header("x-goog-api-key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}
