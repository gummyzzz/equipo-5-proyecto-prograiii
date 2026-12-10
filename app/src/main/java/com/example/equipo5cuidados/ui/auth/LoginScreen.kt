package com.example.equipo5cuidados.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.equipo5cuidados.ui.theme.Equipo5cuidadosTheme

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    modifier: Modifier = Modifier
) {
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (estado.modoRegistro) "Crear cuenta" else "Iniciar sesión",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Ayni · Hoy te ayudo yo, mañana me ayudas tú",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = estado.email,
            onValueChange = onEmailCambia,
            label = { Text("Correo electrónico") },
            singleLine = true,
            enabled = habilitado,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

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
                    enabled = habilitado
                ) {
                    Text(if (estado.mostrarContrasena) "Ocultar" else "Mostrar")
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )

        if (estado.error != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = estado.error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (estado.info != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = estado.info,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onEnviar,
            enabled = habilitado,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            if (estado.cargando) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Text(if (estado.modoRegistro) "Crear cuenta" else "Entrar")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(
            onClick = onAlternarModo,
            enabled = habilitado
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
                enabled = habilitado
            ) {
                Text("Olvidé mi contraseña")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginContenidoPreview() {
    Equipo5cuidadosTheme {
        LoginContenido(
            estado = AuthUiState(
                email = "familia@ayni.bo",
                contrasena = "123456"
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