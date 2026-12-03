package com.example.equipo5cuidados.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Fila de la tabla `habitos` (área 2).
 *
 * La clase sellada `Habito` tiene varias subclases. Aquí se guardan todas en **una sola tabla**
 * con una columna [tipo] ("RUTINA", "MEDICION" o "SEGUIMIENTO"). Esta técnica se llama
 * "tabla única con columna tipo".
 * Las columnas que solo usa un tipo quedan en `null` en los demás.
 *
 * `HabitoMedicamento` (área 3) NO se guarda en esta tabla.
 *
 * Fechas y horas se guardan como texto ISO para no necesitar TypeConverters:
 * - [fechaInicio] y [fechaFin]: "2026-12-03"
 * - [horas]: lista separada por comas, "09:00,17:00"
 * - [diasSemana]: lista separada por comas, "MONDAY,FRIDAY" (vacía si no aplica)
 */
@Entity(
    tableName = "habitos",
    foreignKeys = [
        ForeignKey(
            entity = PlanCuidadoEntity::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("planId")]
)
data class HabitoEntity(
    @PrimaryKey val id: Long,
    val planId: Long,
    val tipo: String,
    val titulo: String,
    val descripcion: String,
    val fechaInicio: String,
    val fechaFin: String?,
    val activo: Boolean,
    val frecuencia: String,
    val horas: String,
    val diasSemana: String,
    val cadaNDias: Int?,
    // Solo rutina
    val categoria: String? = null,
    // Solo medición
    val tipoMedicion: String? = null,
    val unidad: String? = null,
    val minimoValido: Double? = null,
    val maximoValido: Double? = null,
    // Solo seguimiento
    val pregunta: String? = null,
    val formato: String? = null,
    val escalaMin: Int? = null,
    val escalaMax: Int? = null
)
