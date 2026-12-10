package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.data.local.dao.RegistroActividadDao
import com.example.equipo5cuidados.data.local.entity.RegistroActividadEntity
import com.example.equipo5cuidados.data.remote.AgendaNubeApiService
import com.example.equipo5cuidados.data.remote.dto.RegistroNubeDto
import com.example.equipo5cuidados.data.remote.dto.RespuestaNube
import com.example.equipo5cuidados.util.Resultado
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/**
 * Pruebas unitarias de [AgendaRepositoryImpl.traerDeLaNube] (área 4) con la API de la nube
 * y el DAO falsos en memoria.
 */
class AgendaRepositoryImplTest {

    /** API falsa: devuelve [registros] o lanza un error de red si [fallar] es true. */
    private class FakeAgendaNubeApi(
        private val registros: List<RegistroNubeDto> = emptyList(),
        private val fallar: Boolean = false
    ) : AgendaNubeApiService {
        override suspend fun listarRegistros(
            desde: String,
            hasta: String,
            personaId: Long?
        ): RespuestaNube<List<RegistroNubeDto>> {
            if (fallar) throw IOException("Sin red")
            return RespuestaNube(registros)
        }
    }

    /** DAO falso: solo recuerda lo que recibe [insertarTodos]. */
    private class FakeRegistroActividadDao : RegistroActividadDao {
        var insertados: List<RegistroActividadEntity>? = null

        override fun observarRegistros(
            desde: String,
            hasta: String,
            personaId: Long?
        ): Flow<List<RegistroActividadEntity>> = MutableStateFlow(emptyList())

        override suspend fun insertar(registro: RegistroActividadEntity): Long = 1L

        override suspend fun insertarTodos(registros: List<RegistroActividadEntity>) {
            insertados = registros
        }
    }

    private fun registroNube(
        id: Long,
        clave: String,
        avisoPrevioConfirmado: Int,
        valorSiNo: Int?
    ) = RegistroNubeDto(
        id = id,
        clave = clave,
        habitoId = 101L,
        personaId = 1L,
        fechaHoraPrevista = "2026-12-09T08:00",
        fechaHoraReal = "2026-12-09T08:05",
        resultado = "REALIZADO",
        origen = "CUIDADOR",
        cuidadorId = null,
        observacion = "",
        avisoPrevioConfirmado = avisoPrevioConfirmado,
        valorNumero = null,
        valorSiNo = valorSiNo,
        valorTexto = null,
        titulo = "Caminata asistida",
        unidad = null,
        nombrePersona = "Rosa Mamani",
        nombreCuidador = null
    )

    @Test
    fun traerDeLaNube_exito_insertaRegistrosConvertidosYDevuelveCantidad() = runBlocking {
        val dao = FakeRegistroActividadDao()
        val api = FakeAgendaNubeApi(
            registros = listOf(
                registroNube(id = 7L, clave = "a", avisoPrevioConfirmado = 1, valorSiNo = 0),
                registroNube(id = 8L, clave = "b", avisoPrevioConfirmado = 0, valorSiNo = null)
            )
        )

        val resultado = AgendaRepositoryImpl(dao, api).traerDeLaNube()

        assertEquals(Resultado.Exito(2), resultado)
        val (primero, segundo) = dao.insertados!!
        assertEquals(0L, primero.id)                 // Room genera su propio id
        assertEquals("a", primero.clave)
        assertTrue(primero.avisoPrevioConfirmado)    // 1 -> true
        assertEquals(false, primero.valorSiNo)       // 0 -> false
        assertEquals(0L, segundo.id)
        assertFalse(segundo.avisoPrevioConfirmado)   // 0 -> false
        assertNull(segundo.valorSiNo)                // null sigue null
    }

    @Test
    fun traerDeLaNube_siFallaLaApi_devuelveErrorYNoInserta() = runBlocking {
        val dao = FakeRegistroActividadDao()

        val resultado = AgendaRepositoryImpl(dao, FakeAgendaNubeApi(fallar = true)).traerDeLaNube()

        assertTrue(resultado is Resultado.Error)
        assertNull(dao.insertados)
    }
}
