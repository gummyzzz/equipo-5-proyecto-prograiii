package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.data.local.dao.MedicamentoCacheDao
import com.example.equipo5cuidados.data.local.dao.MedicamentoGuardadoDao
import com.example.equipo5cuidados.data.remote.MedicamentoNubeApiService
import com.example.equipo5cuidados.util.Resultado
import com.example.equipo5cuidados.util.llamarApi

class NubeMedicamentoRepositoryImpl(
    private val api: MedicamentoNubeApiService,
    private val cacheDao: MedicamentoCacheDao,
    private val guardadoDao: MedicamentoGuardadoDao
) : NubeMedicamentoRepository {

    override suspend fun traerMedicamentosDeLaNube(): Resultado<Unit> =
        llamarApi {
            val cacheEntidades = api.listarMedicamentosCache().data.map { it.toEntity() }
            val guardadosEntidades = api.listarMedicamentosGuardados().data.map { it.toEntity() }

            if (cacheEntidades.isNotEmpty()) {
                cacheDao.insertarTodos(cacheEntidades)
            }
            guardadosEntidades.forEach { guardadoDao.insertar(it) }
            Unit
        }
}