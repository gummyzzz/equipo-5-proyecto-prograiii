package com.example.equipo5cuidados.ui.personas

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.equipo5cuidados.model.*

/**
 * Pantalla de gestión de personas (personas cuidadas y cuidadores).
 *
 * @param modifier Modificador para la pantalla.
 * @param viewModel ViewModel de la pantalla.
 * @param correoUsuario Correo de la cuenta con sesión abierta.
 * @param onCerrarSesion Acción para cerrar sesión.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonasScreen(
    modifier: Modifier = Modifier,
    viewModel: PersonasViewModel = viewModel(factory = PersonasViewModel.Factory),
    correoUsuario: String = "",
    onCerrarSesion: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    var pestanaSeleccionada by remember { mutableIntStateOf(0) }
    val pestanas = listOf("Personas cuidadas", "Cuidadores")

    val personasCuidadas = uiState.personas.filter { it.esPersonaCuidada() }
    val cuidadores = uiState.personas.filter { it.esCuidador() }
    val totalPersonas = uiState.personas.size

    val snackbarHostState = remember { SnackbarHostState() }
    val mensajeNube = uiState.mensajeNube
    if (mensajeNube != null) {
        LaunchedEffect(mensajeNube) {
            snackbarHostState.showSnackbar(mensajeNube)
            viewModel.limpiarMensajeNube()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(text = "Personas de la casa")
                        Text(
                            text = "$totalPersonas personas registradas | Activo: ${uiState.cuidadorActivo?.nombre ?: "Ninguno"} (${uiState.cuidadorActivo?.cuidador?.rol?.name ?: "Sin rol"})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (uiState.cargandoNube) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(24.dp)
                                .padding(end = 8.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        TextButton(onClick = { viewModel.traerDeLaNube() }) {
                            Text(text = "Traer de la nube")
                        }
                    }
                    TextButton(onClick = { viewModel.abrirDialogoIa(TipoIa.RESUMEN) }) {
                        Text(text = "IA")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { viewModel.mostrarDialogoRegistro(true) }) {
                Text(text = "+", style = MaterialTheme.typography.titleLarge)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = pestanaSeleccionada) {
                pestanas.forEachIndexed { index, titulo ->
                    Tab(
                        selected = pestanaSeleccionada == index,
                        onClick = { pestanaSeleccionada = index },
                        text = { Text(text = titulo) }
                    )
                }
            }

            if (correoUsuario.isNotBlank()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Cuenta: $correoUsuario",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        OutlinedButton(onClick = onCerrarSesion) {
                            Text(text = "Cerrar sesión")
                        }
                    }
                }
            }

            if (pestanaSeleccionada == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(personasCuidadas, key = { it.id }) { persona ->
                        TarjetaPersonaCuidada(persona = persona)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(cuidadores, key = { it.id }) { cuidadorPersona ->
                        TarjetaCuidador(
                            persona = cuidadorPersona,
                            esActivo = cuidadorPersona.id == uiState.cuidadorActivo?.id,
                            onCambiarActivo = { viewModel.solicitarCambioCuidador(cuidadorPersona) }
                        )
                    }
                }
            }
        }

        if (uiState.mostrarDialogoPin && uiState.personaSeleccionadaParaPin != null) {
            DialogoPin(
                persona = uiState.personaSeleccionadaParaPin!!,
                errorPin = uiState.errorPin,
                onDismiss = { viewModel.cerrarDialogoPin() },
                onConfirmarPin = { pin -> viewModel.cambiarCuidadorActivo(pin) }
            )
        }

        if (uiState.mostrarDialogoRegistro) {
            DialogoRegistroPersona(
                onDismiss = { viewModel.mostrarDialogoRegistro(false) },
                onRegistrar = { nuevaPersona -> viewModel.registrarPersona(nuevaPersona) }
            )
        }

        if (uiState.mostrarDialogoIa) {
            DialogoAsistenteIa(
                tipoIa = uiState.tipoIa,
                cargando = uiState.cargandoIa,
                resultado = uiState.resultadoIa,
                error = uiState.errorIa,
                onDismiss = { viewModel.cerrarDialogoIa() },
                onResumir = { resumen -> viewModel.resumirSemana(resumen) },
                onExplicar = { termino -> viewModel.explicarTermino(termino) }
            )
        }
    }
}

@Composable
private fun TarjetaPersonaCuidada(persona: Persona) {
    val cuidado = persona.personaCuidada ?: return
    val context = LocalContext.current
    val colorAvatar = colorDesdeHex(cuidado.colorPerfil)
    val contacto = cuidado.contactoPrincipal()

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colorAvatar),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = persona.iniciales(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = persona.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tel. ${persona.telefono}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = cuidado.notas,
                style = MaterialTheme.typography.bodyMedium
            )

            if (contacto != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${contacto.parentesco}: ${contacto.nombre} (${contacto.telefono})",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )

                    TextButton(
                        onClick = {
                            val intent = Intent(
                                Intent.ACTION_DIAL,
                                Uri.parse("tel:${contacto.telefono}")
                            )
                            context.startActivity(intent)
                        }
                    ) {
                        Text(text = "Llamar")
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaCuidador(
    persona: Persona,
    esActivo: Boolean,
    onCambiarActivo: () -> Unit
) {
    val perfilCuidador = persona.cuidador ?: return
    val colorAvatar = colorDesdeHex(persona.personaCuidada?.colorPerfil ?: "#9E9E9E")
    val textoRol = when (perfilCuidador.rol) {
        RolCuidador.ADMINISTRADOR -> "Administrador"
        RolCuidador.COLABORADOR -> "Colaborador"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCambiarActivo() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colorAvatar),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = persona.iniciales(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = persona.nombre,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tel. ${persona.telefono}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (esActivo) {
                    AssistChip(
                        onClick = {},
                        label = { Text(text = "Activo") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            AssistChip(
                onClick = {},
                label = { Text(text = textoRol) }
            )
            Text(
                text = "Toca para cambiar a este cuidador (requiere PIN)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DialogoPin(
    persona: Persona,
    errorPin: String?,
    onDismiss: () -> Unit,
    onConfirmarPin: (String) -> Unit
) {
    var pin by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Cambiar a ${persona.nombre}") },
        text = {
            Column {
                Text(text = "Ingresa el PIN de 4 dígitos del cuidador:")
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 4) pin = it },
                    label = { Text("PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    isError = errorPin != null
                )
                if (errorPin != null) {
                    Text(
                        text = errorPin,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmarPin(pin) },
                enabled = pin.length == 4
            ) {
                Text("Confirmar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun DialogoRegistroPersona(
    onDismiss: () -> Unit,
    onRegistrar: (Persona) -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var esCuidador by remember { mutableStateOf(false) }
    var esPersonaCuidada by remember { mutableStateOf(true) }
    var notas by remember { mutableStateOf("") }
    var rolAdmin by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("1234") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Registrar nueva persona") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre completo") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = telefono,
                    onValueChange = { telefono = it },
                    label = { Text("Teléfono") },
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = esPersonaCuidada, onCheckedChange = { esPersonaCuidada = it })
                    Text("Es persona cuidada")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = esCuidador, onCheckedChange = { esCuidador = it })
                    Text("Es cuidador/a")
                }
                if (esPersonaCuidada) {
                    OutlinedTextField(
                        value = notas,
                        onValueChange = { notas = it },
                        label = { Text("Notas de salud") }
                    )
                }
                if (esCuidador) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = rolAdmin, onCheckedChange = { rolAdmin = it })
                        Text("Rol Administrador")
                    }
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.length <= 4) pin = it },
                        label = { Text("PIN (4 dígitos)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val id = System.currentTimeMillis()
                    val cuidadorObj = if (esCuidador) Cuidador(
                        personaId = id,
                        rol = if (rolAdmin) RolCuidador.ADMINISTRADOR else RolCuidador.COLABORADOR,
                        pinHash = pin.hashCode().toString(),
                        activo = false
                    ) else null
                    val cuidadaObj = if (esPersonaCuidada) PersonaCuidada(
                        personaId = id,
                        colorPerfil = "#4CAF50",
                        notas = notas,
                        consentimientoRegistrado = true,
                        contactos = emptyList(),
                        cuidadoPor = emptyList()
                    ) else null

                    val nueva = Persona(
                        id = id,
                        nombre = nombre,
                        telefono = telefono,
                        fotoUri = null,
                        cuidador = cuidadorObj,
                        personaCuidada = cuidadaObj
                    )
                    onRegistrar(nueva)
                },
                enabled = nombre.isNotBlank() && telefono.isNotBlank()
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun DialogoAsistenteIa(
    tipoIa: TipoIa,
    cargando: Boolean,
    resultado: String?,
    error: String?,
    onDismiss: () -> Unit,
    onResumir: (String) -> Unit,
    onExplicar: (String) -> Unit
) {
    var inputTexto by remember { mutableStateOf("") }
    var tipoActual by remember { mutableStateOf(tipoIa) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = if (tipoActual == TipoIa.RESUMEN) "Asistente IA: Resumir semana" else "Asistente IA: Explicar término") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { tipoActual = TipoIa.RESUMEN },
                        enabled = tipoActual != TipoIa.RESUMEN
                    ) {
                        Text("Resumen cita")
                    }
                    Button(
                        onClick = { tipoActual = TipoIa.EXPLICAR },
                        enabled = tipoActual != TipoIa.EXPLICAR
                    ) {
                        Text("Explicar término")
                    }
                }

                OutlinedTextField(
                    value = inputTexto,
                    onValueChange = { inputTexto = it },
                    label = { Text(if (tipoActual == TipoIa.RESUMEN) "Resumen de registros de la semana" else "Término médico a explicar") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (cargando) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                if (resultado != null) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(text = "Resultado:", fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = resultado)
                        }
                    }
                }

                if (error != null) {
                    Text(text = error, color = MaterialTheme.colorScheme.error)
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Generado por IA, no reemplaza al médico",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (tipoActual == TipoIa.RESUMEN) {
                        onResumir(inputTexto)
                    } else {
                        onExplicar(inputTexto)
                    }
                },
                enabled = inputTexto.isNotBlank() && !cargando
            ) {
                Text("Generar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}

private fun colorDesdeHex(hex: String): Color {
    val limpio = hex.trim()
    if (limpio.isEmpty()) return Color(0xFF9E9E9E)
    return runCatching { Color(AndroidColor.parseColor(limpio)) }
        .getOrElse { Color(0xFF9E9E9E) }
}
