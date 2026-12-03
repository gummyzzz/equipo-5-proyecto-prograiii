package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.data.local.dao.RecomendacionDao
import com.example.equipo5cuidados.data.local.entity.RecomendacionEntity
import com.example.equipo5cuidados.data.remote.MyHealthfinderApiService
import com.example.equipo5cuidados.data.remote.dto.DetalleTemaResponseDto
import com.example.equipo5cuidados.data.remote.dto.TemasResponseDto
import com.example.equipo5cuidados.model.Recomendacion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas unitarias de [RecomendacionesRepositoryImpl.buscarRecomendaciones]
 * sin Room (usando un DAO falso en memoria).
 */
class RecomendacionesRepositoryImplTest {

    private class FakeRecomendacionDao(
        iniciales: List<RecomendacionEntity> = emptyList()
    ) : RecomendacionDao {
        val filas = MutableStateFlow(iniciales)
        var ultimoTextoBuscado: String? = null

        override fun observarTodas(): Flow<List<RecomendacionEntity>> = filas

        override fun buscar(texto: String): Flow<List<RecomendacionEntity>> {
            ultimoTextoBuscado = texto
            return filas.map { lista ->
                lista.filter { it.titulo.contains(texto, ignoreCase = true) }
                    .sortedBy { it.titulo }
            }
        }

        override suspend fun borrarTodas() {
            filas.value = emptyList()
        }

        override suspend fun insertarTodas(recomendaciones: List<RecomendacionEntity>) {
            filas.value = recomendaciones
        }
    }

    private class FakeApi : MyHealthfinderApiService {
        override suspend fun obtenerTemas(tipo: String, idioma: String): TemasResponseDto =
            TemasResponseDto(null)

        override suspend fun obtenerDetalleTema(idTema: String, idioma: String): DetalleTemaResponseDto =
            DetalleTemaResponseDto(null)
    }

    private val muestra = listOf(
        RecomendacionEntity("25", "Mantenga su corazón sano"),
        RecomendacionEntity("30", "Camine todos los días"),
        RecomendacionEntity("40", "Cuide su presión arterial")
    )

    @Test
    fun buscarRecomendaciones_quitaEspaciosYConvierteAlModelo() = runBlocking {
        val dao = FakeRecomendacionDao(muestra)
        val repo = RecomendacionesRepositoryImpl(FakeApi(), dao)

        val resultado = repo.buscarRecomendaciones("  corazón  ").first()

        assertEquals("corazón", dao.ultimoTextoBuscado)
        assertEquals(listOf(Recomendacion("25", "Mantenga su corazón sano")), resultado)
    }

    @Test
    fun buscarRecomendaciones_textoEnBlanco_devuelveTodasOrdenadas() = runBlocking {
        val dao = FakeRecomendacionDao(muestra)
        val repo = RecomendacionesRepositoryImpl(FakeApi(), dao)

        val resultado = repo.buscarRecomendaciones("   ").first()

        assertEquals("", dao.ultimoTextoBuscado)
        assertEquals(
            listOf(
                Recomendacion("30", "Camine todos los días"),
                Recomendacion("40", "Cuide su presión arterial"),
                Recomendacion("25", "Mantenga su corazón sano")
            ),
            resultado
        )
    }

    @Test
    fun buscarRecomendaciones_sinCoincidencias_devuelveListaVacia() = runBlocking {
        val dao = FakeRecomendacionDao(muestra)
        val repo = RecomendacionesRepositoryImpl(FakeApi(), dao)

        val resultado = repo.buscarRecomendaciones("astronauta").first()

        assertTrue(resultado.isEmpty())
    }
}
