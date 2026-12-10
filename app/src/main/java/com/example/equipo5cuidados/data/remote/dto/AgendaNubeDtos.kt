package com.example.equipo5cuidados.data.remote.dto

import com.example.equipo5cuidados.data.local.entity.RegistroActividadEntity

/**
 * Una fila de `registros_actividad` recibida de SQLite Cloud (Edge Function `listar-registros`).
 * Tiene las mismas columnas que [RegistroActividadEntity]; SQLite no tiene booleanos,
 * por eso [avisoPrevioConfirmado] y [valorSiNo] llegan como 0 o 1.
 */
data class RegistroNubeDto(
    val id: Long,
    val clave: String,
    val habitoId: Long,
    val personaId: Long,
    val fechaHoraPrevista: String,
    val fechaHoraReal: String,
    val resultado: String,
    val origen: String,
    val cuidadorId: Long?,
    val observacion: String,
    val avisoPrevioConfirmado: Int,
    val valorNumero: Double?,
    val valorSiNo: Int?,
    val valorTexto: String?,
    val titulo: String,
    val unidad: String?,
    val nombrePersona: String,
    val nombreCuidador: String?
)

/**
 * Convierte la fila de la nube en una fila de Room.
 *
 * - `id = 0`: Room genera su propio id. No se duplica porque `clave` es única
 *   y se inserta con IGNORE (si ya existe, se conserva la del teléfono).
 * - 0/1 → Boolean (`== 1`); `valorSiNo` null sigue null.
 */
fun RegistroNubeDto.aEntidad(): RegistroActividadEntity = RegistroActividadEntity(
    id = 0,
    clave = clave,
    habitoId = habitoId,
    personaId = personaId,
    fechaHoraPrevista = fechaHoraPrevista,
    fechaHoraReal = fechaHoraReal,
    resultado = resultado,
    origen = origen,
    cuidadorId = cuidadorId,
    observacion = observacion,
    avisoPrevioConfirmado = avisoPrevioConfirmado == 1,
    valorNumero = valorNumero,
    valorSiNo = valorSiNo?.let { it == 1 },
    valorTexto = valorTexto,
    titulo = titulo,
    unidad = unidad,
    nombrePersona = nombrePersona,
    nombreCuidador = nombreCuidador
)
