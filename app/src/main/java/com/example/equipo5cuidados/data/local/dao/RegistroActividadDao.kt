package com.example.equipo5cuidados.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.equipo5cuidados.data.local.entity.RegistroActividadEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RegistroActividadDao {

    @Query(
        """
        SELECT * FROM registros_actividad
        WHERE fechaHoraPrevista >= :desde AND fechaHoraPrevista < :hasta
          AND (:personaId IS NULL OR personaId = :personaId)
        ORDER BY fechaHoraPrevista DESC, id DESC
        """
    )
    fun observarRegistros(
        desde: String,
        hasta: String,
        personaId: Long?
    ): Flow<List<RegistroActividadEntity>>

    @Query("SELECT * FROM registros_actividad ORDER BY id")
    suspend fun leerParaImportar(): List<RegistroActividadEntity>

    /** Inserta el lote en una transacción y conserva el registro existente si coincide la clave. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarImportados(registros: List<RegistroActividadEntity>): List<Long>

    /** Si la ocurrencia ya se registró, conserva su fila y devuelve -1. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertar(registro: RegistroActividadEntity): Long
}
