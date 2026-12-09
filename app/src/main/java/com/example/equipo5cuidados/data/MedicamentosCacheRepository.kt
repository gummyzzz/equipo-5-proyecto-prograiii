package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.data.local.entity.MedicamentoCacheEntity
import com.example.equipo5cuidados.util.Resultado
import kotlinx.coroutines.flow.Flow

/**
 * Contrato de acceso a la caché local de medicamentos (Room) y consulta remota a CIMA.
 */
interface MedicamentosCacheRepository {

    /** Observa en tiempo real los medicamentos almacenados en caché local. */
    fun observarCache(): Flow<List<MedicamentoCacheEntity>>

    /** Busca medicamentos por nombre en CIMA y guarda los resultados válidos en Room. */
    suspend fun sincronizarPorNombre(consulta: String): Resultado<Int>
}
