package com.example.equipo5cuidados.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.equipo5cuidados.data.local.entity.HabitoEntity
import com.example.equipo5cuidados.data.local.entity.PasoRutinaEntity
import kotlinx.coroutines.flow.Flow

/**
 * Consultas de las tablas `habitos` y `pasos_rutina` (área 2).
 *
 * Las lecturas devuelven [Flow] y las escrituras son `suspend`.
 */
@Dao
interface HabitoDao {

    /** Hábitos de un plan, ordenados por id. */
    @Query("SELECT * FROM habitos WHERE planId = :planId ORDER BY id")
    fun observarHabitosDePlan(planId: Long): Flow<List<HabitoEntity>>

    /** Todos los hábitos de todos los planes (el repositorio los agrupa por plan). */
    @Query("SELECT * FROM habitos ORDER BY id")
    fun observarHabitos(): Flow<List<HabitoEntity>>

    /** Todos los pasos de rutina, ordenados por hábito y por número de paso. */
    @Query("SELECT * FROM pasos_rutina ORDER BY habitoId, orden")
    fun observarPasos(): Flow<List<PasoRutinaEntity>>

    /** Guarda los [habitos]; si ya existe uno con el mismo id, lo reemplaza. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarHabitos(habitos: List<HabitoEntity>)

    /** Guarda los [pasos]; si ya existe uno con el mismo (habitoId, orden), lo reemplaza. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarPasos(pasos: List<PasoRutinaEntity>)

    /**
     * Guarda el [habito] y sus [pasos] juntos en una sola transacción de Room.
     * Si falla la inserción de los pasos, Room revierte también la inserción del hábito
     * para evitar que queden rutinas sin pasos (por ejemplo, al usar "Deshacer").
     */
    @Transaction
    suspend fun insertarHabitoConPasos(habito: HabitoEntity, pasos: List<PasoRutinaEntity>) {
        insertarHabitos(listOf(habito))
        if (pasos.isNotEmpty()) {
            insertarPasos(pasos)
        }
    }

    /** Activa o desactiva un hábito sin tocar el resto de sus datos. */
    @Query("UPDATE habitos SET activo = :activo WHERE id = :id")
    suspend fun cambiarActivo(id: Long, activo: Boolean)

    /**
     * Borra el hábito [id]. Sus pasos en `pasos_rutina` se borran solos por la clave
     * foránea con `onDelete = CASCADE` (Room activa las claves foráneas al abrir la base).
     */
    @Query("DELETE FROM habitos WHERE id = :id")
    suspend fun eliminarHabito(id: Long)
}
