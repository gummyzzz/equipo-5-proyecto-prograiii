package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.data.local.dao.MedicamentoCacheDao
import com.example.equipo5cuidados.data.local.entity.MedicamentoCacheEntity
import com.example.equipo5cuidados.data.remote.CimaApiService
import com.example.equipo5cuidados.util.Resultado
import com.example.equipo5cuidados.util.llamarApi
import kotlinx.coroutines.flow.Flow

/**
 * Implementación de [MedicamentosCacheRepository] respaldada por CIMA (Retrofit) y Room.
 */
class MedicamentosCacheRepositoryImpl(
    private val api: CimaApiService,
    private val dao: MedicamentoCacheDao
) : MedicamentosCacheRepository {

    override fun observarCache(): Flow<List<MedicamentoCacheEntity>> =
        dao.observarMedicamentosCache()

    override suspend fun sincronizarPorNombre(consulta: String): Resultado<Int> {
        return when (val respuesta = llamarApi { api.buscarMedicamentos(consulta) }) {
            is Resultado.Exito -> {
                val entidades = respuesta.datos.resultados
                    .filter { it.nregistro.isNotBlank() && it.nombre.isNotBlank() }
                    .map { item ->
                        MedicamentoCacheEntity(
                            nregistro = item.nregistro,
                            nombre = item.nombre,
                            laboratorio = item.labtitular,
                            requiereReceta = item.receta == true
                        )
                    }
                if (entidades.isNotEmpty()) {
                    dao.insertarTodos(entidades)
                }
                Resultado.Exito(entidades.size)
            }
            is Resultado.Error -> respuesta
        }
    }
}
