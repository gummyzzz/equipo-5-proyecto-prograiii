package com.example.equipo5cuidados.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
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

    /** Si la ocurrencia ya se registró, conserva su fila y devuelve -1. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertar(registro: RegistroActividadEntity): Long

    /**
     * Guarda los [registros] traídos de la nube en una sola transacción, uno por uno con [insertar].
     * Como `clave` es única e [insertar] usa IGNORE, traer dos veces no duplica:
     * si la ocurrencia ya estaba, se conserva la fila del teléfono.
     */
    @Transaction
    suspend fun insertarTodos(registros: List<RegistroActividadEntity>) {
        registros.forEach { insertar(it) }
    }
}
