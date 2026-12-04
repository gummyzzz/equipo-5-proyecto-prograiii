package com.example.equipo5cuidados.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "personas")
data class PersonaEntity(
    @PrimaryKey val id: Long,
    val nombre: String,
    val telefono: String,
    val fotoUri: String?,
    val esCuidador: Boolean,
    val rolCuidador: String?,
    val pinHash: String?,
    val cuidadorActivo: Boolean,
    val esPersonaCuidada: Boolean,
    val colorPerfil: String?,
    val notas: String?,
    val consentimientoRegistrado: Boolean,
    val cuidadoPorIds: String
)