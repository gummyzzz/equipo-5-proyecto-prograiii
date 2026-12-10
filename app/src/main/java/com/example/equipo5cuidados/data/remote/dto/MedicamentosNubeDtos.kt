package com.example.equipo5cuidados.data.remote.dto

import com.example.equipo5cuidados.data.local.entity.MedicamentoCacheEntity
import com.example.equipo5cuidados.data.local.entity.MedicamentoGuardadoEntity

data class MedicamentoCacheNubeDto(
    val nregistro: String,
    val nombre: String,
    val laboratorio: String?,
    val requiereReceta: Int
) {
    fun toEntity(): MedicamentoCacheEntity = MedicamentoCacheEntity(
        nregistro = nregistro,
        nombre = nombre,
        laboratorio = laboratorio,
        requiereReceta = requiereReceta != 0
    )
}

data class MedicamentoGuardadoNubeDto(
    val id: Long,
    val titulo: String,
    val descripcion: String,
    val nombre: String,
    val dosisIndicada: String,
    val cantidadPorToma: Double,
    val unidad: String,
    val colorIdentificacion: String,
    val cantidadDisponible: Double?,
    val umbralDosis: Int?,
    val horaMinutos: Int?
) {
    fun toEntity(): MedicamentoGuardadoEntity = MedicamentoGuardadoEntity(
        id = id,
        titulo = titulo,
        descripcion = descripcion,
        nombre = nombre,
        dosisIndicada = dosisIndicada,
        cantidadPorToma = cantidadPorToma,
        unidad = unidad,
        colorIdentificacion = colorIdentificacion,
        cantidadDisponible = cantidadDisponible,
        umbralDosis = umbralDosis,
        horaMinutos = horaMinutos ?: 480
    )
}