package com.example.equipo5cuidados.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "contactos_emergencia",
    foreignKeys = [
        ForeignKey(
            entity = PersonaEntity::class,
            parentColumns = ["id"],
            childColumns = ["personaCuidadaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("personaCuidadaId")]
)
data class ContactoEmergenciaEntity(
    @PrimaryKey val id: Long,
    val personaCuidadaId: Long,
    val nombre: String,
    val telefono: String,
    val parentesco: String,
    val esPrincipal: Boolean
)