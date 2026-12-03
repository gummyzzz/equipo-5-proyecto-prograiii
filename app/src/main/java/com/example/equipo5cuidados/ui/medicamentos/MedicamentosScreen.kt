package com.example.equipo5cuidados.ui.medicamentos

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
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
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.equipo5cuidados.data.DatosMedicamentos
import com.example.equipo5cuidados.data.MedicamentosCacheRepository
import com.example.equipo5cuidados.data.local.AppDatabase
import com.example.equipo5cuidados.data.local.entity.MedicamentoCacheEntity
import com.example.equipo5cuidados.data.remote.RetrofitClient
import com.example.equipo5cuidados.model.HabitoMedicamento
import com.example.equipo5cuidados.util.Resultado
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicamentosScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repositorioCache = remember(context) {
        val db = AppDatabase.obtener(context)
        MedicamentosCacheRepository(
            api = RetrofitClient.cimaApi,
            dao = db.medicamentoCacheDao()
        )
    }
    val medicamentosEnCache by repositorioCache.observarCache().collectAsState(initial = emptyList())

    val medicamentos = remember {
        mutableStateListOf<HabitoMedicamento>().apply {
            addAll(DatosMedicamentos.medicamentosIniciales)
        }
    }
    var soloStockBajo by remember { mutableStateOf(false) }
    var consultaCima by remember { mutableStateOf("losartan") }
    var cargandoCima by remember { mutableStateOf(false) }
    var estadoCima by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val listaVisible = remember(medicamentos.size, medicamentos.toList(), soloStockBajo) {
        if (soloStockBajo) {
            medicamentos.filter { med ->
                med.inventario?.estaBajo(med.cantidadPorToma) == true
            }
        } else {
            medicamentos.toList()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Medicamentos") }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Consulta CIMA (AEMPS) · Caché Room",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Información de referencia, verifique con su farmacéutico.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = consultaCima,
                                onValueChange = { consultaCima = it },
                                label = { Text("Principio activo o nombre") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                enabled = !cargandoCima,
                                onClick = {
                                    val termino = consultaCima.trim()
                                    if (termino.isBlank()) {
                                        estadoCima = "Escribe un término para buscar en CIMA."
                                        return@Button
                                    }
                                    cargandoCima = true
                                    estadoCima = null
                                    scope.launch {
                                        when (val res = repositorioCache.sincronizarPorNombre(termino)) {
                                            is Resultado.Exito -> {
                                                estadoCima = "Guardados ${res.datos} registros en caché local."
                                            }
                                            is Resultado.Error -> {
                                                estadoCima = res.mensaje
                                            }
                                        }
                                        cargandoCima = false
                                    }
                                }
                            ) {
                                if (cargandoCima) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("Buscar")
                                }
                            }
                        }
                        if (estadoCima != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = estadoCima.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (medicamentosEnCache.isNotEmpty()) {
                item {
                    Text(
                        text = "Guardados en caché (Room · ${medicamentosEnCache.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(
                    items = medicamentosEnCache.take(8),
                    key = { "cache_${it.nregistro}" }
                ) { itemCache ->
                    MedicamentoCacheCard(item = itemCache)
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (soloStockBajo) {
                            "Medicamentos con stock bajo (${listaVisible.size})"
                        } else {
                            "Mis medicamentos (${listaVisible.size})"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = { soloStockBajo = !soloStockBajo }
                    ) {
                        Text(if (soloStockBajo) "Ver todos" else "Solo stock bajo")
                    }
                }
            }

            items(
                items = listaVisible,
                key = { it.id }
            ) { medicamento ->
                MedicamentoCard(
                    medicamento = medicamento,
                    onRegistrarToma = {
                        val indice = medicamentos.indexOfFirst { it.id == medicamento.id }
                        if (indice >= 0) {
                            val actual = medicamentos[indice]
                            val inventarioActual = actual.inventario
                            val nuevoInventario = inventarioActual?.registrarConsumo(actual.cantidadPorToma)
                            medicamentos[indice] = actual.copy(
                                ultimaFechaRegistro = LocalDate.now(),
                                inventario = nuevoInventario
                            )
                            scope.launch {
                                val mensaje = if (nuevoInventario != null && nuevoInventario.estaBajo(actual.cantidadPorToma)) {
                                    "Toma registrada de ${actual.nombre}. Stock bajo: quedan ${nuevoInventario.cantidadDisponible} ${actual.unidad}."
                                } else {
                                    "Toma registrada de ${actual.nombre}."
                                }
                                snackbarHostState.showSnackbar(mensaje)
                            }
                        }
                    },
                    onReponer = {
                        val indice = medicamentos.indexOfFirst { it.id == medicamento.id }
                        if (indice >= 0) {
                            val actual = medicamentos[indice]
                            val inventarioActual = actual.inventario
                            if (inventarioActual != null) {
                                val repuesto = inventarioActual.reponer(5.0)
                                medicamentos[indice] = actual.copy(inventario = repuesto)
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        "Se añadieron 5 ${actual.unidad} a ${actual.nombre} (total: ${repuesto.cantidadDisponible})."
                                    )
                                }
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MedicamentoCacheCard(item: MedicamentoCacheEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = item.nombre,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "N.º reg: ${item.nregistro} · Lab: ${item.laboratorio ?: "No especificado"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (item.requiereReceta) "Requiere receta médica" else "Sin receta / consultar prospecto",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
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
        colors = CardDefaults.cardColors(
            containerColor = if (stockBajo) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(colorIndicador)
                )
                Spacer(modifier = Modifier.width(10.dp))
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

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Frecuencia: ${medicamento.frecuencia.descripcionCorta()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (stockBajo) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (stockBajo) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            val avisos = medicamento.avisosPrevios()
            if (avisos.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                avisos.forEach { aviso ->
                    val prefijo = if (aviso.requiereConfirmacion) "⚠️ Requiere confirmación: " else "• "
                    Text(
                        text = "$prefijo${aviso.texto}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onRegistrarToma,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Registrar toma")
                }
                if (inventario != null) {
                    OutlinedButton(
                        onClick = onReponer,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reponer (+5)")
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
        Color(0xFF2563EB)
    }
}
