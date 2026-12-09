package com.example.equipo5cuidados.data.remote

import com.example.equipo5cuidados.data.remote.dto.CimaMedicamentosResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

interface CimaApiService {
    @GET("medicamentos")
    suspend fun buscarMedicamentos(
        @Query("nombre") nombre: String
    ): CimaMedicamentosResponseDto
}
