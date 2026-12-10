
package com.example.equipo5cuidados.ui.agenda

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.equipo5cuidados.model.Persona
import com.example.equipo5cuidados.model.RegistroAgenda
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import com.example.equipo5cuidados.ui.theme.*
import com.example.equipo5cuidados.model.EstadoEvento
import com.example.equipo5cuidados.model.EventoAgenda
import com.example.equipo5cuidados.model.FormatoEntrada
import com.example.equipo5cuidados.model.Habito
import com.example.equipo5cuidados.model.HabitoMedicion
import com.example.equipo5cuidados.model.HabitoRutina
import com.example.equipo5cuidados.model.HabitoSeguimiento
import com.example.equipo5cuidados.model.OrigenRegistro
import com.example.equipo5cuidados.model.ResultadoRegistro
import com.example.equipo5cuidados.model.ValorRegistrado
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HoyScreen(
    modifier: Modifier = Modifier,
    viewModel: HoyViewModel = viewModel(factory = HoyViewModel.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val hoy = estado.ahora.toLocalDate()
    var mostrarHistorial by rememberSaveable { mutableStateOf(false) }
    var reportePropio by remember { mutableStateOf(false) }

    val fechaTexto = hoy.format(
        DateTimeFormatter.ofPattern(
            "EEEE dd/MM/yyyy",
            Locale.forLanguageTag("es-BO")
        )
    ).replaceFirstChar { it.uppercaseChar() }

    val personas = estado.personas

    var personaSeleccionada by rememberSaveable {
        mutableStateOf<Long?>(null)
    }

    var eventoParaDialogo by remember {
        mutableStateOf<EventoAgenda?>(null)
    }

    var valorEscrito by remember {
        mutableStateOf("")
    }

    var errorValor by remember {
        mutableStateOf(false)
    }

    val iniciarRegistro: (EventoAgenda) -> Unit = { evento ->
        eventoParaDialogo = evento
        valorEscrito = ""
        errorValor = false
        reportePropio = false
    }

    // Filtrar y ordenar los eventos.
    val eventosVisibles = estado.eventos
        .filter {
            personaSeleccionada == null ||
                    it.personaId == personaSeleccionada
        }
        .sortedBy { it.horaVigente() }

    val total = eventosVisibles.size

    val hechas = eventosVisibles.count {
        it.estado == EstadoEvento.REALIZADO
    }

    val avance = if (total == 0) {
        0f
    } else {
        hechas.toFloat() / total.toFloat()
    }

    // Franjas horarias.
    val manana = eventosVisibles.filter {
        it.horaVigente().hour < 12
    }

    val tarde = eventosVisibles.filter {
        it.horaVigente().hour in 12..18
    }

    val noche = eventosVisibles.filter {
        it.horaVigente().hour >= 19
    }

    val avisos = remember { SnackbarHostState() }
    val cargandoNube by viewModel.cargandoNube.collectAsStateWithLifecycle()
    val mensajeNube by viewModel.mensajeNube.collectAsStateWithLifecycle()
    // Muestra el resultado de "Traer de la nube" una vez y luego lo borra del ViewModel.
    mensajeNube?.let { mensaje ->
        LaunchedEffect(mensaje) {
            avisos.showSnackbar(mensaje)
            viewModel.limpiarMensajeNube()
        }
    }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(avisos) },

        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Hoy")

                        Text(
                            text = fechaTexto,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    LecturaRecordatorios(eventosVisibles, avisos)
                    if (cargandoNube) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(horizontal = 12.dp)
                                .size(24.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        TextButton(onClick = viewModel::traerDeLaNube, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Traer de la nube")
                        }
                    }
                    TextButton(onClick = { mostrarHistorial = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Historial")
                    }
                }
            )
        }
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // Filtros de personas.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                FilterChip(
                    modifier = Modifier.heightIn(min = 48.dp),
                    selected = personaSeleccionada == null,
                    onClick = {
                        personaSeleccionada = null
                    },
                    label = { Text("Todas") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor =
                            MaterialTheme.colorScheme.secondaryContainer
                    )
                )

                personas.forEach { persona ->

                    FilterChip(
                        modifier = Modifier.heightIn(min = 48.dp),
                        selected = personaSeleccionada == persona.id,
                        onClick = {
                            personaSeleccionada = persona.id
                        },
                        label = {
                            Text(persona.nombre)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor =
                                MaterialTheme.colorScheme.secondaryContainer
                        )
                    )
                }
            }

            // Barra de progreso.
            Text(
                text = "${eventosVisibles.count { it.registro == null }} pendientes · $hechas de $total hechas",
                style = MaterialTheme.typography.bodyMedium
            )

            LinearProgressIndicator(
                progress = { avance },
                modifier = Modifier.fillMaxWidth(),
                color = if (isSystemInDarkTheme()) AzulCuidadoNoche else AzulCuidado,
                trackColor = MaterialTheme.colorScheme.primaryContainer
            )

            Spacer(modifier = Modifier.height(4.dp))

            estado.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            // Actividades del día.
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                if (eventosVisibles.isEmpty()) {
                    item {
                        Text(
                            text = if (estado.cargando) "Cargando agenda…" else "No hay tareas para hoy",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                if (manana.isNotEmpty()) {

                    item {
                        EncabezadoFranja("Mañana")
                    }

                    items(manana, key = { it.clave }) { evento ->

                        TarjetaAgendaInicial(
                            evento = evento,
                            onRealizar = iniciarRegistro,
                            onPosponer = viewModel::posponer,
                            onOmitir = viewModel::omitir,
                            persona = personas.firstOrNull { it.id == evento.personaId },
                            fila = estado.registros[evento.clave],
                            ahora = estado.ahora
                        )
                    }
                }

                if (tarde.isNotEmpty()) {

                    item {
                        EncabezadoFranja("Tarde")
                    }

                    items(tarde, key = { it.clave }) { evento ->

                        TarjetaAgendaInicial(
                            evento = evento,
                            onRealizar = iniciarRegistro,
                            onPosponer = viewModel::posponer,
                            onOmitir = viewModel::omitir,
                            persona = personas.firstOrNull { it.id == evento.personaId },
                            fila = estado.registros[evento.clave],
                            ahora = estado.ahora
                        )
                    }
                }

                if (noche.isNotEmpty()) {

                    item {
                        EncabezadoFranja("Noche")
                    }

                    items(noche, key = { it.clave }) { evento ->

                        TarjetaAgendaInicial(
                            evento = evento,
                            onRealizar = iniciarRegistro,
                            onPosponer = viewModel::posponer,
                            onOmitir = viewModel::omitir,
                            persona = personas.firstOrNull { it.id == evento.personaId },
                            fila = estado.registros[evento.clave],
                            ahora = estado.ahora
                        )
                    }
                }
            }
        }
    }

    if (mostrarHistorial) {
        HistorialHoy(viewModel, personas, hoy) { mostrarHistorial = false }
    }

    // Diálogo del Paso 8.
    eventoParaDialogo?.let { evento ->

        AlertDialog(
            onDismissRequest = {
                eventoParaDialogo = null
            },

            title = {
                Text(evento.habito.titulo)
            },

            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    val habito = evento.habito

                    if (habito is HabitoSeguimiento) {

                        Text(
                            text = habito.pregunta,
                            style = MaterialTheme.typography.bodyMedium
                        )

                        if (habito.formato == FormatoEntrada.SI_NO) {
                            Text(
                                text = "Escribe sí o no",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    val etiqueta = when (habito) {
                        is HabitoMedicion -> "Valor en ${habito.unidad}"
                        else -> "Respuesta"
                    }

                    if (habito is HabitoMedicion || habito is HabitoSeguimiento) OutlinedTextField(
                        value = valorEscrito,
                        onValueChange = {
                            valorEscrito = it
                            errorValor = false
                        },
                        label = {
                            Text(etiqueta)
                        },
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                            value = reportePropio,
                            role = Role.Checkbox,
                            onValueChange = { reportePropio = it }
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        androidx.compose.material3.Checkbox(checked = reportePropio, onCheckedChange = null)
                        Text("Lo registra la persona cuidada")
                    }

                    if (errorValor) {
                        Text(
                            text = "El valor no es válido para este registro",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },

            confirmButton = {
                TextButton(
                    onClick = {

                        val valor = convertirValor(
                            evento.habito,
                            valorEscrito
                        )

                        if (
                            valor?.numero?.isFinite() == false ||
                            !evento.habito.aceptaValor(valor)
                        ) {
                            errorValor = true

                        } else {

                            viewModel.registrar(evento, valor, reportePropio)

                            eventoParaDialogo = null
                        }
                    }
                ) {
                    Text("Guardar")
                }
            },

            dismissButton = {
                TextButton(
                    onClick = {
                        eventoParaDialogo = null
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

// Convertir los valores introducidos.
private fun convertirValor(
    habito: Habito,
    texto: String
): ValorRegistrado? {

    val entrada = texto.trim()

    return when (habito) {

        is HabitoMedicion -> {
            entrada.replace(',', '.')
                .toDoubleOrNull()
                ?.let {
                    ValorRegistrado(numero = it)
                }
        }

        is HabitoSeguimiento -> {

            when (habito.formato) {

                FormatoEntrada.ESCALA,
                FormatoEntrada.NUMERO -> {
                    entrada.replace(',', '.')
                        .toDoubleOrNull()
                        ?.let {
                            ValorRegistrado(numero = it)
                        }
                }

                FormatoEntrada.SI_NO -> {
                    when (entrada.lowercase()) {
                        "sí", "si" -> ValorRegistrado(siNo = true)
                        "no" -> ValorRegistrado(siNo = false)
                        else -> null
                    }
                }

                FormatoEntrada.TEXTO -> {
                    ValorRegistrado(texto = entrada)
                }
            }
        }

        else -> null
    }
}

// Encabezados de las franjas horarias.
@Composable
private fun EncabezadoFranja(titulo: String) {

    Text(
        text = titulo,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface
    )
}

// Tarjeta de cada actividad.
@Composable
private fun TarjetaAgendaInicial(
    evento: EventoAgenda,
    onRealizar: (EventoAgenda) -> Unit,
    onPosponer: (EventoAgenda) -> Unit,
    onOmitir: (EventoAgenda) -> Unit,
    persona: Persona?,
    fila: RegistroAgenda?,
    ahora: LocalDateTime
) {

    val hora = evento.horaVigente().format(
        DateTimeFormatter.ofPattern("HH:mm")
    )

    val nombrePersona = persona?.nombre
        ?: "Persona desconocida"

    val colorPerfil = persona?.personaCuidada?.colorPerfil
        ?: "#9E9E9E"

    val colorIndicador = remember(colorPerfil) {
        try {
            Color(AndroidColor.parseColor(colorPerfil))
        } catch (_: IllegalArgumentException) {
            Color(0xFF9E9E9E)
        }
    }

    val realizada = evento.estado == EstadoEvento.REALIZADO
    val omitida = evento.estado == EstadoEvento.OMITIDO
    val pospuesta = evento.estado == EstadoEvento.POSPUESTO

    val atrasada = evento.estaVencido(
        ahora,
        30
    )

    val oscuro = isSystemInDarkTheme()
    val acento = when {
        atrasada -> if (oscuro) AmbarNoche else Ambar
        realizada -> if (oscuro) VerdeSalviaNoche else VerdeSalvia
        else -> if (oscuro) AzulCuidadoNoche else AzulCuidado
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (atrasada && !oscuro) {
                AmbarClaro
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        )
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Text(
                    text = hora,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Box(
                    modifier = Modifier.size(32.dp).background(acento.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when {
                            realizada -> "✓"
                            omitida -> "×"
                            atrasada -> "!"
                            pospuesta -> "↷"
                            else -> "•"
                        },
                        color = acento,
                        modifier = Modifier.clearAndSetSemantics { }
                    )
                }

                Column {

                    Text(
                        text = evento.habito.titulo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        modifier = Modifier.background(colorIndicador.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        text = nombrePersona,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Mostrar estado de la actividad.
            when {

                realizada -> {

                    fila?.let { Text(resumenRegistro(it), color = MaterialTheme.colorScheme.onSurface) }
                }

                omitida -> {

                    Text(
                        text = fila?.let(::resumenRegistro) ?: "No se hizo",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                else -> {

                    if (pospuesta) {

                        Text(
                            text = "Pospuesto hasta las $hora",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }

                    if (atrasada) {

                        Text(
                            text = "Atrasado",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    // Botones del Paso 7 y Paso 8.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        Button(
                            onClick = {
                                onRealizar(evento)
                            },
                            enabled =
                                evento.habito is HabitoRutina ||
                                        evento.habito is HabitoMedicion ||
                                        evento.habito is HabitoSeguimiento,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("Ya lo hice")
                        }

                        OutlinedButton(
                            onClick = {
                                onPosponer(evento)
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("Posponer 30 min")
                        }
                    }

                    // Botón del Paso 9.
                    TextButton(
                        modifier = Modifier.heightIn(min = 48.dp),
                        onClick = {
                            onOmitir(evento)
                        }
                    ) {
                        Text("No se hizo")
                    }
                }
            }
        }
    }
}


private fun resumenRegistro(fila: RegistroAgenda): String {
    val registro = fila.registro
    val valor = registro.valor
    val hora = registro.fechaHoraReal.format(DateTimeFormatter.ofPattern("HH:mm"))
    val resultado = if (registro.resultado == ResultadoRegistro.REALIZADO) "Hecho" else "No se hizo"
    val respuesta = when {
        valor?.numero != null -> listOfNotNull(
            java.text.NumberFormat.getNumberInstance(Locale.forLanguageTag("es-BO")).apply {
                maximumFractionDigits = 12
            }.format(valor.numero),
            fila.unidad
        ).joinToString(" ")
        valor?.siNo != null -> if (valor.siNo) "Sí" else "No"
        else -> valor?.texto
    }
    val autor = when (registro.origen) {
        OrigenRegistro.CUIDADOR -> fila.nombreCuidador
        OrigenRegistro.PERSONA_CUIDADA -> fila.nombrePersona
        OrigenRegistro.SISTEMA -> "Sistema"
    }
    return listOfNotNull("$resultado $hora", respuesta, autor?.let { "por $it" }).joinToString(" · ")
}

@Composable
private fun HistorialHoy(
    viewModel: HoyViewModel,
    personas: List<Persona>,
    hoy: LocalDate,
    cerrar: () -> Unit
) {
    val historial by viewModel.historial.collectAsStateWithLifecycle()
    val perfiles = historial.personas + personas.associate { it.id to it.nombre }
    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text("Historial") },
        confirmButton = { TextButton(onClick = cerrar, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cerrar") } },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { viewModel.seleccionarFechaHistorial(historial.fecha.minusDays(1)) },
                        modifier = Modifier.heightIn(min = 48.dp)) { Text("Anterior") }
                    Text(historial.fecha.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")))
                    TextButton(
                        onClick = { viewModel.seleccionarFechaHistorial(historial.fecha.plusDays(1)) },
                        enabled = historial.fecha.isBefore(hoy),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Siguiente") }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(modifier = Modifier.heightIn(min = 48.dp), selected = historial.personaId == null, onClick = { viewModel.seleccionarPersonaHistorial(null) },
                        label = { Text("Todas") })
                    perfiles.forEach { (id, nombre) ->
                        FilterChip(selected = historial.personaId == id,
                            onClick = { viewModel.seleccionarPersonaHistorial(id) }, label = { Text(nombre) })
                    }
                }
                when {
                    historial.error != null -> Text(historial.error.orEmpty())
                    historial.cargando -> Text("Cargando historial…")
                    historial.registros.isEmpty() -> Text("Sin registros para esta fecha")
                    else -> LazyColumn(Modifier.heightIn(max = 310.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(historial.registros, key = { it.clave }) { fila ->
                            Column {
                                Text(fila.titulo, style = MaterialTheme.typography.titleSmall)
                                Text(fila.nombrePersona)
                                Text(resumenRegistro(fila))
                            }
                        }
                    }
                }
            }
        }
    )
}
