package com.example.equipo5cuidados.ui.habitos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.equipo5cuidados.R
import com.example.equipo5cuidados.data.DatosHabitos
import com.example.equipo5cuidados.model.FormatoEntrada
import com.example.equipo5cuidados.model.Habito
import com.example.equipo5cuidados.model.HabitoMedicion
import com.example.equipo5cuidados.model.HabitoRutina
import com.example.equipo5cuidados.model.HabitoSeguimiento
import com.example.equipo5cuidados.model.Recomendacion
import com.example.equipo5cuidados.model.TipoHabito
import com.example.equipo5cuidados.ui.theme.Equipo5cuidadosTheme

/**
 * Fila de chips para elegir de quién se ve el plan: un chip por cada persona cuidada,
 * tenga o no plan todavía.
 */
@Composable
fun SelectorPersona(
    personas: List<PersonaDelPlan>,
    seleccionadaId: Long?,
    onSeleccionar: (Long) -> Unit
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        personas.forEach { persona ->
            FilterChip(
                selected = persona.id == seleccionadaId,
                onClick = { onSeleccionar(persona.id) },
                label = { Text(persona.nombre) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }
}

/** Texto "Cuidada por: …" con los nombres de quienes cuidan a la persona elegida. */
@Composable
fun CuidadaPor(nombres: List<String>) {
    if (nombres.isEmpty()) return
    Text(
        "Cuidada por: ${nombres.joinToString(", ")}",
        style = MaterialTheme.typography.bodyMedium
    )
}

/**
 * Fila de chips para filtrar por tipo de hábito (null = todos) y un chip
 * "Mostrar inactivos" para ver también los hábitos desactivados.
 */
@Composable
fun FiltroTipo(
    seleccionado: TipoHabito?,
    onSeleccionar: (TipoHabito?) -> Unit,
    mostrarInactivos: Boolean = false,
    onCambiarMostrarInactivos: (Boolean) -> Unit = {}
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = seleccionado == null,
            onClick = { onSeleccionar(null) },
            label = { Text("Todos") },
            modifier = Modifier.heightIn(min = 48.dp)
        )
        // Medicamentos tienen su propia pestaña, por eso no se filtran aquí.
        listOf(TipoHabito.RUTINA, TipoHabito.MEDICION, TipoHabito.SEGUIMIENTO).forEach { tipo ->
            FilterChip(
                selected = seleccionado == tipo,
                onClick = { onSeleccionar(tipo) },
                label = { Text(nombreTipo(tipo)) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
        FilterChip(
            selected = mostrarInactivos,
            onClick = { onCambiarMostrarInactivos(!mostrarInactivos) },
            label = { Text("Mostrar inactivos") },
            modifier = Modifier.heightIn(min = 48.dp)
        )
    }
}

/**
 * Tarjeta de un hábito. Muestra el tipo junto al título (sin apariencia de botón para no
 * confundirlo con una acción), una línea divisoria y debajo el horario, resumen e interruptor.
 * Al tocarla se despliegan los detalles.
 *
 * @param onAlternarActivo se llama al tocar el interruptor "Activo".
 * @param onEliminar se llama al tocar "Eliminar hábito" (está en el detalle desplegado,
 *   para evitar toques sin querer; la pantalla pide confirmación antes de borrar).
 */
@Composable
fun HabitoCard(habito: Habito, onAlternarActivo: () -> Unit = {}, onEliminar: () -> Unit = {}) {
    var expandida by rememberSaveable(habito.id) { mutableStateOf(false) }
    val coloresTarjeta = if (habito.activo) {
        CardDefaults.cardColors()
    } else {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
    }

    Card(
        colors = coloresTarjeta,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expandida = !expandida }
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(habito.titulo)
                        }
                        withStyle(
                            SpanStyle(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Normal
                            )
                        ) {
                            append(" · ${nombreTipo(habito.tipo())}")
                        }
                    },
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (expandida) "Ocultar ▴" else "Ver detalles ▾",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            HorizontalDivider()

            Text(habito.programacion.descripcion(), style = MaterialTheme.typography.bodyMedium)

            // Resumen corto según el tipo con clara separación para mediciones (registro manual)
            when (habito) {
                is HabitoRutina -> {
                    val resumen = "${habito.categoria} · ${habito.pasos.size} pasos"
                    if (resumen.isNotEmpty()) Text(resumen, style = MaterialTheme.typography.bodySmall)
                }
                is HabitoMedicion -> {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "Registro manual: ${habito.tipoMedicion} (${habito.unidad})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                is HabitoSeguimiento -> {
                    if (habito.pregunta.isNotEmpty()) Text(habito.pregunta, style = MaterialTheme.typography.bodySmall)
                }
                else -> {}
            }

            InterruptorActivo(activo = habito.activo, onAlternar = onAlternarActivo)

            AnimatedVisibility(visible = expandida) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    if (habito.descripcion.isNotBlank()) Text(habito.descripcion)
                    when (habito) {
                        is HabitoRutina -> habito.pasosOrdenados().forEach { paso ->
                            Text("${paso.orden}. ${paso.instruccion}")
                        }
                        is HabitoMedicion -> Text(
                            "Valores aceptados: ${formatearNumero(habito.minimoValido)} a " +
                                "${formatearNumero(habito.maximoValido)} ${habito.unidad}"
                        )
                        is HabitoSeguimiento -> {
                            val formatoTexto = when (habito.formato) {
                                FormatoEntrada.ESCALA ->
                                    "Escala (${habito.escalaMin ?: 0} a ${habito.escalaMax ?: 10})"
                                FormatoEntrada.SI_NO -> "Sí / No"
                                FormatoEntrada.NUMERO -> "Número"
                                FormatoEntrada.TEXTO -> "Texto"
                            }
                            Text("Se responde con: $formatoTexto")
                        }
                        else -> {}
                    }
                    OutlinedButton(
                        onClick = onEliminar,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Eliminar hábito") }
                }
            }
        }
    }
}

/** Formatea un número quitando `.0` cuando es entero (ej. 60.0 -> "60", 37.5 -> "37.5"). */
private fun formatearNumero(valor: Double): String =
    if (valor % 1.0 == 0.0) valor.toLong().toString() else valor.toString()

/**
 * Interruptor para activar o desactivar un hábito.
 * Toda la fila se puede tocar (objetivo grande, mínimo 48 dp) y el texto dice el estado,
 * para no depender solo del color.
 */
@Composable
fun InterruptorActivo(activo: Boolean, onAlternar: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = activo, role = Role.Switch, onValueChange = { onAlternar() }),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (activo) "Activo" else "Desactivado",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        // onCheckedChange = null: el clic lo maneja la fila completa.
        Switch(checked = activo, onCheckedChange = null)
    }
}

/**
 * Diálogo que pide confirmar antes de borrar el hábito [titulo].
 * Explica que también se borran los pasos y que no se puede deshacer.
 */
@Composable
fun ConfirmarEliminacionDialog(titulo: String, onConfirmar: () -> Unit, onCancelar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("¿Eliminar este hábito?") },
        text = {
            Text("Se borrará \"$titulo\" del plan, junto con sus pasos si los tiene. Esto no se puede deshacer.")
        },
        confirmButton = {
            TextButton(
                onClick = onConfirmar,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text("Sí, eliminar") }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) { Text("Cancelar") }
        }
    )
}

/**
 * Diálogo de ayuda que explica cómo funciona la pantalla Plan y la diferencia con Hoy.
 */
@Composable
fun AyudaPlanDialog(onCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("¿Cómo funciona Plan?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("• Aquí organizas los hábitos de cada persona cuidada (rutinas, mediciones y seguimientos).")
                Text("• Los hábitos de tipo Medición son para registrar manualmente valores obtenidos con tus propios instrumentos (como tensiómetro o termómetro); la app no realiza mediciones automáticas.")
                Text("• El icono de información arriba a la derecha te permite abrir esta guía en cualquier momento.")
                Text("• Para anotar valores diarios (como la presión o el ánimo), usa la pestaña Hoy.")
                Text("• Toca cualquier tarjeta para ver sus detalles o eliminarla, y usa «Activo» para pausar un hábito sin borrarlo.")
                Text("• En Recomendaciones puedes buscar temas sin internet, guardarlos para después y agregarlos al plan.")
            }
        },
        confirmButton = {
            TextButton(onClick = onCerrar) { Text("Entendido") }
        }
    )
}

/**
 * Campo de búsqueda para filtrar las recomendaciones guardadas en Room.
 * Tiene ícono de lupa a la izquierda y botón para borrar cuando hay texto.
 */
@Composable
fun BuscadorRecomendaciones(
    texto: String,
    onCambiarTexto: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = texto,
        onValueChange = onCambiarTexto,
        label = { Text("Buscar recomendación") },
        placeholder = { Text("Ej. corazón, caminar, dormir…") },
        singleLine = true,
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_buscar),
                contentDescription = null
            )
        },
        trailingIcon = {
            if (texto.isNotEmpty()) {
                IconButton(onClick = { onCambiarTexto("") }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_cerrar),
                        contentDescription = "Borrar búsqueda"
                    )
                }
            }
        },
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * Tarjeta compacta con el resumen amable del plan actual debajo de "Cuidada por".
 */
@Composable
fun ResumenPlanCard(resumen: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = resumen,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}

/**
 * Tarjeta colapsable con los logros simples del cuidador (sin presión ni castigos).
 * Empieza cerrada para no quitar espacio a la lista; al tocarla se despliega.
 */
@Composable
fun TarjetaHitosCuidador(hitos: List<HitoCuidador>, modifier: Modifier = Modifier) {
    if (hitos.isEmpty()) return
    var expandida by rememberSaveable { mutableStateOf(false) }
    val completados = hitos.count { it.completado }

    Card(modifier = modifier.fillMaxWidth().clickable { expandida = !expandida }) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 32.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Logros del cuidador · $completados de ${hitos.size}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (expandida) "Ocultar ▴" else "Ver ▾",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(visible = expandida) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider()
                    hitos.forEach { hito ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = if (hito.completado) "✓" else "○",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (hito.completado) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = hito.titulo,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = hito.descripcion,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = hito.detalleProgreso,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hito.completado) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tarjeta destacada arriba de la pestaña Recomendaciones con el tema elegido para hoy
 * desde la caché local (sin internet).
 */
@Composable
fun RecomendacionDelDiaCard(
    recomendacion: Recomendacion,
    yaAgregada: Boolean,
    guardada: Boolean,
    leida: Boolean,
    onAgregar: () -> Unit,
    onAbrir: () -> Unit,
    onAlternarGuardada: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth().clickable(onClick = onAbrir),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Recomendación del día",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                val estadoTexto = buildList {
                    if (guardada) add("★ Guardada")
                    if (leida) add("✓ Leída")
                }.joinToString(" · ")
                if (estadoTexto.isNotEmpty()) {
                    Text(
                        text = estadoTexto,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Text(
                text = recomendacion.titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onAbrir, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Leer más")
                }
                TextButton(onClick = onAlternarGuardada, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (guardada) "★ Guardada" else "☆ Guardar")
                }
            }
            Button(
                onClick = onAgregar,
                enabled = !yaAgregada,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(if (yaAgregada) "Ya está en el plan" else "Agregar a mi plan")
            }
        }
    }
}

/**
 * Tarjeta de una recomendación de MyHealthfinder con sus acciones para leer,
 * guardar para después, marcar como leída y agregar al plan.
 *
 * @param yaAgregada true si el plan ya tiene un hábito con este título: el botón se desactiva.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecomendacionCard(
    recomendacion: Recomendacion,
    yaAgregada: Boolean,
    onAgregar: () -> Unit,
    onAbrir: () -> Unit = {},
    guardada: Boolean = false,
    leida: Boolean = false,
    onAlternarGuardada: () -> Unit = {},
    onAlternarLeida: () -> Unit = {}
) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onAbrir)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(recomendacion.titulo, style = MaterialTheme.typography.titleMedium)

            val marcas = buildList {
                if (guardada) add("★ Guardada para leer después")
                if (leida) add("✓ Ya leída")
            }
            if (marcas.isNotEmpty()) {
                Text(
                    text = marcas.joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onAbrir, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Leer más")
                }
                TextButton(onClick = onAlternarGuardada, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (guardada) "Quitar guardada" else "Guardar")
                }
                TextButton(onClick = onAlternarLeida, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (leida) "Desmarcar leída" else "Ya leída")
                }
            }
            Button(
                onClick = onAgregar,
                enabled = !yaAgregada,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(if (yaAgregada) "Ya está en el plan" else "Agregar a mi plan")
            }
        }
    }
}

/** Indicador de carga con un texto que explica qué se está haciendo. */
@Composable
fun EstadoCargando(texto: String) {
    Column(
        Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator()
        Text(texto, textAlign = TextAlign.Center)
    }
}

/** Mensaje de error con un botón "Reintentar". */
@Composable
fun EstadoError(mensaje: String, onReintentar: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            mensaje,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center
        )
        OutlinedButton(onClick = onReintentar, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Reintentar")
        }
    }
}

/** Mensaje centrado para cuando no hay nada que mostrar. */
@Composable
fun EstadoVacio(texto: String) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(texto, textAlign = TextAlign.Center)
    }
}

/** Nombre legible de cada tipo. */
fun nombreTipo(tipo: TipoHabito): String = when (tipo) {
    TipoHabito.MEDICAMENTO -> "Medicamento"
    TipoHabito.RUTINA -> "Rutina"
    TipoHabito.MEDICION -> "Medición"
    TipoHabito.SEGUIMIENTO -> "Seguimiento"
}

// ---------- Vistas previas ----------

@Preview(showBackground = true)
@Composable
private fun HabitoCardPreview() {
    Equipo5cuidadosTheme { HabitoCard(DatosHabitos.planes.first().habitos[1]) }
}

@Preview(showBackground = true)
@Composable
private fun RecomendacionCardPreview() {
    Equipo5cuidadosTheme {
        RecomendacionCard(Recomendacion("25", "Mantenga su corazón sano"), yaAgregada = false, onAgregar = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun EstadoErrorPreview() {
    Equipo5cuidadosTheme {
        EstadoError("Sin conexión. Revisa tu internet e inténtalo de nuevo.", onReintentar = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun ConfirmarEliminacionDialogPreview() {
    Equipo5cuidadosTheme {
        ConfirmarEliminacionDialog("Caminata corta", onConfirmar = {}, onCancelar = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun EstadoCargandoPreview() {
    Equipo5cuidadosTheme { EstadoCargando("Buscando recomendaciones…") }
}

@Preview(showBackground = true)
@Composable
private fun BuscadorRecomendacionesPreview() {
    Equipo5cuidadosTheme { BuscadorRecomendaciones(texto = "corazón", onCambiarTexto = {}) }
}

@Preview(showBackground = true)
@Composable
private fun ResumenPlanCardPreview() {
    Equipo5cuidadosTheme {
        ResumenPlanCard("3 hábitos activos hoy · 1 rutina · 1 medición · 1 seguimiento")
    }
}

@Preview(showBackground = true)
@Composable
private fun TarjetaHitosCuidadorPreview() {
    Equipo5cuidadosTheme {
        TarjetaHitosCuidador(
            listOf(
                HitoCuidador("1", "Primer paso", "Crear tu primer hábito desde cero.", true, "Logrado"),
                HitoCuidador("2", "Cuidador informado", "Leer 3 recomendaciones y agregar 1.", false, "1/3 leídas")
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RecomendacionDelDiaCardPreview() {
    Equipo5cuidadosTheme {
        RecomendacionDelDiaCard(
            recomendacion = Recomendacion("25", "Mantenga su corazón sano"),
            yaAgregada = false,
            guardada = true,
            leida = false,
            onAgregar = {},
            onAbrir = {},
            onAlternarGuardada = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AyudaPlanDialogPreview() {
    Equipo5cuidadosTheme { AyudaPlanDialog(onCerrar = {}) }
}
