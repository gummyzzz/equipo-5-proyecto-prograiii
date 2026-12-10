package com.example.equipo5cuidados.data.remote

import com.example.equipo5cuidados.data.remote.dto.ContactoNubeDto
import com.example.equipo5cuidados.data.remote.dto.PersonaNubeDto
import com.example.equipo5cuidados.data.remote.dto.RespuestaNube
import retrofit2.http.GET

/**
 * Edge Functions de SQLite Cloud para Personas (área 1).
 *
 * Se crea con `RetrofitClient.servicioNube(PersonasNubeApiService::class.java)`: la clave
 * viaja sola en el encabezado `Authorization: Bearer …`, por eso aquí no hay parámetro de clave.
 * Cada función equivale a una consulta de `PersonaDao`, pero sobre la base de la nube.
 */
interface PersonasNubeApiService {

    /**
     * Llama a la Edge Function `listar-personas`: todas las filas de la tabla `personas`.
     * Equivale a `PersonaDao.observarPersonas()` (`SELECT * FROM personas ORDER BY id`).
     */
    @GET("listar-personas")
    suspend fun listarPersonas(): RespuestaNube<List<PersonaNubeDto>>

    /**
     * Llama a la Edge Function `listar-contactos`: todas las filas de `contactos_emergencia`.
     * Equivale a `PersonaDao.observarContactos()` (`SELECT * FROM contactos_emergencia ORDER BY id`).
     */
    @GET("listar-contactos")
    suspend fun listarContactos(): RespuestaNube<List<ContactoNubeDto>>
}
