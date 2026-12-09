package com.example.equipo5cuidados.data.remote

import com.google.gson.JsonElement
import com.example.equipo5cuidados.data.remote.dto.*
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Servicio Retrofit para conectar con las Edge Functions de SQLite Cloud (área 2 · Plan de hábitos).
 * Define las consultas GET y mutaciones POST requeridas para sincronizar hábitos, pasos y planes en la nube.
 */
interface PlanNubeApiService {

    @GET("habitos-de-plan")
    suspend fun obtenerHabitosDePlan(@Query("planId") planId: Long): RespuestaNube<List<HabitoNubeDto>>

    @GET("pasos-de-rutina")
    suspend fun obtenerPasosDeRutina(@Query("habitoId") habitoId: Long): RespuestaNube<List<PasoNubeDto>>

    @POST("crear-habito")
    suspend fun crearHabito(@Body cuerpo: HabitoNubeCuerpo): RespuestaNube<JsonElement>

    @POST("cambiar-activo")
    suspend fun cambiarActivo(@Body cuerpo: CambiarActivoCuerpo): RespuestaNube<JsonElement>

    @POST("eliminar-habito")
    suspend fun eliminarHabito(@Body cuerpo: EliminarHabitoCuerpo): RespuestaNube<JsonElement>

    @POST("guardar-plan")
    suspend fun guardarPlan(@Body cuerpo: PlanNubeCuerpo): RespuestaNube<JsonElement>
}
