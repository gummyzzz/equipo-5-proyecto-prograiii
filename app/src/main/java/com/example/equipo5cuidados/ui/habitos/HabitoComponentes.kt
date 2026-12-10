package com.example.equipo5cuidados.ui.habitos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.equipo5cuidados.ui.theme.AmbarClaro
import com.example.equipo5cuidados.ui.theme.Equipo5cuidadosTheme
import com.example.equipo5cuidados.ui.theme.TextoPrincipal

/** Esquinas redondeadas de las tarjetas del plan. */
private val FormaTarjeta = RoundedCornerShape(20.dp)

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

/**
 * Encabezado grande del plan: fondo en degradado azul ([degradadoEncabezado]) y texto blanco.
 * En tema oscuro el degradado es más profundo para no encandilar y mantener el contraste.
 * Muestra el nombre de la persona, quiénes la cuidan, cuántos hábitos tiene activos hoy
 * y cuántos hay de cada tipo. Si todavía no tiene hábitos, muestra [mensajeSinHabitos].
 *
 * @param vigentes hábitos activos hoy (ya calculados por el estado; aquí solo se cuentan).
 */
@Composable
fun EncabezadoPlan(
    nombre: String,
    cuidadoPor: List<String>,
    vigentes: List<Habito>,
    mensajeSinHabitos: String?,
    modifier: Modifier = Modifier,
    onTraerDeLaNube: (() -> Unit)? = null
) {
    val degradado = Brush.linearGradient(degradadoEncabezado())
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(FormaTarjeta)
            .background(degradado)
            .padding(20.dp)
            // TalkBack lee todo el encabezado de una vez.
            .semantics(mergeDescendants = true) {}
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = nombre,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            if (cuidadoPor.isNotEmpty()) {
                Text(
                    text = "Cuidada por: ${cuidadoPor.joinToString(", ")}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )
            }
            if (mensajeSinHabitos != null) {
                Text(
                    text = mensajeSinHabitos,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    modifier = Modifier.padding(top = 8.dp)
                )
            } else {
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = vigentes.size.toString(),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Column {
                        Text(
                            text = if (vigentes.size == 1) "hábito activo hoy" else "hábitos activos hoy",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = "Rutinas: ${vigentes.count { it is HabitoRutina }} · " +
                                "Mediciones: ${vigentes.count { it is HabitoMedicion }} · " +
                                "Seguimientos: ${vigentes.count { it is HabitoSeguimiento }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                    }
                }
            }
            if (onTraerDeLaNube != null) {
                TextButton(
                    onClick = onTraerDeLaNube,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = Color.White
                    ),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text("Traer de la nube")
                }
            }
        }
    }
}

/**
 * Versión compacta de [EncabezadoPlan] (una línea de 56 dp) que se muestra al bajar en la lista.
 *
 * Mantiene el mismo degradado y texto blanco para que se reconozca como "el mismo" encabezado,
 * pero solo dice lo esencial: de quién es el plan y cuántos hábitos tiene activos hoy.
 * Así la lista gana casi todo el alto del encabezado completo.
 */
@Composable
fun EncabezadoPlanCompacto(nombre: String, activos: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(degradadoEncabezado()))
            .padding(horizontal = 20.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = nombre,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (activos == 1) "1 activo" else "$activos activos",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

/** Ícono vectorial de cada tipo de hábito. */
private fun iconoTipo(tipo: TipoHabito): Int = when (tipo) {
    TipoHabito.RUTINA -> R.drawable.ic_rutina
    TipoHabito.MEDICION -> R.drawable.ic_medicion
    TipoHabito.SEGUIMIENTO -> R.drawable.ic_seguimiento
    TipoHabito.MEDICAMENTO -> R.drawable.ic_medicamentos
}

/**
 * Círculo de 48 dp con el ícono del tipo: verde (rutina), azul (medición) o naranja (seguimiento).
 * Si el hábito está desactivado, el círculo se ve gris (el texto "Desactivado" también lo dice).
 */
@Composable
fun IconoTipoHabito(tipo: TipoHabito, activo: Boolean = true) {
    val colores = if (activo) coloresTipo(tipo) else coloresNeutros()
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(colores.acento),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(iconoTipo(tipo)),
            contentDescription = "Tipo: ${nombreTipo(tipo)}",
            tint = colores.icono,
            modifier = Modifier.size(26.dp)
        )
    }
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
 * Tarjeta de un hábito con el fondo del color de su tipo (verde, azul o naranja; gris si está
 * desactivado). Muestra el tipo junto al título (sin apariencia de botón para no
 * confundirlo con una acción), una línea divisoria y debajo el horario, resumen e interruptor.
 * Al tocarla se despliegan los detalles.
 *
 * Hay tres formas de borrar, y las tres hacen lo mismo (borran al instante y la pantalla
 * ofrece "Deshacer" en una Snackbar):
 * - deslizar la tarjeta hacia la izquierda ([HabitoDeslizable]);
 * - el botón "Eliminar hábito" del detalle desplegado, para quien no puede o no sabe deslizar;
 * - la acción de accesibilidad "Eliminar" de TalkBack (`customActions`), que se ofrece sin
 *   tener que abrir la tarjeta ni hacer gestos.
 *
 * @param onAlternarActivo se llama al tocar el interruptor "Activo".
 * @param onEliminar borra el hábito (sin diálogo: "Deshacer" reemplaza a la confirmación).
 */
@Composable
fun HabitoCard(habito: Habito, onAlternarActivo: () -> Unit = {}, onEliminar: () -> Unit = {}) {
    var expandida by rememberSaveable(habito.id) { mutableStateOf(false) }
    val colores = if (habito.activo) coloresTipo(habito.tipo()) else coloresNeutros()

    Card(
        colors = CardDefaults.cardColors(containerColor = colores.fondo, contentColor = colores.texto),
        shape = FormaTarjeta,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expandida = !expandida }
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction("Eliminar") {
                        onEliminar()
                        true
                    }
                )
            }
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                IconoTipoHabito(habito.tipo(), habito.activo)
                Column(Modifier.weight(1f)) {
                    Text(
                        text = habito.titulo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = nombreTipo(habito.tipo()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colores.textoSecundario
                    )
                }
                Text(
                    text = if (expandida) "Ocultar ▴" else "Ver detalles ▾",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colores.texto
                )
            }

            HorizontalDivider(color = colores.textoSecundario.copy(alpha = 0.4f))

            Text(habito.programacion.descripcion(), style = MaterialTheme.typography.bodyLarge)

            // Resumen corto según el tipo con clara separación para mediciones (registro manual)
            when (habito) {
                is HabitoRutina -> {
                    val resumen = "${habito.categoria} · ${habito.pasos.size} pasos"
                    if (resumen.isNotEmpty()) Text(resumen, style = MaterialTheme.typography.bodyMedium)
                }
                is HabitoMedicion -> {
                    Text(
                        text = "Registro manual: ${habito.tipoMedicion} (${habito.unidad})",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                is HabitoSeguimiento -> {
                    if (habito.pregunta.isNotEmpty()) Text(habito.pregunta, style = MaterialTheme.typography.bodyMedium)
                }
                else -> {}
            }

            InterruptorActivo(activo = habito.activo, onAlternar = onAlternarActivo)

            AnimatedVisibility(visible = expandida) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HorizontalDivider(
                        Modifier.padding(vertical = 4.dp),
                        color = colores.textoSecundario.copy(alpha = 0.4f)
                    )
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
                    // Sobre fondo de color, el botón usa el color del texto de la tarjeta (no rojo).
                    OutlinedButton(
                        onClick = onEliminar,
                        border = BorderStroke(1.dp, colores.texto),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colores.texto),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Eliminar hábito") }
                }
            }
        }
    }
}

/**
 * [HabitoCard] que se puede borrar deslizándola de derecha a izquierda (solo en ese sentido,
 * para que un roce hacia la derecha no borre nada). Al deslizar aparece un fondo rojo con una
 * papelera y la palabra "Eliminar" (no depende solo del color).
 *
 * **Por qué el estado se crea con `remember` y no con `rememberSwipeToDismissBoxState`:**
 * esa función guarda el estado con `rememberSaveable`, y la LazyColumn conserva lo guardado
 * por key. Si después de "Deshacer" el hábito vuelve con el mismo id, el estado se restauraría
 * como "deslizado": la tarjeta quedaría corrida o invisible y, como SwipeToDismissBox solo
 * acepta gestos cuando está en Settled, tampoco se podría volver a deslizar. Con `remember`
 * el estado nace siempre en Settled, y además [generacion] (cuántas veces se deshizo un borrado)
 * es key del `remember`: si la tarjeta nunca llegó a salir de la lista (Deshacer muy rápido),
 * el estado igual se crea de nuevo en Settled.
 *
 * @param generacion contador de "Deshacer" del ViewModel.
 * @param onEliminar borra el hábito; la pantalla muestra la Snackbar "Deshacer".
 */
@Composable
fun HabitoDeslizable(
    habito: Habito,
    generacion: Int,
    onAlternarActivo: () -> Unit,
    onEliminar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val umbral = SwipeToDismissBoxDefaults.positionalThreshold
    val estado = remember(habito.id, generacion) {
        SwipeToDismissBoxState(SwipeToDismissBoxValue.Settled, umbral)
    }
    // SwipeToDismissBox llama a onDismiss desde un LaunchedEffect que usa la función como key:
    // si la función cambiara en cada recomposición, el borrado se repetiría. Por eso se usa una
    // función estable que siempre llama a la versión más nueva de onEliminar.
    val onEliminarActual by rememberUpdatedState(onEliminar)
    val alDeslizar = remember {
        { valor: SwipeToDismissBoxValue ->
            if (valor == SwipeToDismissBoxValue.EndToStart) onEliminarActual()
        }
    }

    SwipeToDismissBox(
        state = estado,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        onDismiss = alDeslizar,
        backgroundContent = { FondoEliminar(visible = estado.dismissDirection == SwipeToDismissBoxValue.EndToStart) }
    ) {
        HabitoCard(habito, onAlternarActivo = onAlternarActivo, onEliminar = onEliminar)
    }
}

/**
 * Fondo rojo que se ve detrás de la tarjeta mientras se desliza: papelera y texto "Eliminar".
 * Solo se pinta si [visible], para que no asome por las esquinas redondeadas en reposo.
 */
@Composable
private fun FondoEliminar(visible: Boolean) {
    if (!visible) return
    Row(
        modifier = Modifier
            .fillMaxSize()
            .clip(FormaTarjeta)
            .background(MaterialTheme.colorScheme.error)
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Eliminar",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onError
        )
        Icon(
            painter = painterResource(R.drawable.ic_papelera),
            contentDescription = "Eliminar",
            tint = MaterialTheme.colorScheme.onError
        )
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
 * Diálogo de ayuda que explica Plan: hábitos, recomendaciones y nube.
 */
@Composable
fun AyudaPlanDialog(onCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("¿Cómo funciona Plan?") },
        text = {
            // verticalScroll: en pantallas chicas o con letra grande el texto no se corta.
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Mis hábitos", style = MaterialTheme.typography.titleSmall)
                Text("• Aquí organizas los hábitos de la persona cuidada: rutinas, mediciones y seguimientos.")
                Text("• Toca Nuevo hábito para crear uno. Toca una tarjeta para ver sus detalles.")
                Text("• Usa «Activo» para pausar un hábito sin borrarlo.")
                Text("• Desliza una tarjeta hacia la izquierda para eliminarla. Si te equivocaste, toca Deshacer.")
                Text("• Las mediciones (presión, temperatura) las anotas tú con tus instrumentos; la app no mide sola. Los valores del día se registran en Hoy.")

                Text("Recomendaciones", style = MaterialTheme.typography.titleSmall)
                Text("• Busca temas de salud aunque no tengas internet. Guárdalos o agrégalos a tu plan.")
                Text("• Filtra entre Todas, Guardadas y Sin leer.")

                Text("Nube", style = MaterialTheme.typography.titleSmall)
                Text("• Todo se guarda primero en el teléfono, y cada cambio se intenta copiar a la nube en ese momento. Si no hay internet, verás un aviso y el cambio queda solo en el teléfono.")
                Text("• «Traer de la nube» recupera tus hábitos, por ejemplo en otro teléfono.")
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
                contentDescription = "Buscar"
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
 * Tarjeta colapsable con los logros simples del cuidador (sin presión ni castigos).
 * Empieza cerrada para no quitar espacio a la lista; al tocarla se despliega.
 */
@Composable
fun TarjetaHitosCuidador(hitos: List<HitoCuidador>, modifier: Modifier = Modifier) {
    if (hitos.isEmpty()) return
    var expandida by rememberSaveable { mutableStateOf(false) }
    val completados = hitos.count { it.completado }

    Card(shape = FormaTarjeta, modifier = modifier.fillMaxWidth().clickable { expandida = !expandida }) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Logros del cuidador · $completados de ${hitos.size}",
                    style = MaterialTheme.typography.bodyLarge,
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
 *
 * @param yaAgregada true si el plan ya tiene un hábito con este título: el botón dice
 *   "Ya está en el plan" y se desactiva. **Se compara por título**: si el cuidador cambia el
 *   título en el formulario antes de guardar, la recomendación vuelve a aparecer como disponible.
 * @param onAgregar abre el formulario ya lleno con la recomendación (no guarda directo).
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
    // Naranja: pastel con texto oscuro en tema claro; naranja oscuro con texto claro en tema oscuro.
    val colores = coloresNaranja()
    Card(
        modifier = modifier.fillMaxWidth().clickable(onClick = onAbrir),
        shape = FormaTarjeta,
        colors = CardDefaults.cardColors(containerColor = colores.fondo, contentColor = colores.texto)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                IconoRecomendacion(fondo = colores.acento, colorIcono = colores.icono)
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Recomendación del día",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = colores.texto
                    )
                    val estadoTexto = buildList {
                        if (guardada) add("★ Guardada")
                        if (leida) add("✓ Leída")
                    }.joinToString(" · ")
                    if (estadoTexto.isNotEmpty()) {
                        Text(
                            text = estadoTexto,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colores.textoSecundario
                        )
                    }
                }
            }
            Text(
                text = recomendacion.titulo,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colores.texto
            )
            val bordeOscuro = BorderStroke(1.dp, colores.texto)
            val coloresContorno = ButtonDefaults.outlinedButtonColors(contentColor = colores.texto)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onAbrir,
                    border = bordeOscuro,
                    colors = coloresContorno,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Leer más") }
                OutlinedButton(
                    onClick = onAlternarGuardada,
                    border = bordeOscuro,
                    colors = coloresContorno,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(if (guardada) "★ Guardada" else "☆ Guardar") }
            }
            Button(
                onClick = onAgregar,
                enabled = !yaAgregada,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colores.acento,
                    contentColor = colores.icono,
                    disabledContainerColor = colores.textoSecundario.copy(alpha = 0.2f),
                    disabledContentColor = colores.texto
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(if (yaAgregada) "✓ Ya está en el plan" else "Agregar a mi plan")
            }
        }
    }
}

/**
 * Círculo de 48 dp con el ícono de bombilla para las recomendaciones.
 * Por defecto: AmbarClaro con ícono oscuro en tema claro, y naranja suave con ícono oscuro
 * en tema oscuro (un círculo pastel encandilaría sobre fondo negro).
 */
@Composable
fun IconoRecomendacion(
    fondo: Color = if (esTemaOscuro()) coloresNaranja().acento else AmbarClaro,
    colorIcono: Color = if (esTemaOscuro()) coloresNaranja().icono else TextoPrincipal
) {
    Box(
        modifier = Modifier.size(48.dp).clip(CircleShape).background(fondo),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_recomendacion),
            contentDescription = "Recomendación",
            tint = colorIcono,
            modifier = Modifier.size(26.dp)
        )
    }
}

/**
 * Tarjeta de una recomendación de MyHealthfinder con sus acciones para leer,
 * guardar para después, marcar como leída y agregar al plan.
 *
 * @param yaAgregada true si el plan ya tiene un hábito con este título: el botón dice
 *   "Ya está en el plan" y se desactiva. **Se compara por título**: si el cuidador cambia el
 *   título en el formulario antes de guardar, la recomendación vuelve a aparecer como disponible.
 * @param onAgregar abre el formulario ya lleno con la recomendación (no guarda directo).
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
    Card(shape = FormaTarjeta, modifier = Modifier.fillMaxWidth().clickable(onClick = onAbrir)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                IconoRecomendacion()
                Text(
                    text = recomendacion.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }

            val marcas = buildList {
                if (guardada) add("★ Guardada para leer después")
                if (leida) add("✓ Ya leída")
            }
            if (marcas.isNotEmpty()) {
                Text(
                    text = marcas.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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

/** Encabezado compacto que aparece al bajar en la lista. */
@Preview(showBackground = true)
@Preview(
    name = "Modo oscuro",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun EncabezadoPlanCompactoPreview() {
    Equipo5cuidadosTheme { EncabezadoPlanCompacto(nombre = "Rosa Mamani", activos = 3) }
}

/** Fondo que aparece al deslizar una tarjeta para borrarla. */
@Preview(showBackground = true, heightDp = 120)
@Composable
private fun FondoEliminarPreview() {
    Equipo5cuidadosTheme { FondoEliminar(visible = true) }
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
private fun EncabezadoPlanPreview() {
    Equipo5cuidadosTheme {
        EncabezadoPlan(
            nombre = "Rosa Quispe",
            cuidadoPor = listOf("Lucía Mamani"),
            vigentes = DatosHabitos.planes.first().habitos,
            mensajeSinHabitos = null
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun IconosTipoHabitoPreview() {
    Equipo5cuidadosTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconoTipoHabito(TipoHabito.RUTINA)
            IconoTipoHabito(TipoHabito.MEDICION)
            IconoTipoHabito(TipoHabito.SEGUIMIENTO)
            IconoTipoHabito(TipoHabito.RUTINA, activo = false)
        }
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
@Preview(
    name = "Modo oscuro",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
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
