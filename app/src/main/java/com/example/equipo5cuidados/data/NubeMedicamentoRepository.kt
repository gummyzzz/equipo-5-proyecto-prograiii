package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.util.Resultado

interface NubeMedicamentoRepository {
    suspend fun traerMedicamentosDeLaNube(): Resultado<Unit>
}