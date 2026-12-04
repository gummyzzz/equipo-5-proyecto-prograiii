package com.example.equipo5cuidados.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Conserva una fila por ocurrencia. El historial sobrevive a la eliminación
 * del hábito, la persona o el cuidador.
 */
@Entity(
    tableName = "registros_actividad",
    indices = [Index(value = ["clave"], unique = true), Index(value = ["fechaHoraPrevista"])]
)
data class RegistroActividadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clave: String,
    val habitoId: Long,
    val personaId: Long,
    val fechaHoraPrevista: String,
    val fechaHoraReal: String,
    val resultado: String,
    val origen: String,
    val cuidadorId: Long?,
    val observacion: String,
    val avisoPrevioConfirmado: Boolean,
    val valorNumero: Double?,
    val valorSiNo: Boolean?,
    val valorTexto: String?,
    val titulo: String,
    val unidad: String?,
    val nombrePersona: String,
    val nombreCuidador: String?
)
