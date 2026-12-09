package com.example.equipo5cuidados.ui.habitos

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.equipo5cuidados.R
import com.example.equipo5cuidados.data.DatosHabitos
import com.example.equipo5cuidados.data.DatosPersonas
import com.example.equipo5cuidados.data.nombrePlanPara
import com.example.equipo5cuidados.model.Habito
import com.example.equipo5cuidados.model.Recomendacion
import com.example.equipo5cuidados.model.TipoHabito
import com.example.equipo5cuidados.ui.theme.Equipo5cuidadosTheme
import java.time.LocalDate

/** Filtros locales en la pestaña Recomendaciones. */
private enum class FiltroRecomendacion { TODAS, GUARDADAS, SIN_LEER }

/**
 * Pantalla PLAN (área 2). La llama MainActivity con `PlanScreen(modifier)`.
 *
 * Obtiene el [PlanViewModel] con su Factory, lee el `uiState` y se lo pasa a [PlanContenido].
 * Separarlas permite tener una vista previa sin ViewModel ni base de datos.
 *
 * Navegación interna con estado (sin librería de navegación):
 * - `datosFormulario`: si no es null, se muestra el formulario con esos datos iniciales
 *   (vacío para "Nuevo hábito", o lleno con [datosDesdeRecomendacion] para "Agregar recomendación");
 * - `formularioDesdeRecomendacion`: recuerda de dónde vino, para que el ViewModel avance el hito correcto;
 * - `detalle` (del ViewModel): lista ↔ detalle de una recomendación.
 * El botón Atrás del teléfono cierra el formulario o el detalle.
 */
@Composable
fun PlanScreen(
    modifier: Modifier = Modifier,
    viewModel: PlanViewModel = viewModel(factory = PlanViewModel.Factory)
) {
    // collectAsStateWithLifecycle: deja de escuchar cuando la app pasa a segundo plano.
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val detalle by viewModel.detalle.collectAsStateWithLifecycle()
    val ultimoEliminado by viewModel.ultimoEliminado.collectAsStateWithLifecycle()
    val restauraciones by viewModel.restauraciones.collectAsStateWithLifecycle()
    val avisoNube by viewModel.avisoNube.collectAsStateWithLifecycle()
    // FormularioHabitoDatos es Serializable: rememberSaveable lo conserva si se gira el teléfono.
    var datosFormulario by rememberSaveable { mutableStateOf<FormularioHabitoDatos?>(null) }
    var formularioDesdeRecomendacion by rememberSaveable { mutableStateOf(false) }
    val plan = estado.planSeleccionado
    val persona = estado.personaActual

    /** Abre el formulario lleno con la [recomendacion] (en vez de guardarla directo). */
    fun abrirFormularioDesde(recomendacion: Recomendacion) {
        datosFormulario = datosDesdeRecomendacion(recomendacion)
        formularioDesdeRecomendacion = true
    }

    fun cerrarFormulario() {
        datosFormulario = null
        formularioDesdeRecomendacion = false
    }

    val detalleAbierto = detalle
    if (detalleAbierto != null) {
        BackHandler { viewModel.cerrarDetalle() }
        val recomendacion = detalleAbierto.recomendacion
        DetalleRecomendacionScreen(
            estado = detalleAbierto,
            yaAgregada = plan?.habitos.orEmpty().any { it.titulo == recomendacion.titulo },
            // Se cierra el detalle y se abre el formulario ya lleno con la recomendación.
            onAgregar = {
                viewModel.cerrarDetalle()
                abrirFormularioDesde(recomendacion)
            },
            onReintentar = viewModel::reintentarDetalle,
            onVolver = viewModel::cerrarDetalle,
            guardada = recomendacion.id in estado.recomendacionesGuardadas,
            onAlternarGuardada = { viewModel.alternarRecomendacionGuardada(recomendacion.id) },
            modifier = modifier
        )
        return
    }

    // El formulario se abre aunque la persona no tenga plan: se crea al guardar.
    val datosIniciales = datosFormulario
    if (datosIniciales != null && persona != null) {
        BackHandler { cerrarFormulario() }
        FormularioHabitoScreen(
            nombrePlan = plan?.nombre ?: nombrePlanPara(persona.nombre),
            titulo = if (formularioDesdeRecomendacion) "Agregar recomendación" else "Nuevo hábito",
            datosIniciales = datosIniciales,
            onGuardar = { habito ->
                viewModel.agregarHabito(habito, desdeRecomendacion = formularioDesdeRecomendacion)
                cerrarFormulario()
            },
            onCancelar = { cerrarFormulario() },
            modifier = modifier
        )
        return
    }

    PlanContenido(
        estado = estado,
        onNuevoHabito = {
            datosFormulario = FormularioHabitoDatos()
            formularioDesdeRecomendacion = false
        },
        onSeleccionarPersona = viewModel::seleccionarPersona,
        onCambiarMostrarInactivos = viewModel::cambiarMostrarInactivos,
        onAlternarActivo = viewModel::alternarActivo,
        onEliminarHabito = viewModel::eliminarHabito,
        habitoEliminado = ultimoEliminado,
        onDeshacerEliminacion = viewModel::deshacerEliminacion,
        onOlvidarEliminado = viewModel::olvidarEliminado,
        generacionDeslizar = restauraciones,
        onBuscarRecomendaciones = viewModel::buscar,
        onAgregarRecomendacion = { abrirFormularioDesde(it) },
        onAbrirRecomendacion = viewModel::abrirDetalle,
        onAlternarGuardada = viewModel::alternarRecomendacionGuardada,
        onAlternarLeida = viewModel::alternarRecomendacionLeida,
        onReintentar = viewModel::actualizarRecomendaciones,
        avisoNube = avisoNube,
        onAvisoNubeMostrado = viewModel::avisoNubeMostrado,
        onTraerDeLaNube = viewModel::traerDeLaNube,
        modifier = modifier
    )
}

/**
 * Contenido de la pantalla Plan, sin ViewModel: recibe el [estado] y avisa con callbacks.
 * Tiene dos pestañas: "Mis hábitos" y "Recomendaciones".
 *
 * @param habitoEliminado último hábito borrado (del ViewModel). Mientras no sea null se muestra
 *   la Snackbar "Hábito eliminado" con "Deshacer".
 * @param onDeshacerEliminacion se llama si se toca "Deshacer".
 * @param onOlvidarEliminado se llama si la Snackbar se cierra sola: el borrado queda definitivo.
 * @param generacionDeslizar contador de "Deshacer"; reinicia el deslizamiento de las tarjetas.
 *
 * **Encabezado que se achica al bajar** (para dejarle más espacio a la lista):
 * - Cada pestaña tiene su propio [LazyListState], creado aquí (estado elevado) para que esta
 *   función sepa si la lista de la pestaña activa está arriba. Así, además, cada pestaña
 *   recuerda hasta dónde se bajó.
 * - `compacto` se decide con histéresis (ver [debeAchicarse]) para que el encabezado no rebote:
 *   se achica solo si la lista **sigue necesitando desplazarse con el encabezado chico** y
 *   además se bajó más de 48 dp; una vez chico, vuelve a agrandarse solo cuando la lista está
 *   exactamente arriba (índice 0 y desplazamiento 0). Un `snapshotFlow` mira el desplazamiento
 *   y solo cambia `compacto` al cruzar esos límites, así la pantalla no se redibuja en cada píxel.
 * - Abajo: el selector de persona se esconde y el encabezado pasa a una línea
 *   ([EncabezadoPlanCompacto]); el nombre sigue visible, así se sabe de quién es el plan.
 *   Para cambiar de persona basta con volver arriba.
 * - La barra superior usa `enterAlwaysScrollBehavior`: se esconde al bajar y vuelve apenas
 *   se sube un poco. El `Modifier.nestedScroll` del Scaffold le pasa el desplazamiento de la lista.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanContenido(
    estado: PlanUiState,
    onNuevoHabito: () -> Unit,
    onSeleccionarPersona: (Long) -> Unit,
    onCambiarMostrarInactivos: (Boolean) -> Unit,
    onAlternarActivo: (Habito) -> Unit,
    onEliminarHabito: (Habito) -> Unit,
    onBuscarRecomendaciones: (String) -> Unit,
    onAgregarRecomendacion: (Recomendacion) -> Unit,
    onAbrirRecomendacion: (Recomendacion) -> Unit,
    onReintentar: () -> Unit,
    modifier: Modifier = Modifier,
    onAlternarGuardada: (String) -> Unit = {},
    onAlternarLeida: (String) -> Unit = {},
    habitoEliminado: HabitoEliminado? = null,
    onDeshacerEliminacion: () -> Unit = {},
    onOlvidarEliminado: () -> Unit = {},
    generacionDeslizar: Int = 0,
    avisoNube: String? = null,
    onAvisoNubeMostrado: () -> Unit = {},
    onTraerDeLaNube: () -> Unit = {}
) {
    var pestana by rememberSaveable { mutableIntStateOf(0) }
    var mostrandoAyuda by rememberSaveable { mutableStateOf(false) }
    val avisos = remember { SnackbarHostState() }
    val listaHabitos = rememberLazyListState()
    val listaRecomendaciones = rememberLazyListState()
    val listaActiva = if (pestana == 0) listaHabitos else listaRecomendaciones
    val comportamientoBarra = TopAppBarDefaults.enterAlwaysScrollBehavior()

    // Encabezado compacto con histéresis (cada pestaña empieza grande).
    var compacto by remember(listaActiva) { mutableStateOf(false) }
    // Alto en px del selector + encabezado grande, medido mientras se ven completos.
    var alturaEncabezadoGrande by remember { mutableIntStateOf(0) }
    val densidad = LocalDensity.current
    val alturaCompactaPx = with(densidad) { 56.dp.roundToPx() }
    val margenPx = with(densidad) { 48.dp.roundToPx() }
    LaunchedEffect(listaActiva) {
        snapshotFlow { listaActiva.firstVisibleItemIndex to listaActiva.firstVisibleItemScrollOffset }
            .collect { (indice, desplazamiento) ->
                if (compacto) {
                    // Solo se agranda exactamente arriba.
                    if (indice == 0 && desplazamiento == 0) compacto = false
                } else {
                    // Lo que gana la lista al achicar: selector + encabezado grande − compacto,
                    // más la barra de arriba, que también se esconde al bajar.
                    val gananciaPx = (alturaEncabezadoGrande - alturaCompactaPx).coerceAtLeast(0) +
                        (-comportamientoBarra.state.heightOffsetLimit).toInt()
                    // Lo que sobra se mide siempre como si la barra estuviera visible: al bajar ya
                    // está escondida y al subir reaparece primero; sin esto, la misma lista se
                    // evaluaría distinto en cada dirección y el encabezado se achicaría al subir.
                    val barraEscondidaPx = (-comportamientoBarra.state.heightOffset).toInt()
                    compacto = debeAchicarse(
                        indice = indice,
                        desplazamiento = desplazamiento,
                        recorridoTotal = listaActiva.recorridoTotal() + barraEscondidaPx,
                        gananciaPx = gananciaPx,
                        margenPx = margenPx
                    )
                }
            }
    }
    val listaArriba = !compacto

    // Cada borrado nuevo muestra la Snackbar. Si se borra otro hábito antes de que se cierre,
    // la key cambia: se cancela la Snackbar anterior y se muestra la del nuevo.
    // Duración larga: a una persona mayor puede costarle llegar al botón a tiempo.
    LaunchedEffect(habitoEliminado) {
        if (habitoEliminado == null) return@LaunchedEffect
        val resultado = avisos.showSnackbar(
            message = "Hábito eliminado",
            actionLabel = "Deshacer",
            duration = SnackbarDuration.Long
        )
        if (resultado == SnackbarResult.ActionPerformed) onDeshacerEliminacion() else onOlvidarEliminado()
    }

    LaunchedEffect(avisoNube) {
        if (avisoNube == null) return@LaunchedEffect
        avisos.showSnackbar(
            message = avisoNube,
            duration = SnackbarDuration.Long
        )
        onAvisoNubeMostrado()
    }
    val pestanas = listOf("Mis hábitos", "Recomendaciones")
    val plan = estado.planSeleccionado
    val persona = estado.personaActual

    if (mostrandoAyuda) {
        AyudaPlanDialog(onCerrar = { mostrandoAyuda = false })
    }

    Scaffold(
        modifier = modifier.nestedScroll(comportamientoBarra.nestedScrollConnection),
        snackbarHost = { SnackbarHost(avisos) },
        topBar = {
            TopAppBar(
                scrollBehavior = comportamientoBarra,
                title = {
                    Column {
                        Text("Plan de cuidados")
                        Text(
                            plan?.nombre ?: persona?.let { "${it.nombre} · todavía sin plan" } ?: "",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { mostrandoAyuda = true }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_info),
                            contentDescription = "Cómo funciona esta pantalla"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            // Se muestra aunque la persona no tenga plan: el plan se crea con el primer hábito.
            if (pestana == 0 && persona != null) {
                ExtendedFloatingActionButton(onClick = onNuevoHabito) {
                    Text("Nuevo hábito")
                }
            }
        }
    ) { innerPadding ->
        Column(
            Modifier.padding(innerPadding).padding(horizontal = 16.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Se mide el alto del selector + encabezado grande (solo cuando se ven completos)
            // para saber cuánto espacio gana la lista al achicarlos.
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.onSizeChanged { if (listaArriba) alturaEncabezadoGrande = it.height }
            ) {
            // Al bajar, el selector se esconde (no cabe en el encabezado compacto con botones de 48 dp).
            AnimatedVisibility(
                visible = listaArriba,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                SelectorPersona(estado.personas, estado.personaSeleccionada, onSeleccionarPersona)
            }
            persona?.let {
                val hoy = LocalDate.now()
                val vigentes = plan?.habitosVigentes(hoy).orEmpty()
                AnimatedContent(
                    targetState = listaArriba,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "encabezado"
                ) { arriba ->
                    if (arriba) {
                        EncabezadoPlan(
                            nombre = it.nombre,
                            cuidadoPor = it.cuidadoPor,
                            vigentes = vigentes,
                            // Sin hábitos: se muestra el mensaje amable del resumen del plan.
                            mensajeSinHabitos = if (plan?.habitos.isNullOrEmpty()) estado.resumenPlan(hoy) else null,
                            onTraerDeLaNube = onTraerDeLaNube
                        )
                    } else {
                        EncabezadoPlanCompacto(nombre = it.nombre, activos = vigentes.size)
                    }
                }
            }
            }

            PrimaryTabRow(selectedTabIndex = pestana) {
                pestanas.forEachIndexed { indice, titulo ->
                    Tab(
                        selected = pestana == indice,
                        onClick = { pestana = indice },
                        text = { Text(titulo, style = MaterialTheme.typography.titleSmall) }
                    )
                }
            }

            if (pestana == 0) {
                PestanaHabitos(
                    estado = estado,
                    onCambiarMostrarInactivos = onCambiarMostrarInactivos,
                    onAlternarActivo = onAlternarActivo,
                    onEliminarHabito = onEliminarHabito,
                    generacionDeslizar = generacionDeslizar,
                    estadoLista = listaHabitos
                )
            } else {
                PestanaRecomendaciones(
                    estado = estado,
                    onBuscar = onBuscarRecomendaciones,
                    onAgregar = onAgregarRecomendacion,
                    onAbrir = onAbrirRecomendacion,
                    onAlternarGuardada = onAlternarGuardada,
                    onAlternarLeida = onAlternarLeida,
                    onReintentar = onReintentar,
                    estadoLista = listaRecomendaciones
                )
            }
        }
    }
}

/**
 * Pestaña "Mis hábitos": filtros y lista de hábitos del plan seleccionado.
 * Cada tarjeta se puede borrar deslizándola ([HabitoDeslizable]); no hay diálogo de
 * confirmación porque la Snackbar "Deshacer" permite recuperar el hábito.
 *
 * @param generacionDeslizar contador de "Deshacer" del ViewModel (ver [HabitoDeslizable]).
 * @param estadoLista estado de la lista, creado en [PlanContenido] para achicar el encabezado.
 */
@Composable
fun PestanaHabitos(
    estado: PlanUiState,
    onCambiarMostrarInactivos: (Boolean) -> Unit,
    onAlternarActivo: (Habito) -> Unit,
    onEliminarHabito: (Habito) -> Unit,
    generacionDeslizar: Int = 0,
    estadoLista: LazyListState = rememberLazyListState()
) {
    var filtro by rememberSaveable { mutableStateOf<TipoHabito?>(null) }
    val habitos = estado.habitosVisibles(LocalDate.now())
        .filter { filtro == null || it.tipo() == filtro }

    FiltroTipo(
        seleccionado = filtro,
        onSeleccionar = { filtro = it },
        mostrarInactivos = estado.mostrarInactivos,
        onCambiarMostrarInactivos = onCambiarMostrarInactivos
    )

    when {
        estado.personas.isEmpty() && estado.cargando -> EstadoCargando("Cargando el plan…")
        else -> LazyColumn(
            state = estadoLista,
            // Espacio para el botón flotante (~56 dp) y la Snackbar (~64 dp) que se apila encima:
            // así el último hábito se puede subir hasta verse completo.
            contentPadding = PaddingValues(bottom = 160.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (estado.hitos.isNotEmpty()) {
                item(key = "hitos_cuidador") {
                    TarjetaHitosCuidador(estado.hitos)
                }
            }
            when {
                // Persona sin plan, o con un plan sin ningún hábito.
                estado.planSeleccionado?.habitos.isNullOrEmpty() -> item(key = "vacio_sin_habitos") {
                    EstadoVacio("Todavía no tiene hábitos.\nToca «Nuevo hábito» para agregar el primero.")
                }
                habitos.isEmpty() -> item(key = "vacio_filtrado") {
                    EstadoVacio("No hay hábitos para mostrar")
                }
                else -> items(habitos, key = { it.id }) { habito ->
                    HabitoDeslizable(
                        habito = habito,
                        generacion = generacionDeslizar,
                        onAlternarActivo = { onAlternarActivo(habito) },
                        onEliminar = { onEliminarHabito(habito) }
                    )
                }
            }
        }
    }
}

/**
 * Pestaña "Recomendaciones": buscador local, filtros (Todas / Guardadas / Sin leer),
 * recomendación destacada del día y lista guardada en Room.
 * Si hay caché y la descarga falla, se muestran ambas cosas: el error arriba y la lista abajo.
 *
 * @param estadoLista estado de la lista, creado en [PlanContenido] para achicar el encabezado.
 */
@Composable
fun PestanaRecomendaciones(
    estado: PlanUiState,
    onBuscar: (String) -> Unit,
    onAgregar: (Recomendacion) -> Unit,
    onAbrir: (Recomendacion) -> Unit,
    onReintentar: () -> Unit,
    onAlternarGuardada: (String) -> Unit = {},
    onAlternarLeida: (String) -> Unit = {},
    estadoLista: LazyListState = rememberLazyListState()
) {
    var filtro by rememberSaveable { mutableStateOf(FiltroRecomendacion.TODAS) }
    val titulosEnPlan = estado.planSeleccionado?.habitos.orEmpty().map { it.titulo }.toSet()
    val base = estado.recomendaciones
    val recomendacionDelDia = if (
        estado.textoBusqueda.isBlank() && filtro == FiltroRecomendacion.TODAS
    ) {
        estado.recomendacionDelDia
    } else {
        null
    }

    val recomendaciones = when (filtro) {
        FiltroRecomendacion.TODAS -> base
        FiltroRecomendacion.GUARDADAS -> base.filter { it.id in estado.recomendacionesGuardadas }
        FiltroRecomendacion.SIN_LEER -> base.filter { it.id !in estado.recomendacionesLeidas }
    }

    Text(
        "Información general de MyHealthfinder (gobierno de EE. UU.). " +
            "No reemplaza las indicaciones del médico.",
        style = MaterialTheme.typography.bodySmall
    )

    BuscadorRecomendaciones(
        texto = estado.textoBusqueda,
        onCambiarTexto = onBuscar
    )

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = filtro == FiltroRecomendacion.TODAS,
            onClick = { filtro = FiltroRecomendacion.TODAS },
            label = { Text("Todas") },
            modifier = Modifier.heightIn(min = 48.dp)
        )
        FilterChip(
            selected = filtro == FiltroRecomendacion.GUARDADAS,
            onClick = { filtro = FiltroRecomendacion.GUARDADAS },
            label = { Text("Guardadas (${estado.recomendacionesGuardadas.size})") },
            modifier = Modifier.heightIn(min = 48.dp)
        )
        FilterChip(
            selected = filtro == FiltroRecomendacion.SIN_LEER,
            onClick = { filtro = FiltroRecomendacion.SIN_LEER },
            label = { Text("Sin leer") },
            modifier = Modifier.heightIn(min = 48.dp)
        )
    }

    when {
        base.isEmpty() && estado.textoBusqueda.isNotBlank() ->
            EstadoVacio("No hay recomendaciones con «${estado.textoBusqueda.trim()}»")
        base.isEmpty() && estado.cargando -> EstadoCargando("Buscando recomendaciones…")
        base.isEmpty() && estado.error != null -> EstadoError(estado.error, onReintentar)
        base.isEmpty() -> EstadoVacio("No hay recomendaciones guardadas")
        recomendaciones.isEmpty() && filtro == FiltroRecomendacion.GUARDADAS ->
            EstadoVacio("Todavía no guardaste recomendaciones para leer después.")
        recomendaciones.isEmpty() && filtro == FiltroRecomendacion.SIN_LEER ->
            EstadoVacio("Ya marcaste todas estas recomendaciones como leídas.")
        else -> LazyColumn(
            state = estadoLista,
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (estado.error != null) {
                item { EstadoError(estado.error, onReintentar) }
            }
            if (recomendacionDelDia != null) {
                item(key = "del_dia_${recomendacionDelDia.id}") {
                    RecomendacionDelDiaCard(
                        recomendacion = recomendacionDelDia,
                        yaAgregada = recomendacionDelDia.titulo in titulosEnPlan,
                        guardada = recomendacionDelDia.id in estado.recomendacionesGuardadas,
                        leida = recomendacionDelDia.id in estado.recomendacionesLeidas,
                        onAgregar = { onAgregar(recomendacionDelDia) },
                        onAbrir = { onAbrir(recomendacionDelDia) },
                        onAlternarGuardada = { onAlternarGuardada(recomendacionDelDia.id) }
                    )
                }
            }
            items(recomendaciones, key = { it.id }) { recomendacion ->
                RecomendacionCard(
                    recomendacion = recomendacion,
                    yaAgregada = recomendacion.titulo in titulosEnPlan,
                    onAgregar = { onAgregar(recomendacion) },
                    onAbrir = { onAbrir(recomendacion) },
                    guardada = recomendacion.id in estado.recomendacionesGuardadas,
                    leida = recomendacion.id in estado.recomendacionesLeidas,
                    onAlternarGuardada = { onAlternarGuardada(recomendacion.id) },
                    onAlternarLeida = { onAlternarLeida(recomendacion.id) }
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Preview(
    name = "Modo oscuro",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun PlanContenidoPreview() {
    Equipo5cuidadosTheme {
        PlanContenido(
            estado = PlanUiState(
                personas = DatosPersonas.personasCuidadas().mapNotNull {
                    it.aPersonaDelPlan(DatosPersonas::buscar)
                },
                planes = DatosHabitos.planes,
                personaSeleccionada = 1,
                recomendaciones = listOf(Recomendacion("25", "Mantenga su corazón sano"))
            ),
            onNuevoHabito = {},
            onSeleccionarPersona = {},
            onCambiarMostrarInactivos = {},
            onAlternarActivo = {},
            onEliminarHabito = {},
            onBuscarRecomendaciones = {},
            onAgregarRecomendacion = {},
            onAbrirRecomendacion = {},
            onReintentar = {}
        )
    }
}

/** Vista previa de una persona cuidada que todavía no tiene plan (Juan, sin su plan). */
@Preview(showBackground = true)
@Composable
private fun PlanContenidoSinPlanPreview() {
    Equipo5cuidadosTheme {
        PlanContenido(
            estado = PlanUiState(
                personas = DatosPersonas.personasCuidadas().mapNotNull {
                    it.aPersonaDelPlan(DatosPersonas::buscar)
                },
                planes = DatosHabitos.planes.filter { it.personaId == 1L },
                personaSeleccionada = 2
            ),
            onNuevoHabito = {},
            onSeleccionarPersona = {},
            onCambiarMostrarInactivos = {},
            onAlternarActivo = {},
            onEliminarHabito = {},
            onBuscarRecomendaciones = {},
            onAgregarRecomendacion = {},
            onAbrirRecomendacion = {},
            onReintentar = {}
        )
    }
}
