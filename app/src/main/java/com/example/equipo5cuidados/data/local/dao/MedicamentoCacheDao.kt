package com.example.equipo5cuidados.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.equipo5cuidados.data.local.entity.MedicamentoCacheEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicamentoCacheDao {
    @Query("SELECT * FROM medicamentos_cache ORDER BY nombre ASC")
    fun observarMedicamentosCache(): Flow<List<MedicamentoCacheEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodos(items: List<MedicamentoCacheEntity>)

    @Query("DELETE FROM medicamentos_cache")
    suspend fun limpiarTodo()
}
