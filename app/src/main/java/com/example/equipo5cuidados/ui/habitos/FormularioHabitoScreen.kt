package com.example.equipo5cuidados.ui.habitos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.equipo5cuidados.model.FormatoEntrada
import com.example.equipo5cuidados.model.Frecuencia
import com.example.equipo5cuidados.model.Habito
import com.example.equipo5cuidados.model.TipoHabito
import com.example.equipo5cuidados.ui.theme.Equipo5cuidadosTheme
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Formulario de hábito (área 2) para el plan [nombrePlan].
 *
 * Guarda lo escrito en [FormularioHabitoDatos] con `rememberSaveable` (sobrevive al giro).
 * Al tocar Guardar llama a [construirHabito]: si hay errores, los muestra arriba;
 * si no, entrega el hábito con [onGuardar].
 *
 * @param titulo texto de la barra superior: "Nuevo hábito" o "Agregar recomendación".
 * @param datosIniciales con qué datos empieza el formulario (vacío, o lleno desde una
 *   recomendación con [datosDesdeRecomendacion]). Se usa como **key** de `rememberSaveable`:
 *   si se abre el formulario con otra recomendación, el estado se reinicia con los datos nuevos
 *   y no quedan los de la anterior.
 * @param onCancelar vuelve a la lista sin guardar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioHabitoScreen(
    nombrePlan: String,
    onGuardar: (Habito) -> Unit,
    onCancelar: () -> Unit,
    modifier: Modifier = Modifier,
    titulo: String = "Nuevo hábito",
    datosIniciales: FormularioHabitoDatos = FormularioHabitoDatos()
) {
    var datos by rememberSaveable(datosIniciales) { mutableStateOf(datosIniciales) }
    var plantillaElegida by rememberSaveable(datosIniciales) { mutableStateOf<String?>(null) }
    var errores by rememberSaveable(datosIniciales) { mutableStateOf(listOf<String>()) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(title = {
                Column {
                    Text(titulo)
                    Text(nombrePlan, style = MaterialTheme.typography.bodySmall)
                }
            })
        }
    ) { innerPadding ->
        Column(
            Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (errores.isNotEmpty()) ListaErrores(errores)

            Titulo("Plantillas rápidas")
            SelectorPlantillas(plantillaElegida) { plantilla ->
                plantillaElegida = plantilla.nombre
                datos = plantilla.datos
                errores = emptyList()
            }

            Titulo("Tipo de hábito")
            SelectorTipo(datos.tipo) {
                plantillaElegida = null
                datos = datos.copy(tipo = it)
            }

            CampoTexto("Título", datos.titulo) { datos = datos.copy(titulo = it) }
            CampoTexto("Descripción (opcional)", datos.descripcion) { datos = datos.copy(descripcion = it) }

            Titulo("¿Cada cuánto?")
            CamposProgramacion(datos) { datos = it }

            when (datos.tipo) {
                TipoHabito.RUTINA -> CamposRutina(datos) { datos = it }
                TipoHabito.MEDICION -> CamposMedicion(datos) { datos = it }
                TipoHabito.SEGUIMIENTO -> CamposSeguimiento(datos) { datos = it }
                TipoHabito.MEDICAMENTO -> {} // Se crean en la pestaña Medicamentos (área 3).
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onCancelar,
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp)
                ) { Text("Cancelar") }
                Button(
                    onClick = {
                        val resultado = construirHabito(datos, System.currentTimeMillis(), LocalDate.now())
                        errores = resultado.errores
                        resultado.habito?.let(onGuardar)
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp)
                ) { Text("Guardar") }
            }
        }
    }
}

/** Recuadro con todos los errores del formulario (texto, no solo color). */
@Composable
fun ListaErrores(errores: List<String>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "Revisa estos datos:",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            errores.forEach { Text("• $it", color = MaterialTheme.colorScheme.onErrorContainer) }
        }
    }
}

/** Subtítulo de una sección del formulario. */
@Composable
private fun Titulo(texto: String) {
    Text(texto, style = MaterialTheme.typography.titleMedium)
}

/** Campo de texto de una línea con su etiqueta. */
@Composable
private fun CampoTexto(
    etiqueta: String,
    valor: String,
    teclado: KeyboardType = KeyboardType.Text,
    onCambiar: (String) -> Unit
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambiar,
        label = { Text(etiqueta) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = teclado),
        modifier = Modifier.fillMaxWidth()
    )
}

/** Chips con plantillas comunes para rellenar el formulario con un toque. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SelectorPlantillas(seleccionada: String?, onElegir: (PlantillaHabito) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PLANTILLAS_HABITO.forEach { plantilla ->
            FilterChip(
                selected = seleccionada == plantilla.nombre,
                onClick = { onElegir(plantilla) },
                label = { Text(plantilla.nombre) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }
}

/** Chips para elegir Rutina, Medición o Seguimiento (los medicamentos van en su pestaña). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SelectorTipo(seleccionado: TipoHabito, onSeleccionar: (TipoHabito) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(TipoHabito.RUTINA, TipoHabito.MEDICION, TipoHabito.SEGUIMIENTO).forEach { tipo ->
            FilterChip(
                selected = seleccionado == tipo,
                onClick = { onSeleccionar(tipo) },
                label = { Text(nombreTipo(tipo)) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }
}

/** Frecuencia, días de la semana o "cada N días" y horas. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CamposProgramacion(datos: FormularioHabitoDatos, onCambiar: (FormularioHabitoDatos) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Frecuencia.entries.forEach { frecuencia ->
            FilterChip(
                selected = datos.frecuencia == frecuencia,
                onClick = { onCambiar(datos.copy(frecuencia = frecuencia)) },
                label = { Text(nombreFrecuencia(frecuencia)) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }
    when (datos.frecuencia) {
        Frecuencia.DIAS_SEMANA -> FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DayOfWeek.entries.forEach { dia ->
                val elegido = dia in datos.diasSemana
                FilterChip(
                    selected = elegido,
                    onClick = {
                        val dias = if (elegido) datos.diasSemana - dia else datos.diasSemana + dia
                        onCambiar(datos.copy(diasSemana = dias))
                    },
                    label = { Text(nombreDia(dia)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
        Frecuencia.CADA_N_DIAS ->
            CampoTexto("Cada cuántos días", datos.cadaNDias, KeyboardType.Number) {
                onCambiar(datos.copy(cadaNDias = it))
            }
        else -> {}
    }
    CampoTexto("Horas (por ejemplo: 08:00, 20:00)", datos.horas) { onCambiar(datos.copy(horas = it)) }
}

/** Categoría y pasos de una rutina. Los pasos se agregan y quitan con botones. */
@Composable
fun CamposRutina(datos: FormularioHabitoDatos, onCambiar: (FormularioHabitoDatos) -> Unit) {
    CampoTexto("Categoría (por ejemplo: Movilidad)", datos.categoria) { onCambiar(datos.copy(categoria = it)) }
    Titulo("Pasos")
    datos.pasos.forEachIndexed { indice, paso ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = paso,
                onValueChange = { texto ->
                    onCambiar(datos.copy(pasos = datos.pasos.toMutableList().also { it[indice] = texto }))
                },
                label = { Text("Paso ${indice + 1}") },
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = {
                    onCambiar(datos.copy(pasos = datos.pasos.toMutableList().also { it.removeAt(indice) }))
                },
                modifier = Modifier.heightIn(min = 56.dp)
            ) { Text("Quitar") }
        }
    }
    OutlinedButton(
        onClick = { onCambiar(datos.copy(pasos = datos.pasos + "")) },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    ) { Text("Agregar paso") }
}

/** Qué se mide, en qué unidad y el rango de valores posibles. */
@Composable
fun CamposMedicion(datos: FormularioHabitoDatos, onCambiar: (FormularioHabitoDatos) -> Unit) {
    Text(
        "Nota: Este hábito es para registrar manualmente valores medidos con tus instrumentos (tensiómetro, termómetro, etc.). La app no realiza mediciones automáticas.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary
    )
    CampoTexto("Qué se mide (por ejemplo: Temperatura)", datos.tipoMedicion) {
        onCambiar(datos.copy(tipoMedicion = it))
    }
    CampoTexto("Unidad (por ejemplo: °C)", datos.unidad) { onCambiar(datos.copy(unidad = it)) }
    Text(
        "Rango de valores posibles, para detectar errores al escribir (no son valores médicos).",
        style = MaterialTheme.typography.bodySmall
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            CampoTexto("Mínimo", datos.minimoValido, KeyboardType.Decimal) { onCambiar(datos.copy(minimoValido = it)) }
        }
        Column(Modifier.weight(1f)) {
            CampoTexto("Máximo", datos.maximoValido, KeyboardType.Decimal) { onCambiar(datos.copy(maximoValido = it)) }
        }
    }
}

/** Pregunta, formato de respuesta y, si es escala, sus límites. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CamposSeguimiento(datos: FormularioHabitoDatos, onCambiar: (FormularioHabitoDatos) -> Unit) {
    CampoTexto("Pregunta (por ejemplo: ¿Cuánto dolor hay?)", datos.pregunta) { onCambiar(datos.copy(pregunta = it)) }
    Titulo("Se responde con")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FormatoEntrada.entries.forEach { formato ->
            FilterChip(
                selected = datos.formato == formato,
                onClick = { onCambiar(datos.copy(formato = formato)) },
                label = { Text(nombreFormato(formato)) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }
    if (datos.formato == FormatoEntrada.ESCALA) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                CampoTexto("Desde", datos.escalaMin, KeyboardType.Number) { onCambiar(datos.copy(escalaMin = it)) }
            }
            Column(Modifier.weight(1f)) {
                CampoTexto("Hasta", datos.escalaMax, KeyboardType.Number) { onCambiar(datos.copy(escalaMax = it)) }
            }
        }
    }
}

/** Nombre legible de cada frecuencia. */
fun nombreFrecuencia(frecuencia: Frecuencia): String = when (frecuencia) {
    Frecuencia.DIARIA -> "Todos los días"
    Frecuencia.DIAS_SEMANA -> "Algunos días"
    Frecuencia.CADA_N_DIAS -> "Cada N días"
    Frecuencia.UNICA -> "Una sola vez"
}

/** Nombre corto de cada día de la semana. */
fun nombreDia(dia: DayOfWeek): String = when (dia) {
    DayOfWeek.MONDAY -> "Lun"
    DayOfWeek.TUESDAY -> "Mar"
    DayOfWeek.WEDNESDAY -> "Mié"
    DayOfWeek.THURSDAY -> "Jue"
    DayOfWeek.FRIDAY -> "Vie"
    DayOfWeek.SATURDAY -> "Sáb"
    DayOfWeek.SUNDAY -> "Dom"
}

/** Nombre legible de cada formato de respuesta. */
fun nombreFormato(formato: FormatoEntrada): String = when (formato) {
    FormatoEntrada.ESCALA -> "Escala"
    FormatoEntrada.SI_NO -> "Sí / No"
    FormatoEntrada.NUMERO -> "Número"
    FormatoEntrada.TEXTO -> "Texto"
}

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun FormularioHabitoScreenPreview() {
    Equipo5cuidadosTheme {
        FormularioHabitoScreen(nombrePlan = "Plan de Rosa", onGuardar = {}, onCancelar = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun ListaErroresPreview() {
    Equipo5cuidadosTheme {
        ListaErrores(listOf("El título no puede estar vacío", "El valor mínimo no puede ser mayor que el máximo"))
    }
}
