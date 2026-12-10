package com.example.equipo5cuidados.ui.habitos

import com.example.equipo5cuidados.data.DatosPersonas
import com.example.equipo5cuidados.data.HabitosRepository
import com.example.equipo5cuidados.data.NubePlanRepository
import com.example.equipo5cuidados.data.NubePlanRepositoryImpl
import com.example.equipo5cuidados.data.NubePlanRepositoryImplTest
import com.example.equipo5cuidados.data.RecomendacionesRepository
import com.example.equipo5cuidados.data.crearPlanPara
import com.example.equipo5cuidados.data.datastore.PreferenciasPlanRepository
import com.example.equipo5cuidados.data.datastore.ProgresoPlanPreferencias
import com.example.equipo5cuidados.data.repository.PersonasRepository
import com.example.equipo5cuidados.model.ContactoEmergencia
import com.example.equipo5cuidados.model.DetalleRecomendacion
import com.example.equipo5cuidados.model.Habito
import com.example.equipo5cuidados.model.HabitoRutina
import com.example.equipo5cuidados.model.PasoRutina
import com.example.equipo5cuidados.model.Persona
import com.example.equipo5cuidados.model.PlanCuidado
import com.example.equipo5cuidados.model.Programacion
import com.example.equipo5cuidados.model.Recomendacion
import com.example.equipo5cuidados.util.Resultado
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/**
 * Pruebas unitarias de [PlanViewModel] usando implementaciones falsas (fakes) de
 * todos sus repositorios y preferencias, y `Dispatchers.setMain` de `kotlinx-coroutines-test`
 * (área 2).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PlanViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun configurarMain() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun restablecerMain() {
        Dispatchers.resetMain()
    }

    private class FakeHabitosRepository(
        iniciales: List<PlanCuidado> = emptyList()
    ) : HabitosRepository {
        private val planes = MutableStateFlow(iniciales)

        override fun observarPlanes(): Flow<List<PlanCuidado>> = planes

        override suspend fun sembrarSiVacio() = Unit

        override suspend fun cambiarActivo(habitoId: Long, activo: Boolean) {
            planes.update { lista ->
                lista.map { plan ->
                    plan.copy(
                        habitos = plan.habitos.map { h ->
                            if (h.id == habitoId && h is HabitoRutina) h.copy(activo = activo) else h
                        }
                    )
                }
            }
        }

        override suspend fun agregarHabito(planId: Long, habito: Habito) {
            planes.update { lista ->
                lista.map { plan ->
                    if (plan.id != planId) {
                        plan
                    } else {
                        val sinRepetido = plan.habitos.filterNot { it.id == habito.id }
                        plan.copy(habitos = sinRepetido + habito)
                    }
                }
            }
        }

        override suspend fun eliminarHabito(habitoId: Long) {
            planes.update { lista ->
                lista.map { plan ->
                    plan.copy(habitos = plan.habitos.filterNot { it.id == habitoId })
                }
            }
        }

        override suspend fun obtenerOCrearPlan(personaId: Long, nombrePersona: String): Long {
            val existente = planes.value.firstOrNull { it.personaId == personaId }
            if (existente != null) return existente.id
            val nuevo = crearPlanPara(
                personaId = personaId,
                nombrePersona = nombrePersona,
                id = (planes.value.maxOfOrNull { it.id } ?: 0L) + 1L,
                hoy = LocalDate.of(2026, 12, 7)
            )
            planes.update { it + nuevo }
            return nuevo.id
        }
    }

    private class FakeNubePlanRepository(
        var debeFallar: Boolean = false,
        val habitosSubidos: MutableList<Habito> = mutableListOf(),
        val habitosEliminados: MutableList<Long> = mutableListOf(),
        var habitosParaDescargar: List<Habito> = emptyList(),
        /** Si no es null, cada descarga espera a que la prueba la complete. */
        var puertaDescarga: CompletableDeferred<Unit>? = null
    ) : NubePlanRepository {
        var descargas = 0
        override suspend fun subirHabito(personaId: Long, planId: Long, habito: Habito): Resultado<Unit> {
            if (debeFallar) return Resultado.Error("Error de red")
            habitosSubidos.add(habito)
            return Resultado.Exito(Unit)
        }

        override suspend fun cambiarActivo(habitoId: Long, activo: Boolean): Resultado<Unit> {
            if (debeFallar) return Resultado.Error("Error de red")
            return Resultado.Exito(Unit)
        }

        override suspend fun eliminarHabito(habitoId: Long): Resultado<Unit> {
            if (debeFallar) return Resultado.Error("Error de red")
            habitosEliminados.add(habitoId)
            return Resultado.Exito(Unit)
        }

        override suspend fun descargarHabitos(planId: Long): Resultado<List<Habito>> {
            descargas++
            puertaDescarga?.await()
            if (debeFallar) return Resultado.Error("Error de red")
            return Resultado.Exito(habitosParaDescargar)
        }
    }

    private class FakeRecomendacionesRepository(
        cacheInicial: List<Recomendacion> = emptyList(),
        var resultadoActualizar: Resultado<Int> = Resultado.Exito(cacheInicial.size)
    ) : RecomendacionesRepository {
        private val cache = MutableStateFlow(cacheInicial)

        override fun observarRecomendaciones(): Flow<List<Recomendacion>> = cache

        override fun buscarRecomendaciones(texto: String): Flow<List<Recomendacion>> {
            val limpio = texto.trim()
            return if (limpio.isBlank()) {
                cache
            } else {
                cache.map { lista ->
                    lista.filter { it.titulo.contains(limpio, ignoreCase = true) }
                }
            }
        }

        override suspend fun actualizar(): Resultado<Int> = resultadoActualizar

        override suspend fun obtenerDetalle(id: String): Resultado<DetalleRecomendacion> =
            Resultado.Error("No implementado en prueba")
    }

    private class FakePreferenciasPlan(
        personaInicial: Long? = null,
        progresoInicial: ProgresoPlanPreferencias = ProgresoPlanPreferencias()
    ) : PreferenciasPlanRepository {
        private val _personaSeleccionada = MutableStateFlow(personaInicial)
        private val _mostrarInactivos = MutableStateFlow(false)
        private val _progreso = MutableStateFlow(progresoInicial)

        override val personaSeleccionada: Flow<Long?> = _personaSeleccionada
        override val mostrarInactivos: Flow<Boolean> = _mostrarInactivos
        override val progreso: Flow<ProgresoPlanPreferencias> = _progreso

        val progresoActual: ProgresoPlanPreferencias
            get() = _progreso.value

        override suspend fun guardarPersona(id: Long) {
            _personaSeleccionada.value = id
        }

        override suspend fun cambiarMostrarInactivos(mostrar: Boolean) {
            _mostrarInactivos.value = mostrar
        }

        override suspend fun registrarHabitoCreado(personaId: Long) {
            _progreso.update {
                it.copy(
                    primerHabitoCreado = true,
                    personasOrganizadasIds = it.personasOrganizadasIds + personaId
                )
            }
        }

        override suspend fun registrarRecomendacionAgregada(personaId: Long) {
            _progreso.update {
                it.copy(
                    recomendacionAgregada = true,
                    personasOrganizadasIds = it.personasOrganizadasIds + personaId
                )
            }
        }

        override suspend fun registrarPersonaOrganizada(personaId: Long) {
            _progreso.update {
                it.copy(personasOrganizadasIds = it.personasOrganizadasIds + personaId)
            }
        }

        override suspend fun marcarRecomendacionLeida(id: String) {
            _progreso.update { it.copy(recomendacionesLeidas = it.recomendacionesLeidas + id) }
        }

        override suspend fun alternarRecomendacionLeida(id: String) {
            _progreso.update { actual ->
                val nuevas = if (id in actual.recomendacionesLeidas) {
                    actual.recomendacionesLeidas - id
                } else {
                    actual.recomendacionesLeidas + id
                }
                actual.copy(recomendacionesLeidas = nuevas)
            }
        }

        override suspend fun alternarRecomendacionGuardada(id: String) {
            _progreso.update { actual ->
                val nuevas = if (id in actual.recomendacionesGuardadas) {
                    actual.recomendacionesGuardadas - id
                } else {
                    actual.recomendacionesGuardadas + id
                }
                actual.copy(recomendacionesGuardadas = nuevas)
            }
        }
    }

    private class FakePersonasRepository(
        iniciales: List<Persona> = DatosPersonas.personas
    ) : PersonasRepository {
        private val personas = MutableStateFlow(iniciales)

        override fun observarPersonas(): Flow<List<Persona>> = personas

        override fun observarContactos(): Flow<List<ContactoEmergencia>> =
            MutableStateFlow(emptyList())

        override fun observarCuidadorActivo(): Flow<Persona?> = MutableStateFlow(null)

        override suspend fun sembrarSiVacio() = Unit

        override suspend fun cambiarCuidadorActivo(personaId: Long) = Unit

        override suspend fun insertarPersona(persona: Persona) {
            personas.update { it + persona }
        }

        override suspend fun eliminarPersona(id: Long) {
            personas.update { it.filterNot { p -> p.id == id } }
        }

        override suspend fun resumirSemanaParaCita(
            resumenRegistros: String,
            personas: List<Persona>
        ): Resultado<String> = Resultado.Exito("")

        override suspend fun explicarTerminoMedico(termino: String): Resultado<String> =
            Resultado.Exito("")

        override suspend fun traerDeLaNube(): Resultado<Unit> = Resultado.Exito(Unit)
    }

    private fun TestScope.activarUiState(viewModel: PlanViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
    }

    private fun rutinaConPasos(id: Long = 102L) = HabitoRutina(
        id = id,
        titulo = "Caminata asistida",
        descripcion = "En el patio con apoyo.",
        fechaInicio = LocalDate.of(2026, 12, 7),
        programacion = Programacion(horas = listOf(LocalTime.of(9, 0))),
        categoria = "Movilidad",
        pasos = listOf(
            PasoRutina(orden = 1, instruccion = "Colocar calzado cómodo"),
            PasoRutina(orden = 2, instruccion = "Caminar 10 minutos")
        )
    )

    @Test
    fun seleccionarPersona_cambiaPersonaSeleccionadaEnUiState() = runTest(dispatcher) {
        val viewModel = PlanViewModel(
            habitosRepositorio = FakeHabitosRepository(),
            recomendacionesRepositorio = FakeRecomendacionesRepository(),
            preferencias = FakePreferenciasPlan(),
            personasRepositorio = FakePersonasRepository(),
            nube = FakeNubePlanRepository()
        )
        activarUiState(viewModel)
        advanceUntilIdle()

        assertEquals(1L, viewModel.uiState.value.personaSeleccionada)

        viewModel.seleccionarPersona(2L)
        advanceUntilIdle()

        assertEquals(2L, viewModel.uiState.value.personaSeleccionada)
    }

    @Test
    fun agregarHabito_desdeRecomendacion_registraAvanceCuidadorInformado() = runTest(dispatcher) {
        val preferencias = FakePreferenciasPlan(
            progresoInicial = ProgresoPlanPreferencias(
                recomendacionesLeidas = setOf("10", "20", "30")
            )
        )
        val viewModel = PlanViewModel(
            habitosRepositorio = FakeHabitosRepository(),
            recomendacionesRepositorio = FakeRecomendacionesRepository(),
            preferencias = preferencias,
            personasRepositorio = FakePersonasRepository(),
            nube = FakeNubePlanRepository()
        )
        activarUiState(viewModel)
        advanceUntilIdle()

        viewModel.agregarHabito(rutinaConPasos(501L), desdeRecomendacion = true)
        advanceUntilIdle()

        assertTrue(preferencias.progresoActual.recomendacionAgregada)
        assertFalse(preferencias.progresoActual.primerHabitoCreado)
        val cuidadorInformado = viewModel.uiState.value.hitos.first { it.id == "cuidador_informado" }
        assertTrue(cuidadorInformado.completado)
        assertEquals(
            1,
            viewModel.uiState.value.planSeleccionado?.habitos?.count { it.id == 501L }
        )
    }

    @Test
    fun eliminarHabitoYDeshacer_devuelveHabitoConMismoIdYSusPasos() = runTest(dispatcher) {
        val rutinaOriginal = rutinaConPasos(id = 303L)
        val planInicial = PlanCuidado(
            id = 1L,
            personaId = 1L,
            nombre = "Plan de Rosa",
            fechaInicio = LocalDate.of(2026, 12, 1),
            habitos = listOf(rutinaOriginal)
        )
        val viewModel = PlanViewModel(
            habitosRepositorio = FakeHabitosRepository(listOf(planInicial)),
            recomendacionesRepositorio = FakeRecomendacionesRepository(),
            preferencias = FakePreferenciasPlan(personaInicial = 1L),
            personasRepositorio = FakePersonasRepository(),
            nube = FakeNubePlanRepository()
        )
        activarUiState(viewModel)
        advanceUntilIdle()

        viewModel.eliminarHabito(rutinaOriginal)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.planSeleccionado?.habitos.orEmpty().isEmpty())
        assertEquals(rutinaOriginal, viewModel.ultimoEliminado.value?.habito)

        viewModel.deshacerEliminacion()
        advanceUntilIdle()

        assertNull(viewModel.ultimoEliminado.value)
        val restaurado = viewModel.uiState.value.planSeleccionado?.habitos?.single() as HabitoRutina
        assertEquals(303L, restaurado.id)
        assertEquals(rutinaOriginal.pasos, restaurado.pasos)
    }

    @Test
    fun siFallaApiRecomendaciones_uiStateTieneErrorYConservaCache() = runTest(dispatcher) {
        val cache = listOf(
            Recomendacion(id = "10", titulo = "Hidratación diaria"),
            Recomendacion(id = "20", titulo = "Actividad física suave")
        )
        val viewModel = PlanViewModel(
            habitosRepositorio = FakeHabitosRepository(),
            recomendacionesRepositorio = FakeRecomendacionesRepository(
                cacheInicial = cache,
                resultadoActualizar = Resultado.Error("Sin conexión a internet")
            ),
            preferencias = FakePreferenciasPlan(),
            personasRepositorio = FakePersonasRepository(),
            nube = FakeNubePlanRepository()
        )
        activarUiState(viewModel)
        advanceUntilIdle()

        val estado = viewModel.uiState.value
        assertEquals("Sin conexión a internet", estado.error)
        assertFalse(estado.cargando)
        assertEquals(cache, estado.recomendaciones)
    }

    @Test
    fun eliminarHabito_noCuentaParaEspirituAyni() = runTest(dispatcher) {
        val rutina1 = rutinaConPasos(id = 101L)
        val rutina2 = rutinaConPasos(id = 202L)
        val preferencias = FakePreferenciasPlan(personaInicial = 1L)
        val viewModel = PlanViewModel(
            habitosRepositorio = FakeHabitosRepository(
                listOf(
                    PlanCuidado(1L, 1L, "Plan de Rosa", LocalDate.of(2026, 12, 1), listOf(rutina1)),
                    PlanCuidado(2L, 2L, "Plan de Juan", LocalDate.of(2026, 12, 1), listOf(rutina2))
                )
            ),
            recomendacionesRepositorio = FakeRecomendacionesRepository(),
            preferencias = preferencias,
            personasRepositorio = FakePersonasRepository(),
            nube = FakeNubePlanRepository()
        )
        activarUiState(viewModel)
        advanceUntilIdle()

        viewModel.eliminarHabito(rutina1)
        viewModel.eliminarHabito(rutina2)
        advanceUntilIdle()

        assertTrue(preferencias.progresoActual.personasOrganizadasIds.isEmpty())
        val espirituAyni = viewModel.uiState.value.hitos.first { it.id == "espiritu_ayni" }
        assertFalse(espirituAyni.completado)
    }

    @Test
    fun agregarHabito_guardaEnRoomYSubeALaNube() = runTest(dispatcher) {
        val fakeNube = FakeNubePlanRepository()
        val viewModel = PlanViewModel(
            habitosRepositorio = FakeHabitosRepository(),
            recomendacionesRepositorio = FakeRecomendacionesRepository(),
            preferencias = FakePreferenciasPlan(personaInicial = 1L),
            personasRepositorio = FakePersonasRepository(),
            nube = fakeNube
        )
        activarUiState(viewModel)
        advanceUntilIdle()

        val habito = rutinaConPasos(999L)
        viewModel.agregarHabito(habito)
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.planSeleccionado?.habitos?.size)
        assertEquals(1, fakeNube.habitosSubidos.size)
        assertEquals(habito.id, fakeNube.habitosSubidos.first().id)
    }

    @Test
    fun siNubeFalla_habitoSigueInRoomYAvisoNubeTieneMensaje() = runTest(dispatcher) {
        val fakeNube = FakeNubePlanRepository(debeFallar = true)
        val viewModel = PlanViewModel(
            habitosRepositorio = FakeHabitosRepository(),
            recomendacionesRepositorio = FakeRecomendacionesRepository(),
            preferencias = FakePreferenciasPlan(personaInicial = 1L),
            personasRepositorio = FakePersonasRepository(),
            nube = fakeNube
        )
        activarUiState(viewModel)
        advanceUntilIdle()

        val habito = rutinaConPasos(888L)
        viewModel.agregarHabito(habito)
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.planSeleccionado?.habitos?.size)
        assertEquals("Guardado en el teléfono. No se pudo copiar a la nube.", viewModel.avisoNube.value)
    }

    @Test
    fun eliminarHabito_llamaALaNubeYDeshacerVuelveASubirElMismoId() = runTest(dispatcher) {
        val habito = rutinaConPasos(777L)
        val plan = PlanCuidado(1L, 1L, "Plan de Rosa", LocalDate.of(2026, 12, 1), listOf(habito))
        val fakeNube = FakeNubePlanRepository()
        val viewModel = PlanViewModel(
            habitosRepositorio = FakeHabitosRepository(listOf(plan)),
            recomendacionesRepositorio = FakeRecomendacionesRepository(),
            preferencias = FakePreferenciasPlan(personaInicial = 1L),
            personasRepositorio = FakePersonasRepository(),
            nube = fakeNube
        )
        activarUiState(viewModel)
        advanceUntilIdle()

        viewModel.eliminarHabito(habito)
        advanceUntilIdle()

        assertTrue(fakeNube.habitosEliminados.contains(777L))
        assertTrue(viewModel.uiState.value.planSeleccionado?.habitos.orEmpty().isEmpty())

        viewModel.deshacerEliminacion()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.planSeleccionado?.habitos?.size)
        assertTrue(fakeNube.habitosSubidos.any { it.id == 777L })
    }

    @Test
    fun traerDeLaNube_guardaEnRoomYNoCambiaProgresoEspirituAyni() = runTest(dispatcher) {
        val habitoNube = rutinaConPasos(666L)
        val fakeNube = FakeNubePlanRepository(habitosParaDescargar = listOf(habitoNube))
        val preferencias = FakePreferenciasPlan(personaInicial = 1L)
        val viewModel = PlanViewModel(
            habitosRepositorio = FakeHabitosRepository(),
            recomendacionesRepositorio = FakeRecomendacionesRepository(),
            preferencias = preferencias,
            personasRepositorio = FakePersonasRepository(),
            nube = fakeNube
        )
        activarUiState(viewModel)
        advanceUntilIdle()

        viewModel.traerDeLaNube()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.planSeleccionado?.habitos?.size)
        assertEquals("Se trajeron 1 hábitos de la nube.", viewModel.avisoNube.value)
        assertTrue(preferencias.progresoActual.personasOrganizadasIds.isEmpty())
        val espirituAyni = viewModel.uiState.value.hitos.first { it.id == "espiritu_ayni" }
        assertFalse(espirituAyni.completado)
    }

    @Test
    fun traerDeLaNube_siFallanLosPasos_rutinaLocalConservaSusPasos() = runTest(dispatcher) {
        val rutinaLocal = rutinaConPasos(id = 102L)
        val plan = PlanCuidado(1L, 1L, "Plan de Rosa", LocalDate.of(2026, 12, 1), listOf(rutinaLocal))
        val api = NubePlanRepositoryImplTest.FakePlanNubeApi(
            habitos = listOf(NubePlanRepositoryImplTest.habitoNube(id = 102L)),
            fallarPasos = true
        )
        val viewModel = PlanViewModel(
            habitosRepositorio = FakeHabitosRepository(listOf(plan)),
            recomendacionesRepositorio = FakeRecomendacionesRepository(),
            preferencias = FakePreferenciasPlan(personaInicial = 1L),
            personasRepositorio = FakePersonasRepository(),
            nube = NubePlanRepositoryImpl(api, NubePlanRepositoryImplTest.FakePlanDao())
        )
        activarUiState(viewModel)
        advanceUntilIdle()

        viewModel.traerDeLaNube()
        advanceUntilIdle()

        val rutina = viewModel.uiState.value.planSeleccionado?.habitos?.single() as HabitoRutina
        assertEquals(rutinaLocal.pasos, rutina.pasos)
        assertEquals("Sin conexión. Revisa tu internet e inténtalo de nuevo.", viewModel.avisoNube.value)
    }

    @Test
    fun traerDeLaNube_llamadoDosVeces_descargaUnaSolaVez() = runTest(dispatcher) {
        val puerta = CompletableDeferred<Unit>()
        val fakeNube = FakeNubePlanRepository(
            habitosParaDescargar = listOf(rutinaConPasos(555L)),
            puertaDescarga = puerta
        )
        val viewModel = PlanViewModel(
            habitosRepositorio = FakeHabitosRepository(),
            recomendacionesRepositorio = FakeRecomendacionesRepository(),
            preferencias = FakePreferenciasPlan(personaInicial = 1L),
            personasRepositorio = FakePersonasRepository(),
            nube = fakeNube
        )
        activarUiState(viewModel)
        advanceUntilIdle()

        viewModel.traerDeLaNube()
        viewModel.traerDeLaNube()
        advanceUntilIdle()
        puerta.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, fakeNube.descargas)
        assertEquals(1, viewModel.uiState.value.planSeleccionado?.habitos?.size)

        // Cuando termina, se puede volver a descargar.
        viewModel.traerDeLaNube()
        advanceUntilIdle()
        assertEquals(2, fakeNube.descargas)
    }

    @Test
    fun traerDeLaNube_conHabitoInvalido_avisaYNoCambiaRoom() = runTest(dispatcher) {
        val rutinaLocal = rutinaConPasos(id = 102L)
        val plan = PlanCuidado(1L, 1L, "Plan de Rosa", LocalDate.of(2026, 12, 1), listOf(rutinaLocal))
        val api = NubePlanRepositoryImplTest.FakePlanNubeApi(
            habitos = listOf(
                NubePlanRepositoryImplTest.habitoNube(id = 102L),
                NubePlanRepositoryImplTest.habitoNube(id = 103L, tipo = "OTRO")
            )
        )
        val viewModel = PlanViewModel(
            habitosRepositorio = FakeHabitosRepository(listOf(plan)),
            recomendacionesRepositorio = FakeRecomendacionesRepository(),
            preferencias = FakePreferenciasPlan(personaInicial = 1L),
            personasRepositorio = FakePersonasRepository(),
            nube = NubePlanRepositoryImpl(api, NubePlanRepositoryImplTest.FakePlanDao())
        )
        activarUiState(viewModel)
        advanceUntilIdle()

        viewModel.traerDeLaNube()
        advanceUntilIdle()

        assertEquals(listOf(rutinaLocal), viewModel.uiState.value.planSeleccionado?.habitos)
        assertEquals("Los datos de la nube no son válidos.", viewModel.avisoNube.value)
    }
}
