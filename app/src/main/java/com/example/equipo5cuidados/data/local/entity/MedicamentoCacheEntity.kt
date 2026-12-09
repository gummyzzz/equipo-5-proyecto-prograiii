package com.example.equipo5cuidados.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "medicamentos_cache")
data class MedicamentoCacheEntity(
    @PrimaryKey val nregistro: String,
    val nombre: String,
    val laboratorio: String?,
    val requiereReceta: Boolean
)
