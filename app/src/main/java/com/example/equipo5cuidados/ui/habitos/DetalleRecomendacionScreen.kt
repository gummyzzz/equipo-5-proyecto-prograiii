package com.example.equipo5cuidados.ui.habitos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.equipo5cuidados.model.DetalleRecomendacion
import com.example.equipo5cuidados.model.Recomendacion
import com.example.equipo5cuidados.model.SeccionRecomendacion
import com.example.equipo5cuidados.ui.theme.Equipo5cuidadosTheme

/**
 * Detalle de una recomendación (área 2): título y secciones en texto simple.
 * Se pide en línea a MyHealthfinder; muestra carga, error con Reintentar o el contenido.
 * El botón "Agregar a mi plan" está siempre abajo, aunque el detalle no haya cargado.
 * Al tocarlo se cierra el detalle y se abre el formulario ya lleno con la recomendación.
 *
 * @param yaAgregada true si el plan ya tiene un hábito con este título: el botón dice
 *   "Ya está en el plan" y se desactiva. **Se compara por título** (no hay otro vínculo
 *   guardado entre el hábito y la recomendación): si el cuidador cambia el título en el
 *   formulario antes de guardar, la recomendación vuelve a aparecer como disponible.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleRecomendacionScreen(
    estado: EstadoDetalle,
    yaAgregada: Boolean,
    onAgregar: () -> Unit,
    onReintentar: () -> Unit,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
    guardada: Boolean = false,
    onAlternarGuardada: () -> Unit = {}
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Recomendación") },
                navigationIcon = {
                    TextButton(onClick = onVolver, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("‹ Volver")
                    }
                },
                actions = {
                    TextButton(
                        onClick = onAlternarGuardada,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (guardada) "★ Guardada" else "☆ Guardar")
                    }
                }
            )
        },
        bottomBar = {
            Button(
                onClick = onAgregar,
                enabled = !yaAgregada,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .heightIn(min = 56.dp)
            ) {
                Text(if (yaAgregada) "Ya está en el plan" else "Agregar a mi plan")
            }
        }
    ) { innerPadding ->
        Column(
            Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val titulo = (estado as? EstadoDetalle.Listo)?.detalle?.titulo ?: estado.recomendacion.titulo
            Text(titulo, style = MaterialTheme.typography.headlineSmall)
            Text(
                "Información general de MyHealthfinder (gobierno de EE. UU.). " +
                    "No reemplaza las indicaciones del médico.",
                style = MaterialTheme.typography.bodySmall
            )

            when (estado) {
                is EstadoDetalle.Cargando -> EstadoCargando("Cargando el detalle…")
                is EstadoDetalle.Error -> EstadoError(estado.mensaje, onReintentar)
                is EstadoDetalle.Listo ->
                    if (estado.detalle.secciones.isEmpty()) {
                        Text("Esta recomendación no tiene más detalles.")
                    } else {
                        estado.detalle.secciones.forEach { SeccionDetalle(it) }
                    }
            }
        }
    }
}

/** Una sección del detalle: subtítulo y texto. */
@Composable
fun SeccionDetalle(seccion: SeccionRecomendacion) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HorizontalDivider()
        if (seccion.titulo.isNotEmpty()) {
            Text(seccion.titulo, style = MaterialTheme.typography.titleMedium)
        }
        Text(seccion.texto, style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview(showBackground = true)
@Composable
private fun DetalleRecomendacionListoPreview() {
    val recomendacion = Recomendacion("25", "Mantenga su corazón sano")
    Equipo5cuidadosTheme {
        DetalleRecomendacionScreen(
            estado = EstadoDetalle.Listo(
                recomendacion,
                DetalleRecomendacion(
                    "25",
                    "Mantenga su corazón sano",
                    listOf(
                        SeccionRecomendacion(
                            "Lo básico: Resumen",
                            "Para ayudar a prevenir las enfermedades del corazón, usted puede:\n• Mantenerse activo\n• Dormir lo suficiente"
                        )
                    )
                )
            ),
            yaAgregada = false,
            onAgregar = {},
            onReintentar = {},
            onVolver = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DetalleRecomendacionErrorPreview() {
    Equipo5cuidadosTheme {
        DetalleRecomendacionScreen(
            estado = EstadoDetalle.Error(
                Recomendacion("25", "Mantenga su corazón sano"),
                "Sin conexión. Revisa tu internet e inténtalo de nuevo."
            ),
            yaAgregada = true,
            onAgregar = {},
            onReintentar = {},
            onVolver = {}
        )
    }
}
