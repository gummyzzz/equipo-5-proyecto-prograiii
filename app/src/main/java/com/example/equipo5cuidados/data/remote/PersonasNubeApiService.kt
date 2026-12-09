package com.example.equipo5cuidados.data.remote

import com.example.equipo5cuidados.data.remote.dto.ContactoNubeDto
import com.example.equipo5cuidados.data.remote.dto.PersonaNubeDto
import com.example.equipo5cuidados.data.remote.dto.RespuestaNube
import retrofit2.http.GET
import retrofit2.http.Query

interface PersonasNubeApiService {
    @GET("listar-personas")
    suspend fun listarPersonas(@Query("apikey") apiKey: String): RespuestaNube<List<PersonaNubeDto>>

    @GET("listar-contactos")
    suspend fun listarContactos(@Query("apikey") apiKey: String): RespuestaNube<List<ContactoNubeDto>>
}
