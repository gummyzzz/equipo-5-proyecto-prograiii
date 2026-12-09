package com.example.equipo5cuidados.model

import java.time.LocalDateTime

/**
 * Registro de una ocurrencia de agenda con los datos visibles al momento de guardarlo.
 * El historial conserva esos datos si el hábito o la persona cambian después.
 */
data class RegistroAgenda(
    val clave: String,
    val habitoId: Long,
    val personaId: Long,
    val fechaHoraPrevista: LocalDateTime,
    val titulo: String,
    val unidad: String?,
    val nombrePersona: String,
    val nombreCuidador: String?,
    val registro: RegistroActividad
)
