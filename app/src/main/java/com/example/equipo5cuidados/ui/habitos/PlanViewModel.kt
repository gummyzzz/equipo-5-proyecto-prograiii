package com.example.equipo5cuidados.ui.habitos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.equipo5cuidados.data.DatosPersonas
import com.example.equipo5cuidados.data.HabitosRepository
import com.example.equipo5cuidados.data.HabitosRepositoryImpl
import com.example.equipo5cuidados.data.RecomendacionesRepository
import com.example.equipo5cuidados.data.RecomendacionesRepositoryImpl
import com.example.equipo5cuidados.data.datastore.PreferenciasPlan
import com.example.equipo5cuidados.data.local.AppDatabase
import com.example.equipo5cuidados.data.remote.RetrofitClient
import com.example.equipo5cuidados.model.Habito
import com.example.equipo5cuidados.model.Recomendacion
import com.example.equipo5cuidados.util.Resultado
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel de la pantalla Plan (área 2), patrón MVVM.
 *
 * Recibe sus dependencias por **constructor**: los repositorios como **interfaces**
 * (principio D de SOLID) y las [PreferenciasPlan] de DataStore.
 * No es AndroidViewModel: se crea con [Factory], que arma las implementaciones reales.
 *
 * Flujo de datos:
 * - Room (planes, hábitos, recomendaciones) → repositorios → [uiState] → pantalla.
 * - DataStore (persona seleccionada, mostrar inactivos) → [uiState] → pantalla.
 * - La pantalla llama a las funciones públicas; estas escriben en Room y Room avisa
 *   del cambio por su Flow. Por eso no hay que actualizar la lista "a mano".
 */
class PlanViewModel(
    private val habitosRepositorio: HabitosRepository,
    private val recomendacionesRepositorio: RecomendacionesRepository,
    private val preferencias: PreferenciasPlan,
    private val personas: List<PersonaDelPlan>
) : ViewModel() {

    // Estado propio del ViewModel (lo que no viene de Room ni de DataStore).
    private val cargando = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)
    private val textoBusqueda = MutableStateFlow("")
    private val _detalle = MutableStateFlow<EstadoDetalle?>(null)

    /** Descarga del detalle en curso; se cancela si se cierra o se abre otro detalle. */
    private var trabajoDetalle: Job? = null

    /**
     * Detalle de la recomendación abierta, o null si no hay ninguno abierto.
     * Va aparte de [uiState] porque no viene de Room: se pide en línea cada vez.
     */
    val detalle: StateFlow<EstadoDetalle?> = _detalle.asStateFlow()

    /** Estado de la pantalla, siempre actualizado. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<PlanUiState> =
        combine(
            habitosRepositorio.observarPlanes(),
            textoBusqueda.flatMapLatest { recomendacionesRepositorio.buscarRecomendaciones(it) },
            preferencias.personaSeleccionada,
            preferencias.mostrarInactivos,
            combine(cargando, error, textoBusqueda) { estaCargando, mensaje, texto ->
                Triple(estaCargando, mensaje, texto)
            }
        ) { planes, recomendaciones, persona, inactivos, (estaCargando, mensaje, texto) ->
            // La persona guardada se usa aunque no tenga plan; si ya no es una persona
            // cuidada (o nunca se eligió una), se muestra la primera.
            val personaValida = persona?.takeIf { id -> personas.any { it.id == id } }
            PlanUiState(
                personas = personas,
                planes = planes,
                personaSeleccionada = personaValida ?: personas.firstOrNull()?.id,
                recomendaciones = recomendaciones,
                textoBusqueda = texto,
                cargando = estaCargando,
                error = mensaje,
                mostrarInactivos = inactivos
            )
        }.stateIn(
            scope = viewModelScope,
            // Sigue escuchando 5 s después de salir de la pantalla (por ejemplo, al girar el teléfono).
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PlanUiState(cargando = true)
        )

    init {
        viewModelScope.launch { habitosRepositorio.sembrarSiVacio() }
        actualizarRecomendaciones()
    }

    /** Cambia la persona cuyo plan se muestra y la guarda en DataStore (se recuerda al reabrir). */
    fun seleccionarPersona(id: Long) {
        viewModelScope.launch { preferencias.guardarPersona(id) }
    }

    /** Muestra u oculta los hábitos desactivados y lo guarda en DataStore. */
    fun cambiarMostrarInactivos(mostrar: Boolean) {
        viewModelScope.launch { preferencias.cambiarMostrarInactivos(mostrar) }
    }

    /** Filtra las recomendaciones guardadas por [texto] (sin usar internet). */
    fun buscar(texto: String) {
        textoBusqueda.value = texto
    }

    /** Activa el [habito] si está desactivado, o lo desactiva si está activo. Se guarda en Room. */
    fun alternarActivo(habito: Habito) {
        viewModelScope.launch {
            habitosRepositorio.cambiarActivo(habito.id, !habito.activo)
        }
    }

    /**
     * Agrega la [recomendacion] como hábito de rutina al plan de la persona seleccionada.
     * Si la persona todavía no tiene plan, primero se crea.
     */
    fun agregarDesdeRecomendacion(recomendacion: Recomendacion) {
        val persona = uiState.value.personaActual ?: return
        viewModelScope.launch {
            val planId = habitosRepositorio.obtenerOCrearPlan(persona.id, persona.nombre)
            habitosRepositorio.agregarDesdeRecomendacion(planId, recomendacion)
        }
    }

    /**
     * Guarda un [habito] nuevo (ya validado por el formulario) en el plan de la persona seleccionada.
     * Si la persona todavía no tiene plan, primero se crea.
     */
    fun agregarHabito(habito: Habito) {
        val persona = uiState.value.personaActual ?: return
        viewModelScope.launch {
            val planId = habitosRepositorio.obtenerOCrearPlan(persona.id, persona.nombre)
            habitosRepositorio.agregarHabito(planId, habito)
        }
    }

    /** Abre el detalle de la [recomendacion] y lo pide a la API. */
    fun abrirDetalle(recomendacion: Recomendacion) {
        trabajoDetalle?.cancel()
        _detalle.value = EstadoDetalle.Cargando(recomendacion)
        trabajoDetalle = viewModelScope.launch {
            _detalle.value = when (val resultado = recomendacionesRepositorio.obtenerDetalle(recomendacion.id)) {
                is Resultado.Exito -> EstadoDetalle.Listo(recomendacion, resultado.datos)
                is Resultado.Error -> EstadoDetalle.Error(recomendacion, resultado.mensaje)
            }
        }
    }

    /** Vuelve a pedir el detalle abierto (botón Reintentar). */
    fun reintentarDetalle() {
        _detalle.value?.let { abrirDetalle(it.recomendacion) }
    }

    /** Cierra el detalle y cancela la descarga si sigue en curso. */
    fun cerrarDetalle() {
        trabajoDetalle?.cancel()
        _detalle.value = null
    }

    /** Borra el hábito [habitoId] (la pantalla ya pidió confirmación). */
    fun eliminarHabito(habitoId: Long) {
        viewModelScope.launch {
            habitosRepositorio.eliminarHabito(habitoId)
        }
    }

    /**
     * Descarga las recomendaciones de la API y actualiza la caché.
     * Si ya hay una descarga en curso, no hace nada (evita llamadas dobles).
     * Si falla, guarda el mensaje en `error`; la caché anterior se sigue viendo.
     */
    fun actualizarRecomendaciones() {
        if (cargando.value) return
        viewModelScope.launch {
            cargando.value = true
            error.value = null
            val resultado = recomendacionesRepositorio.actualizar()
            if (resultado is Resultado.Error) error.value = resultado.mensaje
            cargando.value = false
        }
    }

    companion object {
        /**
         * Fábrica del ViewModel: arma los repositorios reales con Room y Retrofit,
         * las preferencias con DataStore y la lista de personas cuidadas leyendo
         * `DatosPersonas` (área 1, solo lectura).
         * Uso en la pantalla: `viewModel(factory = PlanViewModel.Factory)`.
         */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                val db = AppDatabase.obtener(app)
                PlanViewModel(
                    habitosRepositorio = HabitosRepositoryImpl(db.planDao(), db.habitoDao()),
                    recomendacionesRepositorio = RecomendacionesRepositoryImpl(
                        RetrofitClient.myHealthfinderApi,
                        db.recomendacionDao()
                    ),
                    preferencias = PreferenciasPlan(app),
                    personas = DatosPersonas.personasCuidadas().mapNotNull {
                        it.aPersonaDelPlan(DatosPersonas::buscar)
                    }
                )
            }
        }
    }
}
