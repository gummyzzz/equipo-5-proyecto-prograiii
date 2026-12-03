package com.example.equipo5cuidados.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Fila de la tabla `recomendaciones_cache` (área 2): copia local de los temas de MyHealthfinder.
 *
 * Es una caché: la pantalla siempre lee de aquí, así las recomendaciones se ven
 * aunque no haya internet. La API solo reemplaza esta tabla cuando responde bien.
 *
 * Esta tabla llegó en la versión 2 de `cuidados.db` (ver `MIGRACION_1_2` en AppDatabase).
 */
@Entity(tableName = "recomendaciones_cache")
data class RecomendacionEntity(
    @PrimaryKey val id: String,
    val titulo: String
)
