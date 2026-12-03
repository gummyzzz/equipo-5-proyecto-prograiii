package com.example.equipo5cuidados.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.equipo5cuidados.data.local.entity.RecomendacionEntity
import kotlinx.coroutines.flow.Flow

/** Consultas de la tabla `recomendaciones_cache` (área 2). */
@Dao
interface RecomendacionDao {

    /** Todas las recomendaciones guardadas, en orden alfabético. Se actualiza sola. */
    @Query("SELECT * FROM recomendaciones_cache ORDER BY titulo")
    fun observarTodas(): Flow<List<RecomendacionEntity>>

    /** Recomendaciones guardadas cuyo título contiene [texto], en orden alfabético. */
    @Query("SELECT * FROM recomendaciones_cache WHERE titulo LIKE '%' || :texto || '%' ORDER BY titulo")
    fun buscar(texto: String): Flow<List<RecomendacionEntity>>

    /** Borra todas las recomendaciones (lo usa [reemplazarTodas]). */
    @Query("DELETE FROM recomendaciones_cache")
    suspend fun borrarTodas()

    /** Guarda las [recomendaciones] (lo usa [reemplazarTodas]). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodas(recomendaciones: List<RecomendacionEntity>)

    /**
     * Cambia la caché completa por la lista nueva.
     * `@Transaction` hace que borrar e insertar ocurran juntos: la pantalla nunca ve
     * la tabla vacía a medio camino, y si algo falla no se pierde la caché anterior.
     */
    @Transaction
    suspend fun reemplazarTodas(recomendaciones: List<RecomendacionEntity>) {
        borrarTodas()
        insertarTodas(recomendaciones)
    }
}
