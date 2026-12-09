package com.example.equipo5cuidados.data.remote.dto

/**
 * Envoltorio genérico para las respuestas de las Edge Functions de SQLite Cloud.
 * Toda respuesta exitosa devuelve `{ "data": ... }`.
 */
data class RespuestaNube<T>(
    val data: T
)

/**
 * DTO que representa un hábito recibido desde la nube (tabla `habitos`).
 */
data class HabitoNubeDto(
    val id: Long,
    val planId: Long,
    val tipo: String,
    val titulo: String,
    val descripcion: String?,
    val fechaInicio: String,
    val fechaFin: String?,
    val activo: Int, // 0 o 1 en SQLite
    val frecuencia: String,
    val horas: String?,
    val diasSemana: String?,
    val cadaNDias: Int?,
    val categoria: String?,
    val tipoMedicion: String?,
    val unidad: String?,
    val minimoValido: Double?,
    val maximoValido: Double?,
    val pregunta: String?,
    val formato: String?,
    val escalaMin: Int?,
    val escalaMax: Int?
)

/**
 * DTO que representa un paso de rutina recibido desde la nube.
 */
data class PasoNubeDto(
    val habitoId: Long,
    val orden: Int,
    val instruccion: String
)

/**
 * Cuerpo para la petición POST `guardar-plan`.
 */
data class PlanNubeCuerpo(
    val id: Long,
    val personaId: Long,
    val nombre: String,
    val fechaInicio: String
)

/**
 * Cuerpo para la petición POST `crear-habito` (incluye pasos opcionales).
 */
data class HabitoNubeCuerpo(
    val id: Long,
    val planId: Long,
    val tipo: String,
    val titulo: String,
    val descripcion: String?,
    val fechaInicio: String,
    val fechaFin: String?,
    val activo: Boolean,
    val frecuencia: String,
    val horas: String?,
    val diasSemana: String?,
    val cadaNDias: Int?,
    val categoria: String?,
    val tipoMedicion: String?,
    val unidad: String?,
    val minimoValido: Double?,
    val maximoValido: Double?,
    val pregunta: String?,
    val formato: String?,
    val escalaMin: Int?,
    val escalaMax: Int?,
    val pasos: List<PasoNubeCuerpo>
)

/**
 * Cuerpo para un paso dentro de `HabitoNubeCuerpo`.
 */
data class PasoNubeCuerpo(
    val orden: Int,
    val instruccion: String
)

/**
 * Cuerpo para la petición POST `cambiar-activo`.
 */
data class CambiarActivoCuerpo(
    val id: Long,
    val activo: Boolean
)

/**
 * Cuerpo para la petición POST `eliminar-habito`.
 */
data class EliminarHabitoCuerpo(
    val id: Long
)
