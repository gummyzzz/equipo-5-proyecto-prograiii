package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.data.local.dao.PlanDao
import com.example.equipo5cuidados.data.local.entity.PlanCuidadoEntity
import com.example.equipo5cuidados.data.remote.PlanNubeApiService
import com.example.equipo5cuidados.data.remote.dto.CambiarActivoCuerpo
import com.example.equipo5cuidados.data.remote.dto.EliminarHabitoCuerpo
import com.example.equipo5cuidados.data.remote.dto.HabitoNubeCuerpo
import com.example.equipo5cuidados.data.remote.dto.HabitoNubeDto
import com.example.equipo5cuidados.data.remote.dto.PasoNubeDto
import com.example.equipo5cuidados.data.remote.dto.PlanNubeCuerpo
import com.example.equipo5cuidados.data.remote.dto.RespuestaNube
import com.example.equipo5cuidados.model.HabitoRutina
import com.example.equipo5cuidados.util.Resultado
import com.google.gson.JsonElement
import com.google.gson.JsonNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/**
 * Pruebas unitarias de [NubePlanRepositoryImpl] con un [PlanNubeApiService] y un [PlanDao]
 * falsos (área 2).
 */
class NubePlanRepositoryImplTest {

    /** API de la nube falsa: devuelve [habitos] y [pasos], o falla en los pasos si se pide. */
    class FakePlanNubeApi(
        var habitos: List<HabitoNubeDto> = emptyList(),
        var pasos: Map<Long, List<PasoNubeDto>> = emptyMap(),
        var fallarPasos: Boolean = false
    ) : PlanNubeApiService {
        override suspend fun obtenerHabitosDePlan(planId: Long): RespuestaNube<List<HabitoNubeDto>> =
            RespuestaNube(habitos.filter { it.planId == planId })

        override suspend fun obtenerPasosDeRutina(habitoId: Long): RespuestaNube<List<PasoNubeDto>> {
            if (fallarPasos) throw IOException("Sin red al pedir pasos")
            return RespuestaNube(pasos[habitoId].orEmpty())
        }

        override suspend fun crearHabito(cuerpo: HabitoNubeCuerpo): RespuestaNube<JsonElement> =
            RespuestaNube(JsonNull.INSTANCE)

        override suspend fun cambiarActivo(cuerpo: CambiarActivoCuerpo): RespuestaNube<JsonElement> =
            RespuestaNube(JsonNull.INSTANCE)

        override suspend fun eliminarHabito(cuerpo: EliminarHabitoCuerpo): RespuestaNube<JsonElement> =
            RespuestaNube(JsonNull.INSTANCE)

        override suspend fun guardarPlan(cuerpo: PlanNubeCuerpo): RespuestaNube<JsonElement> =
            RespuestaNube(JsonNull.INSTANCE)
    }

    /** DAO de planes falso: [NubePlanRepositoryImpl] solo usa [buscarPorPersona]. */
    class FakePlanDao(iniciales: List<PlanCuidadoEntity> = emptyList()) : PlanDao {
        private val planes = MutableStateFlow(iniciales)

        override fun observarPlanes(): Flow<List<PlanCuidadoEntity>> = planes

        override suspend fun insertarPlanes(planes: List<PlanCuidadoEntity>) {
            this.planes.value = planes
        }

        override suspend fun contarPlanes(): Int = planes.value.size

        override suspend fun buscarPorPersona(personaId: Long): PlanCuidadoEntity? =
            planes.value.firstOrNull { it.personaId == personaId }
    }

    companion object {
        /** Un hábito de la nube del plan 1 con el [tipo] indicado (por defecto, una rutina). */
        fun habitoNube(id: Long = 102L, tipo: String = "RUTINA") = HabitoNubeDto(
            id = id,
            planId = 1L,
            tipo = tipo,
            titulo = "Caminata asistida",
            descripcion = "En el patio con apoyo.",
            fechaInicio = "2026-12-07",
            fechaFin = null,
            activo = 1,
            frecuencia = "DIARIA",
            horas = "09:00",
            diasSemana = "",
            cadaNDias = null,
            categoria = "Movilidad",
            tipoMedicion = null,
            unidad = null,
            minimoValido = null,
            maximoValido = null,
            pregunta = null,
            formato = null,
            escalaMin = null,
            escalaMax = null
        )
    }

    @Test
    fun descargarHabitos_conPasos_devuelveRutinaConSusPasos() = runBlocking {
        val api = FakePlanNubeApi(
            habitos = listOf(habitoNube()),
            pasos = mapOf(102L to listOf(PasoNubeDto(102L, 1, "Colocar calzado cómodo")))
        )
        val repositorio = NubePlanRepositoryImpl(api, FakePlanDao())

        val resultado = repositorio.descargarHabitos(1L)

        assertTrue(resultado is Resultado.Exito)
        val rutina = (resultado as Resultado.Exito).datos.single() as HabitoRutina
        assertEquals(listOf("Colocar calzado cómodo"), rutina.pasos.map { it.instruccion })
    }

    @Test
    fun descargarHabitos_siFallanLosPasos_fallaTodaLaDescarga() = runBlocking {
        val api = FakePlanNubeApi(habitos = listOf(habitoNube()), fallarPasos = true)
        val repositorio = NubePlanRepositoryImpl(api, FakePlanDao())

        val resultado = repositorio.descargarHabitos(1L)

        assertTrue(resultado is Resultado.Error)
    }

    @Test
    fun descargarHabitos_conTipoDesconocido_devuelveErrorSinCerrarLaApp() = runBlocking {
        val api = FakePlanNubeApi(habitos = listOf(habitoNube(id = 103L, tipo = "OTRO")))
        val repositorio = NubePlanRepositoryImpl(api, FakePlanDao())

        val resultado = repositorio.descargarHabitos(1L)

        assertEquals(Resultado.Error("Los datos de la nube no son válidos."), resultado)
    }
}
