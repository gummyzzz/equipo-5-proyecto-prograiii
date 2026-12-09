package com.example.equipo5cuidados.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.equipo5cuidados.data.local.entity.MedicamentoGuardadoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicamentoGuardadoDao {

    @Query("SELECT * FROM medicamentos_guardados ORDER BY id ASC")
    fun observarMedicamentosGuardados(): Flow<List<MedicamentoGuardadoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(medicamento: MedicamentoGuardadoEntity)
}
