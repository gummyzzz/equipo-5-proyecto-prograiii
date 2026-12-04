package com.example.equipo5cuidados.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.equipo5cuidados.data.local.entity.ContactoEmergenciaEntity
import com.example.equipo5cuidados.data.local.entity.PersonaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonaDao {

    @Query("SELECT * FROM personas ORDER BY id")
    fun observarPersonas(): Flow<List<PersonaEntity>>

    @Query("SELECT * FROM contactos_emergencia ORDER BY id")
    fun observarContactos(): Flow<List<ContactoEmergenciaEntity>>

    @Query("SELECT COUNT(*) FROM personas")
    suspend fun contarPersonas(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarPersonas(personas: List<PersonaEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarPersona(persona: PersonaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarContactos(contactos: List<ContactoEmergenciaEntity>)

    @Query("DELETE FROM personas WHERE id = :id")
    suspend fun eliminarPersona(id: Long)
}