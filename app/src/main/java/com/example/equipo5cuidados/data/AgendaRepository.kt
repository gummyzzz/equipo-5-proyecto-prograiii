package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.model.RegistroAgenda
import com.example.equipo5cuidados.util.Resultado
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface AgendaRepository {

    /** Observa los registros según su fecha prevista y, opcionalmente, su persona. */
    fun observarRegistros(fecha: LocalDate, personaId: Long? = null): Flow<List<RegistroAgenda>>

    /** Guarda la ocurrencia una vez y devuelve false si ya tenía un registro. */
    suspend fun guardarRegistro(registro: RegistroAgenda): Boolean

    /**
     * Trae de SQLite Cloud los registros del último año y los guarda en Room sin duplicar.
     * Si la descarga falla, devuelve [Resultado.Error] y no toca Room.
     *
     * @return cuántos registros llegaron de la nube (los que ya estaban no se duplican).
     */
    suspend fun traerDeLaNube(): Resultado<Int>
}
