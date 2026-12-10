package com.example.equipo5cuidados.data.remote

import com.example.equipo5cuidados.data.remote.dto.RegistroNubeDto
import com.example.equipo5cuidados.data.remote.dto.RespuestaNube
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Edge Functions de SQLite Cloud para la agenda de Hoy (área 4).
 *
 * Se crea con `RetrofitClient.servicioNube(AgendaNubeApiService::class.java)`: la clave
 * viaja sola en el encabezado `Authorization: Bearer …`, por eso aquí no hay parámetro de clave.
 */
interface AgendaNubeApiService {

    /**
     * Llama a la Edge Function `listar-registros`: las filas de `registros_actividad` con
     * `fechaHoraPrevista` entre [desde] (incluida) y [hasta] (excluida), y opcionalmente de una persona.
     * Equivale a `RegistroActividadDao.observarRegistros(desde, hasta, personaId)`, pero sobre la nube.
     *
     * @param desde fecha y hora ISO, por ejemplo `2026-01-01T00:00`.
     * @param hasta fecha y hora ISO, por ejemplo `2027-01-01T00:00`.
     * @param personaId si no es null, solo los registros de esa persona.
     */
    @GET("listar-registros")
    suspend fun listarRegistros(
        @Query("desde") desde: String,
        @Query("hasta") hasta: String,
        @Query("personaId") personaId: Long? = null
    ): RespuestaNube<List<RegistroNubeDto>>
}
