package com.example.equipo5cuidados.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.equipo5cuidados.data.local.entity.PlanCuidadoEntity
import kotlinx.coroutines.flow.Flow

/**
 * Consultas de la tabla `planes_cuidado` (área 2).
 *
 * Las lecturas devuelven [Flow]: Room avisa solo cuando cambia la tabla.
 * Las escrituras son `suspend`: se ejecutan fuera del hilo principal.
 */
@Dao
interface PlanDao {

    /** Todos los planes, ordenados por id. Se actualiza solo cuando cambian. */
    @Query("SELECT * FROM planes_cuidado ORDER BY id")
    fun observarPlanes(): Flow<List<PlanCuidadoEntity>>

    /** Guarda los [planes]; si ya existe uno con el mismo id, lo reemplaza. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarPlanes(planes: List<PlanCuidadoEntity>)

    /** Cuántos planes hay guardados (sirve para saber si hay que sembrar datos de ejemplo). */
    @Query("SELECT COUNT(*) FROM planes_cuidado")
    suspend fun contarPlanes(): Int

    /** El plan de la persona [personaId], o null si todavía no tiene uno. */
    @Query("SELECT * FROM planes_cuidado WHERE personaId = :personaId LIMIT 1")
    suspend fun buscarPorPersona(personaId: Long): PlanCuidadoEntity?
}
