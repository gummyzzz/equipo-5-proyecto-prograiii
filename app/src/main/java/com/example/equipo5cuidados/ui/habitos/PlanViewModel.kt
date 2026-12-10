package com.example.equipo5cuidados.ui.habitos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.equipo5cuidados.BuildConfig
import com.example.equipo5cuidados.data.HabitosRepository
import com.example.equipo5cuidados.data.HabitosRepositoryImpl
import com.example.equipo5cuidados.data.NubePlanRepository
import com.example.equipo5cuidados.data.NubePlanRepositoryImpl
import com.example.equipo5cuidados.data.RecomendacionesRepository
import com.example.equipo5cuidados.data.RecomendacionesRepositoryImpl
import com.example.equipo5cuidados.data.datastore.PreferenciasPersonas
import com.example.equipo5cuidados.data.datastore.PreferenciasPlan
import com.example.equipo5cuidados.data.datastore.PreferenciasPlanRepository
import com.example.equipo5cuidados.data.datastore.ProgresoPlanPreferencias
import com.example.equipo5cuidados.data.local.AppDatabase
import com.example.equipo5cuidados.data.remote.PersonasNubeApiService
import com.example.equipo5cuidados.data.remote.PlanNubeApiService
import com.example.equipo5cuidados.data.remote.RetrofitClient
import com.example.equipo5cuidados.data.repository.PersonasRepository
import com.example.equipo5cuidados.data.repository.PersonasRepositoryImpl
import com.example.equipo5cuidados.model.Habito
import com.example.equipo5cuidados.model.Recomendacion
import com.example.equipo5cuidados.util.Resultado
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * ViewModel de la pantalla Plan (área 2), patrón MVVM.
 *
 * Recibe sus dependencias por **constructor**: todas como **interfaces** (principio D de SOLID),
 * incluidos los repositorios y [PreferenciasPlanRepository].
 * No es AndroidViewModel: se crea con [Factory], que arma las implementaciones reales.
 *
 * Flujo de datos:
 * - Room (planes, hábitos, recomendaciones) → repositorios → [uiState] → pantalla.
 * - Room (personas cuidadas del área 1) → [PersonasRepository] → [personas] → [uiState] → pantalla.
 *   El área 2 solo lee personas; lo único que escribe es la siembra inicial (ver `init`).
 * - DataStore (persona seleccionada, mostrar inactivos, hitos y lectura) → [uiState] → pantalla.
 * - La pantalla llama a las funciones públicas; estas escriben en Room o DataStore y los Flows
 *   avisan del cambio automáticamente.
 */
class PlanViewModel(
    private val habitosRepositorio: HabitosRepository,
    private val recomendacionesRepositorio: RecomendacionesRepository,
    private val preferencias: PreferenciasPlanRepository,
    private val personasRepositorio: PersonasRepository,
    private val nube: NubePlanRepository
) : ViewModel() {

    /**
     * Personas cuidadas leídas de Room (área 1) y convertidas a [PersonaDelPlan].
     * Los ids de "cuidado por" se cambian por nombres buscando en la misma lista.
     */
    private val personas: Flow<List<PersonaDelPlan>> =
        personasRepositorio.observarPersonas().map { lista ->
            lista.mapNotNull { p -> p.aPersonaDelPlan { id -> lista.find { it.id == id } } }
        }

    private data class EstadoLocalPlan(
        val cargando: Boolean,
        val error: String?,
        val textoBusqueda: String,
        val progreso: ProgresoPlanPreferencias,
        val personas: List<PersonaDelPlan>
    )

    // Estado propio del ViewModel (lo que no viene de Room ni de DataStore).
    private val cargando = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)
    private val textoBusqueda = MutableStateFlow("")
    private val _detalle = MutableStateFlow<EstadoDetalle?>(null)

    /** Aviso de sincronización con la nube (por ejemplo, si falla la red). */
    private val _avisoNube = MutableStateFlow<String?>(null)
    val avisoNube: StateFlow<String?> = _avisoNube.asStateFlow()

    /** Limpia el aviso de la nube cuando la pantalla ya lo mostró. */
    fun avisoNubeMostrado() {
        _avisoNube.value = null
    }

    /**
     * Ejecuta el [bloque] que copia un cambio en la nube.
     *
     * Room ya guardó el cambio antes de llamar a esta función: la nube es solo una copia.
     * Si la copia falla, no se deshace nada en el teléfono; solo se deja un aviso en [avisoNube].
     */
    private suspend fun copiarEnNube(bloque: suspend () -> Resultado<Unit>) {
        val resultado = bloque()
        if (resultado is Resultado.Error) {
            _avisoNube.value = "Guardado en el teléfono. No se pudo copiar a la nube."
        }
    }

    /** `true` mientras [traerDeLaNube] está descargando. */
    private val descargandoNube = MutableStateFlow(false)

    /**
     * Descarga los hábitos desde la nube y los guarda en Room.
     * Si ya hay una descarga en curso, no hace nada (evita llamadas dobles).
     * Solo guarda si la descarga salió completa; si falla, no toca lo que hay en el teléfono
     * y deja el mensaje en [avisoNube].
     */
    fun traerDeLaNube() {
        if (descargandoNube.value) return
        val persona = uiState.value.personaActual ?: return
        // Se marca antes de lanzar la corrutina para que un segundo toque inmediato ya lo vea.
        descargandoNube.value = true
        viewModelScope.launch {
            try {
                val planId = habitosRepositorio.obtenerOCrearPlan(persona.id, persona.nombre)
                when (val resultado = nube.descargarHabitos(planId)) {
                    is Resultado.Exito -> {
                        val habitosDescargados = resultado.datos
                        for (h in habitosDescargados) {
                            habitosRepositorio.agregarHabito(planId, h)
                        }
                        _avisoNube.value = "Se trajeron ${habitosDescargados.size} hábitos de la nube."
                    }
                    is Resultado.Error -> {
                        _avisoNube.value = resultado.mensaje
                    }
                }
            } finally {
                descargandoNube.value = false
            }
        }
    }

    /** Descarga del detalle en curso; se cancela si se cierra o se abre otro detalle. */
    private var trabajoDetalle: Job? = null

    /**
     * Último hábito borrado, para poder deshacer. Vive **solo en memoria**: es algo de unos
     * segundos (lo que dura la Snackbar), por eso no se guarda en Room ni en DataStore.
     */
    private val _ultimoEliminado = MutableStateFlow<HabitoEliminado?>(null)

    /** Hábito que se puede recuperar con "Deshacer", o null si no hay ninguno. */
    val ultimoEliminado: StateFlow<HabitoEliminado?> = _ultimoEliminado.asStateFlow()

    /**
     * Cuántas veces se deshizo un borrado. La pantalla lo usa como key del estado de
     * deslizamiento de cada tarjeta: al cambiar, el estado se crea de nuevo en "Settled".
     * Así, si el hábito vuelve con el mismo id, la tarjeta no reaparece corrida ni invisible.
     */
    private val _restauraciones = MutableStateFlow(0)

    /** Contador de "Deshacer" (ver [_restauraciones]). */
    val restauraciones: StateFlow<Int> = _restauraciones.asStateFlow()

    /** Borrado en curso; "Deshacer" espera a que termine para no volver a guardar antes de borrar. */
    private var trabajoEliminar: Job? = null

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
            combine(
                cargando, error, textoBusqueda, preferencias.progreso, personas
            ) { estaCargando, mensaje, texto, progreso, listaPersonas ->
                EstadoLocalPlan(estaCargando, mensaje, texto, progreso, listaPersonas)
            }
        ) { planes, recomendaciones, persona, inactivos, local ->
            val personas = local.personas
            // La persona guardada se usa aunque no tenga plan; si ya no es una persona
            // cuidada (o nunca se eligió una), se muestra la primera.
            val personaValida = persona?.takeIf { id -> personas.any { it.id == id } }
            val delDia = if (local.textoBusqueda.isBlank()) {
                elegirRecomendacionDelDia(recomendaciones, LocalDate.now())
            } else {
                null
            }
            PlanUiState(
                personas = personas,
                planes = planes,
                personaSeleccionada = personaValida ?: personas.firstOrNull()?.id,
                recomendaciones = recomendaciones,
                textoBusqueda = local.textoBusqueda,
                recomendacionDelDia = delDia,
                recomendacionesLeidas = local.progreso.recomendacionesLeidas,
                recomendacionesGuardadas = local.progreso.recomendacionesGuardadas,
                hitos = calcularHitos(planes, local.progreso),
                cargando = local.cargando,
                error = local.error,
                mostrarInactivos = inactivos
            )
        }.stateIn(
            scope = viewModelScope,
            // Sigue escuchando 5 s después de salir de la pantalla (por ejemplo, al girar el teléfono).
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PlanUiState(cargando = true)
        )

    /**
     * Al crear el ViewModel:
     * - Siembra los hábitos de ejemplo si la tabla está vacía.
     * - Siembra las personas del área 1 con [PersonasRepository.sembrarSiVacio]. Hace falta
     *   porque la app abre en Hoy y el usuario puede entrar a Plan antes que a Personas
     *   (que es donde se sembraba); sin esto, el selector saldría vacío en una instalación nueva.
     *   Es idempotente: cuenta las personas antes de insertar y, si ya hay alguna, no hace nada;
     *   así no importa que Personas también la llame.
     * - Pide las recomendaciones a la API para actualizar la caché.
     */
    init {
        viewModelScope.launch { personasRepositorio.sembrarSiVacio() }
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

    /** Marca o desmarca una recomendación como guardada para leer después. */
    fun alternarRecomendacionGuardada(id: String) {
        viewModelScope.launch { preferencias.alternarRecomendacionGuardada(id) }
    }

    /** Marca o desmarca una recomendación como ya leída. */
    fun alternarRecomendacionLeida(id: String) {
        viewModelScope.launch { preferencias.alternarRecomendacionLeida(id) }
    }

    /** Activa el [habito] si está desactivado, o lo desactiva si está activo. Se guarda en Room. */
    fun alternarActivo(habito: Habito) {
        val personaId = uiState.value.personaSeleccionada
        viewModelScope.launch {
            val nuevoEstado = !habito.activo
            habitosRepositorio.cambiarActivo(habito.id, nuevoEstado)
            if (personaId != null) registrarAvance(personaId, AccionPlan.CAMBIAR_ACTIVO)
            copiarEnNube { nube.cambiarActivo(habito.id, nuevoEstado) }
        }
    }

    /**
     * Anota en DataStore el avance de los hitos por una [accion] sobre el plan de [personaId].
     * Si la acción cuenta para "Espíritu Ayni" lo decide [organizaElPlan] (función pura y probada),
     * así la regla está en un solo lugar.
     */
    private suspend fun registrarAvance(personaId: Long, accion: AccionPlan) {
        when (accion) {
            AccionPlan.CREAR_HABITO -> preferencias.registrarHabitoCreado(personaId)
            AccionPlan.AGREGAR_RECOMENDACION -> preferencias.registrarRecomendacionAgregada(personaId)
            AccionPlan.CAMBIAR_ACTIVO, AccionPlan.ELIMINAR_HABITO -> {}
        }
        if (organizaElPlan(accion)) preferencias.registrarPersonaOrganizada(personaId)
    }

    /**
     * Guarda un [habito] nuevo (ya validado por el formulario) en el plan de la persona seleccionada.
     * Si la persona todavía no tiene plan, primero se crea.
     *
     * Las recomendaciones ya no se guardan directo: abren el mismo formulario ya lleno
     * ([datosDesdeRecomendacion]). Por eso este es el único punto de guardado, y [desdeRecomendacion]
     * solo decide qué hito avanza:
     * - `true`: "Cuidador informado" (agregó una recomendación al plan);
     * - `false`: "Primer paso" (creó un hábito desde cero).
     *
     * Además se copia en la nube; si eso falla, el hábito queda en el teléfono y solo se avisa.
     */
    fun agregarHabito(habito: Habito, desdeRecomendacion: Boolean = false) {
        val persona = uiState.value.personaActual ?: return
        viewModelScope.launch {
            val planId = habitosRepositorio.obtenerOCrearPlan(persona.id, persona.nombre)
            habitosRepositorio.agregarHabito(planId, habito)
            registrarAvance(
                persona.id,
                if (desdeRecomendacion) AccionPlan.AGREGAR_RECOMENDACION else AccionPlan.CREAR_HABITO
            )
            copiarEnNube { nube.subirHabito(persona.id, planId, habito) }
        }
    }

    /** Abre el detalle de la [recomendacion], lo pide a la API y la marca como leída si carga bien. */
    fun abrirDetalle(recomendacion: Recomendacion) {
        trabajoDetalle?.cancel()
        _detalle.value = EstadoDetalle.Cargando(recomendacion)
        trabajoDetalle = viewModelScope.launch {
            val resultado = recomendacionesRepositorio.obtenerDetalle(recomendacion.id)
            if (resultado is Resultado.Exito) {
                preferencias.marcarRecomendacionLeida(recomendacion.id)
            }
            _detalle.value = when (resultado) {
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

    /**
     * Borra el [habito] sin pedir confirmación: en su lugar, la pantalla muestra una Snackbar
     * con "Deshacer". Antes de borrar se guarda en memoria el hábito completo (con sus pasos)
     * y el id de su plan, que es lo que hace falta para volver a guardarlo igual.
     *
     * Solo se recuerda el último: si se borra otro, el anterior ya no se puede recuperar.
     *
     * Borrar no avanza ningún hito: `organizaElPlan(ELIMINAR_HABITO)` es false (si contara,
     * deslizar + "Deshacer" ganaría "Espíritu Ayni" sin organizar nada).
     *
     * Además se borra en la nube; si eso falla, el borrado en el teléfono se mantiene y solo se avisa.
     */
    fun eliminarHabito(habito: Habito) {
        val planId = uiState.value.planes
            .firstOrNull { plan -> plan.habitos.any { it.id == habito.id } }?.id ?: return
        _ultimoEliminado.value = HabitoEliminado(habito, planId)
        trabajoEliminar = viewModelScope.launch {
            habitosRepositorio.eliminarHabito(habito.id)
            copiarEnNube { nube.eliminarHabito(habito.id) }
        }
    }

    /**
     * Vuelve a guardar el último hábito borrado, con el **mismo id** y sus pasos.
     * No hace falta cambiar el repositorio: `agregarHabito` guarda con REPLACE, así que
     * reinsertar la misma fila deja el hábito exactamente como estaba.
     *
     * Además se vuelve a copiar en la nube; si eso falla, queda restaurado en el teléfono y solo se avisa.
     */
    fun deshacerEliminacion() {
        val eliminado = _ultimoEliminado.value ?: return
        _ultimoEliminado.value = null
        _restauraciones.update { it + 1 }
        val borrado = trabajoEliminar
        viewModelScope.launch {
            // Si el usuario toca Deshacer muy rápido, primero termina el borrado y luego se restaura.
            borrado?.join()
            habitosRepositorio.agregarHabito(eliminado.planId, eliminado.habito)
            val personaId = uiState.value.planes.find { it.id == eliminado.planId }?.personaId
                ?: uiState.value.personaSeleccionada
            if (personaId != null) {
                copiarEnNube { nube.subirHabito(personaId, eliminado.planId, eliminado.habito) }
            }
        }
    }

    /** La Snackbar se cerró sin tocar "Deshacer": el borrado queda definitivo. */
    fun olvidarEliminado() {
        _ultimoEliminado.value = null
    }

    /**
     * Descarga las recomendaciones de la API y actualiza la caché.
     * Si ya hay una descarga en curso, no hace nada (evita llamadas dobles).
     * Si falla, guarda el mensaje en `error`; la caché anterior se sigue viendo.
     *
     * Las recomendaciones no se copian en la nube: son solo una caché de MyHealthfinder.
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
         * las preferencias con DataStore y el `PersonasRepository` del área 1
         * (se crea una sola vez; se usa para observar las personas y para la siembra inicial).
         * Uso en la pantalla: `viewModel(factory = PlanViewModel.Factory)`.
         *
         * Además arma [NubePlanRepositoryImpl] para copiar el plan en la nube; si la nube falla, solo se avisa.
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
                    personasRepositorio = PersonasRepositoryImpl(
                        db.personaDao(),
                        PreferenciasPersonas(app),
                        RetrofitClient.geminiApi,
                        BuildConfig.GEMINI_API_KEY,
                        RetrofitClient.servicioNube(PersonasNubeApiService::class.java)
                    ),
                    nube = NubePlanRepositoryImpl(
                        RetrofitClient.servicioNube(PlanNubeApiService::class.java),
                        db.planDao()
                    )
                )
            }
        }
    }
}
