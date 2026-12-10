package com.example.equipo5cuidados.ui.medicamentos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.equipo5cuidados.data.local.entity.MedicamentoCacheEntity
import com.example.equipo5cuidados.model.HabitoMedicamento

private val EsquinaTarjetaAyni = RoundedCornerShape(20.dp)
private const val ALTURA_MINIMA_ACCESIBLE_DP = 48

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicamentosScreen(
    modifier: Modifier = Modifier,
    viewModel: MedicamentosViewModel = viewModel(factory = MedicamentosViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var mostrarDialogoAgregar by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.mensajeSnackbar) {
        val mensaje = uiState.mensajeSnackbar
        if (mensaje != null) {
            snackbarHostState.showSnackbar(mensaje)
            viewModel.consumirSnackbar()
        }
    }

    val listaVisible = uiState.listaVisible

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Medicamentos",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        if (mostrarDialogoAgregar) {
            AgregarMedicamentoDialog(
                onDismiss = { mostrarDialogoAgregar = false },
                onConfirmar = { nombre, dosis, cantidadToma, unidad, stockInicial ->
                    val agregado = viewModel.agregarMedicamento(
                        nombre = nombre,
                        dosisIndicada = dosis,
                        cantidadPorToma = cantidadToma,
                        unidad = unidad,
                        stockInicial = stockInicial
                    )
                    if (agregado) {
                        mostrarDialogoAgregar = false
                    }
                }
            )
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                EncabezadoMedicamentosCard(
                    totalMedicamentos = uiState.medicamentos.size,
                    cantidadStockBajo = uiState.cantidadStockBajo,
                    cantidadCache = uiState.cacheMedicamentos.size
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = EsquinaTarjetaAyni,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondary)
                                    .semantics { contentDescription = "Buscar en CIMA" },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "C",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Consulta CIMA (AEMPS) · Caché Room",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Información de referencia, verifique con su farmacéutico.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = uiState.consultaCima,
                                onValueChange = viewModel::actualizarConsultaCima,
                                label = { Text("Principio activo o nombre") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = ALTURA_MINIMA_ACCESIBLE_DP.dp)
                            )
                            Button(
                                enabled = !uiState.cargandoCima,
                                onClick = viewModel::buscarEnCima,
                                modifier = Modifier.heightIn(min = ALTURA_MINIMA_ACCESIBLE_DP.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                if (uiState.cargandoCima) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Text(
                                        text = "Buscar",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        if (uiState.errorCima != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = uiState.errorCima.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else if (uiState.mensajeCima != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = uiState.mensajeCima.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            if (uiState.cacheMedicamentos.isNotEmpty()) {
                item {
                    Text(
                        text = "Guardados en caché (Room · ${uiState.cacheMedicamentos.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(
                    items = uiState.cacheMedicamentos.take(8),
                    key = { "cache_${it.nregistro}" }
                ) { itemCache ->
                    MedicamentoCacheCard(item = itemCache)
                }
            }

            item {
                // El título va en su propia línea y los botones debajo: en una sola fila
                // los botones dejaban al título sin ancho y salía letra por letra.
                Text(
                    text = if (uiState.soloStockBajo) {
                        "Con stock bajo (${listaVisible.size})"
                    } else {
                        "Mis medicamentos (${listaVisible.size})"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                // FlowRow baja los botones a otra línea si no caben (pantallas angostas o letra grande).
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = viewModel::alternarSoloStockBajo,
                        modifier = Modifier.heightIn(min = ALTURA_MINIMA_ACCESIBLE_DP.dp)
                    ) {
                        Text(
                            text = if (uiState.soloStockBajo) "Todos" else "Stock bajo",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    OutlinedButton(
                        enabled = !uiState.cargandoNube,
                        onClick = viewModel::traerDeLaNube,
                        modifier = Modifier.heightIn(min = ALTURA_MINIMA_ACCESIBLE_DP.dp)
                    ) {
                        if (uiState.cargandoNube) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "Traer de la nube",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                    Button(
                        onClick = { mostrarDialogoAgregar = true },
                        modifier = Modifier.heightIn(min = ALTURA_MINIMA_ACCESIBLE_DP.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = "+ Añadir",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            items(
                items = listaVisible,
                key = { it.id }
            ) { medicamento ->
                MedicamentoCard(
                    medicamento = medicamento,
                    onRegistrarToma = { viewModel.registrarToma(medicamento.id) },
                    onReponer = { viewModel.reponerInventario(medicamento.id, 5.0) }
                )
            }
        }
    }
}

@Composable
private fun EncabezadoMedicamentosCard(
    totalMedicamentos: Int,
    cantidadStockBajo: Int,
    cantidadCache: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = EsquinaTarjetaAyni,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .semantics { contentDescription = "Resumen de medicamentos" },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$totalMedicamentos",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Control de medicamentos",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                val resumen = if (cantidadStockBajo > 0) {
                    "$totalMedicamentos activos · $cantidadStockBajo con stock bajo · $cantidadCache en caché"
                } else {
                    "$totalMedicamentos activos · Todo con buen stock · $cantidadCache en caché"
                }
                Text(
                    text = resumen,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@Composable
private fun MedicamentoCacheCard(item: MedicamentoCacheEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = EsquinaTarjetaAyni,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer)
                    .semantics { contentDescription = "Medicamento guardado en caché" },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "OK",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "N.º reg: ${item.nregistro} · Lab: ${item.laboratorio ?: "No especificado"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (item.requiereReceta) "Requiere receta médica" else "Sin receta / consultar prospecto",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun MedicamentoCard(
    medicamento: HabitoMedicamento,
    onRegistrarToma: () -> Unit,
    onReponer: () -> Unit
) {
    val colorIndicador = parseColorHex(medicamento.colorIdentificacion)
    val inventario = medicamento.inventario
    val stockBajo = inventario?.estaBajo(medicamento.cantidadPorToma) == true

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = EsquinaTarjetaAyni,
        colors = CardDefaults.cardColors(
            containerColor = if (stockBajo) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
            contentColor = if (stockBajo) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colorIndicador.copy(alpha = 0.18f))
                        .semantics {
                            contentDescription = if (stockBajo) {
                                "Alerta de stock bajo"
                            } else {
                                "Medicamento ${medicamento.nombre}"
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (stockBajo) "!" else medicamento.nombre.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (stockBajo) MaterialTheme.colorScheme.onErrorContainer else colorIndicador
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = medicamento.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${medicamento.dosisIndicada} · ${medicamento.cantidadPorToma} ${medicamento.unidad} por toma",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Programación: ${medicamento.programacion.descripcion()}",
                style = MaterialTheme.typography.bodyMedium
            )

            if (inventario != null) {
                Spacer(modifier = Modifier.height(4.dp))
                val textoStock = if (stockBajo) {
                    "Stock disponible: ${inventario.cantidadDisponible} ${medicamento.unidad} (Stock bajo)"
                } else {
                    "Stock disponible: ${inventario.cantidadDisponible} ${medicamento.unidad}"
                }
                Text(
                    text = textoStock,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (stockBajo) FontWeight.Bold else FontWeight.Normal,
                    color = if (stockBajo) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            val avisos = medicamento.avisosPrevios()
            if (avisos.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                avisos.forEach { aviso ->
                    val prefijo = if (aviso.requiereConfirmacion) "Requiere confirmación: " else "Aviso: "
                    Text(
                        text = "$prefijo${aviso.texto}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (aviso.requiereConfirmacion) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onRegistrarToma,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ALTURA_MINIMA_ACCESIBLE_DP.dp)
                ) {
                    Text(
                        text = "Registrar toma",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                if (inventario != null) {
                    OutlinedButton(
                        onClick = onReponer,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = ALTURA_MINIMA_ACCESIBLE_DP.dp)
                    ) {
                        Text(
                            text = "Reponer (+5)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

private fun parseColorHex(hex: String): Color {
    return try {
        val limpio = hex.removePrefix("#")
        val valor = limpio.toLong(16)
        if (limpio.length == 6) {
            Color(0xFF000000 or valor)
        } else {
            Color(valor)
        }
    } catch (_: Exception) {
        Color(0xFF2A6F97)
    }
}

@Composable
private fun AgregarMedicamentoDialog(
    onDismiss: () -> Unit,
    onConfirmar: (
        nombre: String,
        dosisIndicada: String,
        cantidadPorToma: Double,
        unidad: String,
        stockInicial: Double
    ) -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var dosis by remember { mutableStateOf("") }
    var cantidadTomaTexto by remember { mutableStateOf("1") }
    var unidad by remember { mutableStateOf("tableta") }
    var stockTexto by remember { mutableStateOf("10") }
    var errorFormulario by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Añadir medicamento",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = {
                        nombre = it
                        errorFormulario = null
                    },
                    label = { Text("Nombre (ej. Ibuprofeno)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dosis,
                    onValueChange = {
                        dosis = it
                        errorFormulario = null
                    },
                    label = { Text("Dosis indicada (ej. 400 mg)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cantidadTomaTexto,
                        onValueChange = {
                            cantidadTomaTexto = it
                            errorFormulario = null
                        },
                        label = { Text("Por toma") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unidad,
                        onValueChange = {
                            unidad = it
                            errorFormulario = null
                        },
                        label = { Text("Unidad") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = stockTexto,
                    onValueChange = {
                        stockTexto = it
                        errorFormulario = null
                    },
                    label = { Text("Stock inicial") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorFormulario != null) {
                    Text(
                        text = errorFormulario.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cantidadToma = cantidadTomaTexto.replace(",", ".").toDoubleOrNull() ?: 0.0
                    val stockInicial = stockTexto.replace(",", ".").toDoubleOrNull() ?: 0.0
                    if (nombre.isBlank() || dosis.isBlank() || cantidadToma <= 0.0) {
                        errorFormulario = "Ingresa nombre, dosis y cantidad por toma mayor a 0."
                    } else {
                        onConfirmar(nombre, dosis, cantidadToma, unidad, stockInicial)
                    }
                },
                modifier = Modifier.heightIn(min = ALTURA_MINIMA_ACCESIBLE_DP.dp)
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = ALTURA_MINIMA_ACCESIBLE_DP.dp)
            ) {
                Text("Cancelar")
            }
        }
    )
}