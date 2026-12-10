package com.example.equipo5cuidados.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.equipo5cuidados.R
import com.example.equipo5cuidados.ui.theme.Equipo5cuidadosTheme

/**
 * Pantalla de inicio de sesión y registro de Ayni.
 *
 * Observa [AuthViewModel.uiState] con ciclo de vida y delega el dibujo a [LoginContenido].
 *
 * @param viewModel instancia compartida de [AuthViewModel] que gestiona el estado y la sesión.
 * @param modifier modificador aplicado al contenedor de la pantalla.
 */
@Composable
fun LoginScreen(viewModel: AuthViewModel, modifier: Modifier = Modifier) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    LoginContenido(
        estado = estado,
        onEmailCambia = viewModel::onEmailCambia,
        onContrasenaCambia = viewModel::onContrasenaCambia,
        onAlternarMostrar = viewModel::alternarMostrarContrasena,
        onEnviar = viewModel::enviar,
        onAlternarModo = viewModel::alternarModo,
        onRecuperar = viewModel::recuperarContrasena,
        modifier = modifier
    )
}

/**
 * Contenido visual del formulario de inicio de sesión o creación de cuenta.
 *
 * No conoce el ViewModel ni la capa de datos; recibe el estado actual y emite eventos.
 *
 * @param estado estado actual del formulario ([AuthUiState]).
 * @param onEmailCambia callback invocado cuando cambia el texto del correo.
 * @param onContrasenaCambia callback invocado cuando cambia el texto de la contraseña.
 * @param onAlternarMostrar callback para alternar la visibilidad de la contraseña.
 * @param onEnviar callback para iniciar sesión o registrar una cuenta según el modo actual.
 * @param onAlternarModo callback para alternar entre modo inicio de sesión y registro.
 * @param onRecuperar callback para solicitar el correo de recuperación de contraseña.
 * @param modifier modificador aplicado al contenedor raíz.
 */
@Composable
fun LoginContenido(
    estado: AuthUiState,
    onEmailCambia: (String) -> Unit,
    onContrasenaCambia: (String) -> Unit,
    onAlternarMostrar: () -> Unit,
    onEnviar: () -> Unit,
    onAlternarModo: () -> Unit,
    onRecuperar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val habilitado = !estado.cargando

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
        ) {
            // Se usa drawable individual en lugar de ic_launcher (mipmap) ya que adaptive-icon no es soportado directamente por painterResource
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_background),
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop
                )
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = "Logo de Ayni",
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (estado.modoRegistro) "Crear cuenta" else "Iniciar sesión",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Ayni · Hoy te ayudo yo, mañana me ayudas tú",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = estado.email,
                onValueChange = onEmailCambia,
                label = { Text("Correo electrónico") },
                singleLine = true,
                enabled = habilitado,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            )

            OutlinedTextField(
                value = estado.contrasena,
                onValueChange = onContrasenaCambia,
                label = { Text("Contraseña") },
                singleLine = true,
                enabled = habilitado,
                visualTransformation = if (estado.mostrarContrasena) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    TextButton(
                        onClick = onAlternarMostrar,
                        enabled = habilitado,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (estado.mostrarContrasena) "Ocultar" else "Mostrar")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            )

            estado.error?.let { mensajeError ->
                Text(
                    text = mensajeError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            estado.info?.let { mensajeInfo ->
                Text(
                    text = mensajeInfo,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onEnviar,
                enabled = habilitado,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                if (estado.cargando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(if (estado.modoRegistro) "Crear cuenta" else "Entrar")
                }
            }

            TextButton(
                onClick = onAlternarModo,
                enabled = habilitado,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(
                    if (estado.modoRegistro) {
                        "Ya tengo cuenta"
                    } else {
                        "Crear una cuenta"
                    }
                )
            }

            if (!estado.modoRegistro) {
                TextButton(
                    onClick = onRecuperar,
                    enabled = habilitado,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Olvidé mi contraseña")
                }
            }
        }
    }
}

/** Vista previa de [LoginContenido] en modo inicio de sesión. */
@Preview(showBackground = true, name = "Modo entrar")
@Composable
private fun LoginContenidoModoEntrarPreview() {
    Equipo5cuidadosTheme {
        LoginContenido(
            estado = AuthUiState(
                email = "familia@ayni.bo",
                modoRegistro = false
            ),
            onEmailCambia = {},
            onContrasenaCambia = {},
            onAlternarMostrar = {},
            onEnviar = {},
            onAlternarModo = {},
            onRecuperar = {}
        )
    }
}

/** Vista previa de [LoginContenido] en modo registro de cuenta. */
@Preview(showBackground = true, name = "Modo registro")
@Composable
private fun LoginContenidoModoRegistroPreview() {
    Equipo5cuidadosTheme {
        LoginContenido(
            estado = AuthUiState(
                email = "familia@ayni.bo",
                modoRegistro = true
            ),
            onEmailCambia = {},
            onContrasenaCambia = {},
            onAlternarMostrar = {},
            onEnviar = {},
            onAlternarModo = {},
            onRecuperar = {}
        )
    }
}