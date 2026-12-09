package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.data.local.dao.HabitoDao
import com.example.equipo5cuidados.data.local.dao.PlanDao
import com.example.equipo5cuidados.data.local.entity.HabitoEntity
import com.example.equipo5cuidados.data.local.entity.PasoRutinaEntity
import com.example.equipo5cuidados.data.local.entity.PlanCuidadoEntity
import com.example.equipo5cuidados.model.HabitoMedicion
import com.example.equipo5cuidados.model.HabitoMedicamento
import com.example.equipo5cuidados.model.HabitoRutina
import com.example.equipo5cuidados.model.PasoRutina
import com.example.equipo5cuidados.model.Programacion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/**
 * Pruebas unitarias de [HabitosRepositoryImpl] con DAOs falsos en memoria (área 2).
 */
class HabitosRepositoryImplTest {

    private class FakePlanDao : PlanDao {
        private val planes = MutableStateFlow<List<PlanCuidadoEntity>>(emptyList())

        override fun observarPlanes(): Flow<List<PlanCuidadoEntity>> = planes

        override suspend fun insertarPlanes(planes: List<PlanCuidadoEntity>) {
            this.planes.value = planes
        }

        override suspend fun contarPlanes(): Int = planes.value.size

        override suspend fun buscarPorPersona(personaId: Long): PlanCuidadoEntity? =
            planes.value.firstOrNull { it.personaId == personaId }
    }

    private class FakeHabitoDao : HabitoDao {
        private val habitos = MutableStateFlow<List<HabitoEntity>>(emptyList())
        private val pasos = MutableStateFlow<List<PasoRutinaEntity>>(emptyList())

        var llamadasTransaccionales = 0
        var llamadasInsertarHabitosDirectas = 0
        var llamadasInsertarPasosDirectas = 0
        var ultimoHabitoInsertado: HabitoEntity? = null
        var ultimosPasosInsertados: List<PasoRutinaEntity> = emptyList()

        override fun observarHabitosDePlan(planId: Long): Flow<List<HabitoEntity>> =
            habitos.map { lista -> lista.filter { it.planId == planId } }

        override fun observarHabitos(): Flow<List<HabitoEntity>> = habitos

        override fun observarPasos(): Flow<List<PasoRutinaEntity>> = pasos

        override suspend fun insertarHabitos(habitos: List<HabitoEntity>) {
            llamadasInsertarHabitosDirectas++
            this.habitos.value = habitos
        }

        override suspend fun insertarPasos(pasos: List<PasoRutinaEntity>) {
            llamadasInsertarPasosDirectas++
            this.pasos.value = pasos
        }

        override suspend fun insertarHabitoConPasos(
            habito: HabitoEntity,
            pasos: List<PasoRutinaEntity>
        ) {
            llamadasTransaccionales++
            ultimoHabitoInsertado = habito
            ultimosPasosInsertados = pasos
            this.habitos.value = this.habitos.value.filterNot { it.id == habito.id } + habito
            this.pasos.value = this.pasos.value.filterNot { it.habitoId == habito.id } + pasos
        }

        override suspend fun cambiarActivo(id: Long, activo: Boolean) {
            habitos.value = habitos.value.map { if (it.id == id) it.copy(activo = activo) else it }
        }

        override suspend fun eliminarHabito(id: Long) {
            habitos.value = habitos.value.filterNot { it.id == id }
            pasos.value = pasos.value.filterNot { it.habitoId == id }
        }
    }

    @Test
    fun agregarHabito_rutinaConPasos_llamaUnaSolaVezAlMetodoTransaccional() = runBlocking {
        val habitoDao = FakeHabitoDao()
        val repo = HabitosRepositoryImpl(FakePlanDao(), habitoDao)
        val rutina = HabitoRutina(
            id = 50L,
            titulo = "Caminata",
            descripcion = "Por la tarde",
            fechaInicio = LocalDate.of(2026, 12, 7),
            programacion = Programacion(horas = listOf(LocalTime.of(17, 0))),
            categoria = "Movilidad",
            pasos = listOf(
                PasoRutina(1, "Calzar zapatillas"),
                PasoRutina(2, "Caminar 10 minutos")
            )
        )

        repo.agregarHabito(planId = 1L, habito = rutina)

        assertEquals(1, habitoDao.llamadasTransaccionales)
        assertEquals(0, habitoDao.llamadasInsertarHabitosDirectas)
        assertEquals(0, habitoDao.llamadasInsertarPasosDirectas)
        assertEquals(50L, habitoDao.ultimoHabitoInsertado?.id)
        assertEquals(2, habitoDao.ultimosPasosInsertados.size)
    }

    @Test
    fun agregarHabito_medicion_llamaUnaSolaVezAlMetodoTransaccionalSinPasos() = runBlocking {
        val habitoDao = FakeHabitoDao()
        val repo = HabitosRepositoryImpl(FakePlanDao(), habitoDao)
        val medicion = HabitoMedicion(
            id = 60L,
            titulo = "Presión",
            descripcion = "En reposo",
            fechaInicio = LocalDate.of(2026, 12, 7),
            programacion = Programacion(horas = listOf(LocalTime.of(8, 0))),
            tipoMedicion = "Presión arterial",
            unidad = "mmHg",
            minimoValido = 40.0,
            maximoValido = 250.0
        )

        repo.agregarHabito(planId = 1L, habito = medicion)

        assertEquals(1, habitoDao.llamadasTransaccionales)
        assertTrue(habitoDao.ultimosPasosInsertados.isEmpty())
    }

    @Test
    fun agregarHabito_medicamento_noLlamaAlDaoDeArea2() = runBlocking {
        val habitoDao = FakeHabitoDao()
        val repo = HabitosRepositoryImpl(FakePlanDao(), habitoDao)
        val medicamento = HabitoMedicamento(
            id = 70L,
            titulo = "Losartán",
            descripcion = "En ayunas",
            fechaInicio = LocalDate.of(2026, 12, 7),
            programacion = Programacion(horas = listOf(LocalTime.of(8, 0))),
            nombre = "Losartán",
            dosisIndicada = "50 mg",
            cantidadPorToma = 1.0,
            unidad = "comprimido",
            colorIdentificacion = "#4CAF50"
        )

        repo.agregarHabito(planId = 1L, habito = medicamento)

        assertEquals(0, habitoDao.llamadasTransaccionales)
    }
}
