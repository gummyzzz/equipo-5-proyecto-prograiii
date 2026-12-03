package com.example.equipo5cuidados.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Fila de la tabla `planes_cuidado` (área 2).
 *
 * Es la versión "para guardar" de [com.example.equipo5cuidados.model.PlanCuidado]:
 * no tiene la lista de hábitos (esos van en la tabla `habitos`, unidos por `planId`).
 *
 * @property fechaInicio fecha en formato ISO, por ejemplo "2026-12-03".
 */
@Entity(tableName = "planes_cuidado")
data class PlanCuidadoEntity(
    @PrimaryKey val id: Long,
    val personaId: Long,
    val nombre: String,
    val fechaInicio: String
)
