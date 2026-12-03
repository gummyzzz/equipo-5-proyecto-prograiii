package com.example.equipo5cuidados.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Fila de la tabla `pasos_rutina` (área 2): un paso de un hábito de tipo rutina.
 *
 * La clave primaria es compuesta (habitoId, orden): un mismo hábito no puede tener
 * dos pasos con el mismo número. Si se borra el hábito, se borran sus pasos (CASCADE).
 */
@Entity(
    tableName = "pasos_rutina",
    primaryKeys = ["habitoId", "orden"],
    foreignKeys = [
        ForeignKey(
            entity = HabitoEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("habitoId")]
)
data class PasoRutinaEntity(
    val habitoId: Long,
    val orden: Int,
    val instruccion: String
)
