package com.example.equipo5cuidados.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Pantalla de inicio de sesión y registro.
 *
 * Versión provisional: la pantalla completa va en LoginContenido (área de Willy, sección 7 de la guía).
 * La firma de LoginScreen NO debe cambiar.
 *
 * Por ahora solo tiene lo mínimo para probar la base: correo, contraseña, el error,
 * el botón "Entrar"/"Crear cuenta" y el cambio de modo.
 *
 * @param viewModel el mismo [AuthViewModel] que usa `MainActivity` (no se crea otro aquí:
 *   si no, al entrar cambiaría una sesión que nadie está mirando).
 */
@Composable
fun LoginScreen(viewModel: AuthViewModel, modifier: Modifier = Modifier) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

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
                onValueChange = viewModel::onEmailCambia,
                label = { Text("Correo") },
                singleLine = true,
                enabled = !estado.cargando,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = estado.contrasena,
                onValueChange = viewModel::onContrasenaCambia,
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
                onClick = viewModel::enviar,
                enabled = !estado.cargando,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            ) {
                Text(if (estado.modoRegistro) "Crear cuenta" else "Entrar")
            }
            TextButton(
                onClick = viewModel::alternarModo,
                enabled = !estado.cargando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (estado.modoRegistro) "Ya tengo cuenta" else "Crear una cuenta")
            }
        }
    }
}
