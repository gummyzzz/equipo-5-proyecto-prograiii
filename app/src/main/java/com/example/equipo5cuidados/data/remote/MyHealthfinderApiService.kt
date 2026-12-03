package com.example.equipo5cuidados.data.remote

import com.example.equipo5cuidados.data.remote.dto.TemasResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * API MyHealthfinder v4 (gobierno de EE. UU.): recomendaciones de salud preventiva.
 * Es gratuita, no pide clave y tiene contenido en español.
 *
 * URL base: [RetrofitClient.URL_MY_HEALTHFINDER].
 */
interface MyHealthfinderApiService {

    /**
     * Lista de temas de salud.
     *
     * @param tipo tipo de elemento; "topic" = temas.
     * @param idioma "es" = español.
     */
    @GET("itemlist.json")
    suspend fun obtenerTemas(
        @Query("Type") tipo: String = "topic",
        @Query("Lang") idioma: String = "es"
    ): TemasResponseDto
}
