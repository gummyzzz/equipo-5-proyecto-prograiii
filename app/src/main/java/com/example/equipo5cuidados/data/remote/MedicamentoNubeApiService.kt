package com.example.equipo5cuidados.data.remote

import com.example.equipo5cuidados.data.remote.dto.MedicamentoCacheNubeDto
import com.example.equipo5cuidados.data.remote.dto.MedicamentoGuardadoNubeDto
import com.example.equipo5cuidados.data.remote.dto.RespuestaNube
import retrofit2.http.GET

interface MedicamentoNubeApiService {
    @GET("listar-medicamentos-cache")
    suspend fun listarMedicamentosCache(): RespuestaNube<List<MedicamentoCacheNubeDto>>

    @GET("listar-medicamentos-guardados")
    suspend fun listarMedicamentosGuardados(): RespuestaNube<List<MedicamentoGuardadoNubeDto>>
}