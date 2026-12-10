package com.example.equipo5cuidados.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.equipo5cuidados.ui.theme.Equipo5cuidadosTheme

/**
 * Pantalla de inicio de sesión y registro.
 *
 * Versión provisional: la pantalla completa va en LoginContenido (área de Willy, sección 7 de la guía).
 * La firma de LoginScreen NO debe cambiar.
 *
 * Solo lee el estado del ViewModel y le pasa a [LoginContenido] el estado y las acciones.
 *
 * @param viewModel el mismo [AuthViewModel] que usa `MainActivity` (no se crea otro aquí:
 *   si no, al entrar cambiaría una sesión que nadie está mirando).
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
 * Dibuja el formulario de inicio de sesión. Solo dibuja: no conoce el ViewModel,
 * así se puede ver en `@Preview` y probar.
 *
 * Pendiente (Willy, sección 7 de la guía): logo de Ayni, estilo y Olvidé mi contraseña. No cambiar la firma.
 *
 * Por ahora dibuja la versión provisional mínima: correo, contraseña, el error,
 * el botón "Entrar"/"Crear cuenta" y el cambio de modo. [onAlternarMostrar] y [onRecuperar]
 * todavía no tienen botón.
 *
 * @param estado lo que se escribe y se muestra ([AuthUiState]).
 * @param onEmailCambia se llama al escribir el correo.
 * @param onContrasenaCambia se llama al escribir la contraseña.
 * @param onAlternarMostrar muestra u oculta la contraseña.
 * @param onEnviar entra o crea la cuenta según el modo.
 * @param onAlternarModo cambia entre "Entrar" y "Crear cuenta".
 * @param onRecuperar envía el correo para restablecer la contraseña.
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
    Surface(modifier = modifier) {
        Column(
            // Con desplazamiento: en horizontal o con el teclado abierto, los botones no quedan ocultos.
            modifier = Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (estado.modoRegistro) "Crear cuenta" else "Iniciar sesión",
                style = MaterialTheme.typography.headlineMedium
            )
            OutlinedTextField(
                value = estado.email,
                onValueChange = onEmailCambia,
                label = { Text("Correo") },
                singleLine = true,
                enabled = !estado.cargando,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = estado.contrasena,
                onValueChange = onContrasenaCambia,
                label = { Text("Contraseña") },
                singleLine = true,
                enabled = !estado.cargando,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
            estado.error?.let { mensaje ->
                Text(text = mensaje, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = onEnviar,
                enabled = !estado.cargando,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            ) {
                Text(if (estado.modoRegistro) "Crear cuenta" else "Entrar")
            }
            TextButton(
                onClick = onAlternarModo,
                enabled = !estado.cargando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (estado.modoRegistro) "Ya tengo cuenta" else "Crear una cuenta")
            }
        }
    }
}

/** Vista previa del formulario provisional con un error de ejemplo. */
@Preview(showBackground = true)
@Composable
private fun LoginContenidoPreview() {
    Equipo5cuidadosTheme {
        LoginContenido(
            estado = AuthUiState(email = "familia@correo.com", error = "Correo o contraseña incorrectos."),
            onEmailCambia = {},
            onContrasenaCambia = {},
            onAlternarMostrar = {},
            onEnviar = {},
            onAlternarModo = {},
            onRecuperar = {}
        )
    }
}
