package com.example.equipo5cuidados.data.remote.dto

import com.google.gson.annotations.SerializedName

data class CimaMedicamentosResponseDto(
    @SerializedName("resultados") val resultados: List<CimaMedicamentoItemDto> = emptyList()
)

data class CimaMedicamentoItemDto(
    @SerializedName("nregistro") val nregistro: String = "",
    @SerializedName("nombre") val nombre: String = "",
    @SerializedName("labtitular") val labtitular: String? = null,
    @SerializedName("receta") val receta: Boolean? = null
)
