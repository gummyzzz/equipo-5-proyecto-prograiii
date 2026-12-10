package com.example.equipo5cuidados.ui.agenda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.equipo5cuidados.BuildConfig
import com.example.equipo5cuidados.data.*
import com.example.equipo5cuidados.data.datastore.PreferenciasPersonas
import com.example.equipo5cuidados.data.local.AgendaDatabase
import com.example.equipo5cuidados.data.local.AppDatabase
import com.example.equipo5cuidados.data.remote.RetrofitClient
import com.example.equipo5cuidados.data.repository.PersonasRepository
import com.example.equipo5cuidados.data.repository.PersonasRepositoryImpl
import com.example.equipo5cuidados.model.*
import com.example.equipo5cuidados.util.Resultado
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

data class HoyUiState(
    val ahora: LocalDateTime = LocalDateTime.now(),
    val eventos: List<EventoAgenda> = emptyList(),
    val personas: List<Persona> = emptyList(),
    val registros: Map<String, RegistroAgenda> = emptyMap(),
    val cargando: Boolean = true,
    val error: String? = null
)

data class HistorialHoyUiState(
    val fecha: LocalDate,
    val personaId: Long? = null,
    val personas: Map<Long, String> = emptyMap(),
    val registros: List<RegistroAgenda> = emptyList(),
    val cargando: Boolean = true,
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class HoyViewModel(
    private val agenda: AgendaRepository,
    private val habitos: HabitosRepository,
    private val personas: PersonasRepository
) : ViewModel() {
    private val reloj = flow {
        while (true) {
            emit(LocalDateTime.now())
            delay(15_000)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LocalDateTime.now())

    private val pospuestos = MutableStateFlow<Map<String, LocalDateTime>>(emptyMap())
    private val error = MutableStateFlow<String?>(null)
    private val guardando = mutableSetOf<String>()
    private val cuidador = personas.observarCuidadorActivo()
        .map { it?.takeIf { persona -> persona.cuidador?.activo == true } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val agendaDelDia = reloj.map { it.toLocalDate() }.distinctUntilChanged()
        .flatMapLatest { fecha ->
            combine(habitos.observarPlanes(), agenda.observarRegistros(fecha)) { planes, registros ->
                Triple(fecha, DatosAgenda.generarHoy(planes, fecha), registros.associateBy { it.clave })
            }
        }

    val uiState = combine(
        reloj, agendaDelDia, personas.observarPersonas(), pospuestos, error
    ) { ahora, (fecha, eventos, registros), perfiles, horas, mensaje ->
        val cuidadas = perfiles.filter { it.esPersonaCuidada() }
        val ids = cuidadas.mapTo(mutableSetOf()) { it.id }
        val cargando = fecha != ahora.toLocalDate()
        val visibles = if (cargando) emptyList() else eventos.filter { it.personaId in ids }.map { evento ->
            val registro = registros[evento.clave]?.registro
            val hora = horas[evento.clave]
            when {
                registro != null -> evento.registrar(registro)
                hora != null -> evento.posponer(hora)
                else -> evento
            }
        }
        HoyUiState(ahora, visibles, cuidadas, registros, cargando, mensaje)
    }.catch {
        emit(HoyUiState(cargando = false, error = "No se pudo cargar la agenda."))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HoyUiState())

    private val fechaHistorial = MutableStateFlow(LocalDate.now().minusDays(1))
    private val personaHistorial = MutableStateFlow<Long?>(null)
    private val historialPorFecha = fechaHistorial.flatMapLatest { fecha ->
        agenda.observarRegistros(fecha).map { filas ->
            HistorialHoyUiState(
                fecha = fecha,
                personas = filas.associate { it.personaId to it.nombrePersona },
                registros = filas,
                cargando = false
            )
        }.onStart { emit(HistorialHoyUiState(fecha)) }
            .catch { emit(HistorialHoyUiState(fecha, cargando = false, error = "No se pudo consultar el historial.")) }
    }
    val historial = combine(historialPorFecha, personaHistorial) { dia, persona ->
        dia.copy(personaId = persona, registros = dia.registros.filter { persona == null || it.personaId == persona })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistorialHoyUiState(fechaHistorial.value))

    private val _cargandoNube = MutableStateFlow(false)

    /** true mientras se traen registros de SQLite Cloud (la pantalla muestra un indicador). */
    val cargandoNube: StateFlow<Boolean> = _cargandoNube.asStateFlow()

    private val _mensajeNube = MutableStateFlow<String?>(null)

    /** Resultado de la última descarga de la nube para mostrar en una Snackbar, o null. */
    val mensajeNube: StateFlow<String?> = _mensajeNube.asStateFlow()

    /**
     * Trae los registros de SQLite Cloud y deja el resultado en [mensajeNube].
     * Si ya hay una descarga en curso, no hace nada (evita llamadas dobles).
     */
    fun traerDeLaNube() {
        if (_cargandoNube.value) return
        // Se marca antes de lanzar la corrutina para que un segundo toque inmediato ya lo vea.
        _cargandoNube.value = true
        viewModelScope.launch {
            try {
                _mensajeNube.value = when (val resultado = agenda.traerDeLaNube()) {
                    is Resultado.Exito -> "Se trajeron ${resultado.datos} registros de la nube."
                    is Resultado.Error -> resultado.mensaje
                }
            } finally {
                _cargandoNube.value = false
            }
        }
    }

    /** Borra [mensajeNube] cuando la pantalla ya lo mostró. */
    fun limpiarMensajeNube() {
        _mensajeNube.value = null
    }

    init {
        ejecutar("No se pudieron preparar las personas.", personas::sembrarSiVacio)
        ejecutar("No se pudieron preparar los planes.", habitos::sembrarSiVacio)
    }

    fun seleccionarFechaHistorial(fecha: LocalDate) {
        if (!fecha.isAfter(LocalDate.now())) fechaHistorial.value = fecha
    }

    fun seleccionarPersonaHistorial(id: Long?) {
        personaHistorial.value = id
    }

    fun registrar(evento: EventoAgenda, valor: ValorRegistrado? = null, porPersonaCuidada: Boolean = false) {
        guardar(evento, ResultadoRegistro.REALIZADO, valor, porPersonaCuidada)
    }

    fun omitir(evento: EventoAgenda) {
        guardar(evento, ResultadoRegistro.OMITIDO, null, false)
    }

    fun posponer(evento: EventoAgenda) {
        val actual = pendiente(evento) ?: return
        pospuestos.update { horas ->
            val base = horas[actual.clave] ?: actual.horaVigente()
            horas.filterValues { it.toLocalDate() >= LocalDate.now() } +
                (actual.clave to maxOf(base, LocalDateTime.now()).plusMinutes(30))
        }
    }

    private fun pendiente(evento: EventoAgenda): EventoAgenda? =
        uiState.value.eventos.firstOrNull {
            it.clave == evento.clave && it.registro == null && it.clave !in guardando &&
                it.fechaHoraPrevista.toLocalDate() == LocalDate.now()
        }

    private fun guardar(
        evento: EventoAgenda,
        resultado: ResultadoRegistro,
        valor: ValorRegistrado?,
        porPersonaCuidada: Boolean
    ) {
        val actual = pendiente(evento) ?: return
        if (resultado == ResultadoRegistro.REALIZADO &&
            (actual.habito is HabitoMedicamento || valor?.numero?.isFinite() == false ||
                !actual.habito.aceptaValor(valor))
        ) {
            error.value = "El valor no es válido para este registro."
            return
        }
        val persona = uiState.value.personas.firstOrNull { it.id == actual.personaId } ?: return
        val responsable = if (porPersonaCuidada) null else cuidador.value
        if (!porPersonaCuidada && responsable == null) {
            error.value = "Selecciona un cuidador activo en Personas."
            return
        }

        error.value = null
        guardando += actual.clave
        ejecutar("No se pudo guardar el registro.") {
            try {
                agenda.guardarRegistro(
                    RegistroAgenda(
                        clave = actual.clave,
                        habitoId = actual.habito.id,
                        personaId = actual.personaId,
                        fechaHoraPrevista = actual.fechaHoraPrevista,
                        titulo = actual.habito.titulo,
                        unidad = (actual.habito as? HabitoMedicion)?.unidad,
                        nombrePersona = persona.nombre,
                        nombreCuidador = responsable?.nombre,
                        registro = RegistroActividad(
                            id = 0L,
                            fechaHoraReal = LocalDateTime.now(),
                            resultado = resultado,
                            origen = if (porPersonaCuidada) OrigenRegistro.PERSONA_CUIDADA else OrigenRegistro.CUIDADOR,
                            cuidadorId = responsable?.id,
                            observacion = "",
                            avisoPrevioConfirmado = false,
                            valor = valor
                        )
                    )
                )
                pospuestos.update { it - actual.clave }
            } finally {
                guardando -= actual.clave
            }
        }
    }

    private fun ejecutar(mensajeError: String, trabajo: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                trabajo()
            } catch (cancelada: CancellationException) {
                throw cancelada
            } catch (_: Exception) {
                error.value = mensajeError
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = AppDatabase.obtener(app)
                HoyViewModel(
                    AgendaRepositoryImpl(AgendaDatabase.obtener(app).registroActividadDao()),
                    HabitosRepositoryImpl(db.planDao(), db.habitoDao()),
                    PersonasRepositoryImpl(db.personaDao(), PreferenciasPersonas(app), RetrofitClient.geminiApi,
                        BuildConfig.GEMINI_API_KEY)
                )
            }
        }
    }
}
