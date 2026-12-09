package com.example.equipo5cuidados.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Envoltorio genérico para las respuestas de las Edge Functions de SQLite Cloud.
 */
data class RespuestaNube<T>(
    @SerializedName("data") val data: T
)
