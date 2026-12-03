package com.example.equipo5cuidados.ui.habitos

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.equipo5cuidados.data.DatosHabitos
import com.example.equipo5cuidados.data.DatosPersonas
import com.example.equipo5cuidados.data.nombrePlanPara
import com.example.equipo5cuidados.model.Habito
import com.example.equipo5cuidados.model.Recomendacion
import com.example.equipo5cuidados.model.TipoHabito
import com.example.equipo5cuidados.ui.theme.Equipo5cuidadosTheme
import java.time.LocalDate

/**
 * Pantalla PLAN (área 2). La llama MainActivity con `PlanScreen(modifier)`.
 *
 * Obtiene el [PlanViewModel] con su Factory, lee el `uiState` y se lo pasa a [PlanContenido].
 * Separarlas permite tener una vista previa sin ViewModel ni base de datos.
 *
 * Navegación interna con estado (sin librería de navegación):
 * - `mostrandoFormulario`: lista ↔ formulario "Nuevo hábito";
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
    var mostrandoFormulario by rememberSaveable { mutableStateOf(false) }
    val plan = estado.planSeleccionado
    val persona = estado.personaActual

    val detalleAbierto = detalle
    if (detalleAbierto != null) {
        BackHandler { viewModel.cerrarDetalle() }
        val recomendacion = detalleAbierto.recomendacion
        DetalleRecomendacionScreen(
            estado = detalleAbierto,
            yaAgregada = plan?.habitos.orEmpty().any { it.titulo == recomendacion.titulo },
            onAgregar = { viewModel.agregarDesdeRecomendacion(recomendacion) },
            onReintentar = viewModel::reintentarDetalle,
            onVolver = viewModel::cerrarDetalle,
            modifier = modifier
        )
        return
    }

    // El formulario se abre aunque la persona no tenga plan: se crea al guardar.
    if (mostrandoFormulario && persona != null) {
        BackHandler { mostrandoFormulario = false }
        FormularioHabitoScreen(
            nombrePlan = plan?.nombre ?: nombrePlanPara(persona.nombre),
            onGuardar = { habito ->
                viewModel.agregarHabito(habito)
                mostrandoFormulario = false
            },
            onCancelar = { mostrandoFormulario = false },
            modifier = modifier
        )
        return
    }

    PlanContenido(
        estado = estado,
        onNuevoHabito = { mostrandoFormulario = true },
        onSeleccionarPersona = viewModel::seleccionarPersona,
        onCambiarMostrarInactivos = viewModel::cambiarMostrarInactivos,
        onAlternarActivo = viewModel::alternarActivo,
        onEliminarHabito = viewModel::eliminarHabito,
        onBuscarRecomendaciones = viewModel::buscar,
        onAgregarRecomendacion = viewModel::agregarDesdeRecomendacion,
        onAbrirRecomendacion = viewModel::abrirDetalle,
        onReintentar = viewModel::actualizarRecomendaciones,
        modifier = modifier
    )
}

/**
 * Contenido de la pantalla Plan, sin ViewModel: recibe el [estado] y avisa con callbacks.
 * Tiene dos pestañas: "Mis hábitos" y "Recomendaciones".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanContenido(
    estado: PlanUiState,
    onNuevoHabito: () -> Unit,
    onSeleccionarPersona: (Long) -> Unit,
    onCambiarMostrarInactivos: (Boolean) -> Unit,
    onAlternarActivo: (Habito) -> Unit,
    onEliminarHabito: (Long) -> Unit,
    onBuscarRecomendaciones: (String) -> Unit,
    onAgregarRecomendacion: (Recomendacion) -> Unit,
    onAbrirRecomendacion: (Recomendacion) -> Unit,
    onReintentar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pestana by rememberSaveable { mutableIntStateOf(0) }
    val pestanas = listOf("Mis hábitos", "Recomendaciones")
    val plan = estado.planSeleccionado
    val persona = estado.personaActual

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(title = {
                Column {
                    Text("Plan de cuidados")
                    Text(
                        plan?.nombre ?: persona?.let { "${it.nombre} · todavía sin plan" } ?: "",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            })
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
            SelectorPersona(estado.personas, estado.personaSeleccionada, onSeleccionarPersona)
            persona?.let { CuidadaPor(it.cuidadoPor) }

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
                PestanaHabitos(estado, onCambiarMostrarInactivos, onAlternarActivo, onEliminarHabito)
            } else {
                PestanaRecomendaciones(
                    estado,
                    onBuscarRecomendaciones,
                    onAgregarRecomendacion,
                    onAbrirRecomendacion,
                    onReintentar
                )
            }
        }
    }
}

/**
 * Pestaña "Mis hábitos": filtros y lista de hábitos del plan seleccionado.
 * `idAEliminar` guarda qué hábito espera confirmación; si es null, el diálogo no se muestra.
 */
@Composable
fun PestanaHabitos(
    estado: PlanUiState,
    onCambiarMostrarInactivos: (Boolean) -> Unit,
    onAlternarActivo: (Habito) -> Unit,
    onEliminarHabito: (Long) -> Unit
) {
    var filtro by rememberSaveable { mutableStateOf<TipoHabito?>(null) }
    var idAEliminar by rememberSaveable { mutableStateOf<Long?>(null) }
    val habitos = estado.habitosVisibles(LocalDate.now())
        .filter { filtro == null || it.tipo() == filtro }

    val aEliminar = estado.planSeleccionado?.habitos?.firstOrNull { it.id == idAEliminar }
    if (aEliminar != null) {
        ConfirmarEliminacionDialog(
            titulo = aEliminar.titulo,
            onConfirmar = {
                onEliminarHabito(aEliminar.id)
                idAEliminar = null
            },
            onCancelar = { idAEliminar = null }
        )
    }

    FiltroTipo(
        seleccionado = filtro,
        onSeleccionar = { filtro = it },
        mostrarInactivos = estado.mostrarInactivos,
        onCambiarMostrarInactivos = onCambiarMostrarInactivos
    )

    when {
        estado.personas.isEmpty() && estado.cargando -> EstadoCargando("Cargando el plan…")
        // Persona sin plan, o con un plan sin ningún hábito.
        estado.planSeleccionado?.habitos.isNullOrEmpty() ->
            EstadoVacio("Todavía no tiene hábitos.\nToca «Nuevo hábito» para agregar el primero.")
        habitos.isEmpty() -> EstadoVacio("No hay hábitos para mostrar")
        else -> LazyColumn(
            contentPadding = PaddingValues(bottom = 88.dp), // espacio para el botón flotante
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(habitos, key = { it.id }) { habito ->
                HabitoCard(
                    habito,
                    onAlternarActivo = { onAlternarActivo(habito) },
                    onEliminar = { idAEliminar = habito.id }
                )
            }
        }
    }
}

/**
 * Pestaña "Recomendaciones": buscador local y lista de lo guardado en Room, con estados de
 * carga, error (con Reintentar), sin resultados y vacío.
 * Si hay caché y la descarga falla, se muestran ambas cosas: el error arriba y la lista abajo.
 */
@Composable
fun PestanaRecomendaciones(
    estado: PlanUiState,
    onBuscar: (String) -> Unit,
    onAgregar: (Recomendacion) -> Unit,
    onAbrir: (Recomendacion) -> Unit,
    onReintentar: () -> Unit
) {
    val titulosEnPlan = estado.planSeleccionado?.habitos.orEmpty().map { it.titulo }.toSet()
    val recomendaciones = estado.recomendaciones

    Text(
        "Información general de MyHealthfinder (gobierno de EE. UU.). " +
            "No reemplaza las indicaciones del médico.",
        style = MaterialTheme.typography.bodySmall
    )

    BuscadorRecomendaciones(
        texto = estado.textoBusqueda,
        onCambiarTexto = onBuscar
    )

    when {
        recomendaciones.isEmpty() && estado.textoBusqueda.isNotBlank() ->
            EstadoVacio("No hay recomendaciones con «${estado.textoBusqueda.trim()}»")
        recomendaciones.isEmpty() && estado.cargando -> EstadoCargando("Buscando recomendaciones…")
        recomendaciones.isEmpty() && estado.error != null -> EstadoError(estado.error, onReintentar)
        recomendaciones.isEmpty() -> EstadoVacio("No hay recomendaciones guardadas")
        else -> LazyColumn(
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (estado.error != null) {
                item { EstadoError(estado.error, onReintentar) }
            }
            items(recomendaciones, key = { it.id }) { recomendacion ->
                RecomendacionCard(
                    recomendacion = recomendacion,
                    yaAgregada = recomendacion.titulo in titulosEnPlan,
                    onAgregar = { onAgregar(recomendacion) },
                    onAbrir = { onAbrir(recomendacion) }
                )
            }
        }
    }
}

@Preview(showBackground = true)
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
