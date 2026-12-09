package com.example.equipo5cuidados.remote.model

import com.google.gson.annotations.SerializedName

data class RespuestaNube<T>(
    @SerializedName("data")
    val data: T? = null,
    @SerializedName("message")
    val message: String? = null,
    @SerializedName("ok")
    val ok: Boolean? = null
)