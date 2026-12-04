package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.model.RegistroAgenda
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface AgendaRepository {

    /** Observa los registros según su fecha prevista y, opcionalmente, su persona. */
    fun observarRegistros(fecha: LocalDate, personaId: Long? = null): Flow<List<RegistroAgenda>>

    /** Guarda la ocurrencia una vez y devuelve false si ya tenía un registro. */
    suspend fun guardarRegistro(registro: RegistroAgenda): Boolean
}
