package com.example.equipo5cuidados

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.equipo5cuidados.navigation.AppDestinations
import com.example.equipo5cuidados.ui.agenda.HoyScreen
import com.example.equipo5cuidados.ui.auth.AuthViewModel
import com.example.equipo5cuidados.ui.auth.LoginScreen
import com.example.equipo5cuidados.ui.habitos.PlanScreen
import com.example.equipo5cuidados.ui.medicamentos.MedicamentosScreen
import com.example.equipo5cuidados.ui.personas.PersonasScreen
import com.example.equipo5cuidados.ui.theme.Equipo5cuidadosTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Equipo5cuidadosTheme {
                AppConSesion(authViewModel = viewModel(factory = AuthViewModel.Factory))
            }
        }
    }
}

/**
 * Puerta de entrada: decide qué se ve según la sesión de Firebase.
 * Sin sesión, el inicio de sesión; con sesión, las pestañas de Ayni.
 *
 * No hace falta navegar: cuando cambia [AuthViewModel.usuario], Compose vuelve a dibujar
 * y muestra lo otro. Al cerrar sesión las pestañas desaparecen y "Atrás" no vuelve a ellas.
 *
 * @param authViewModel se crea una sola vez aquí y se comparte con [LoginScreen]
 *   (si cada pantalla creara el suyo, el login cambiaría una sesión que nadie está mirando).
 */
@Composable
fun AppConSesion(authViewModel: AuthViewModel) {
    val usuario by authViewModel.usuario.collectAsStateWithLifecycle()
    val actual = usuario
    if (actual == null) {
        LoginScreen(viewModel = authViewModel, modifier = Modifier.fillMaxSize())
    } else {
        Equipo5cuidadosApp(
            correoUsuario = actual.email,
            onCerrarSesion = authViewModel::cerrarSesion
        )
    }
}

/**
 * Menú principal de la app. NavigationSuiteScaffold dibuja las pestañas
 * (abajo en teléfonos, al costado en tablets).
 * IMPORTANTE: este archivo no se modifica en las ramas de cada módulo.
 *
 * @param correoUsuario correo de la cuenta con sesión abierta (para la pestaña Personas).
 * @param onCerrarSesion acción del botón "Cerrar sesión" (para la pestaña Personas).
 *   Los dos tienen valor por defecto para que la vista previa siga funcionando.
 */
@PreviewScreenSizes
@Composable
fun Equipo5cuidadosApp(correoUsuario: String = "", onCerrarSesion: () -> Unit = {}) {
    // Guarda qué pestaña está elegida (empieza en Hoy).
    var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.HOY) }

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            AppDestinations.entries.forEach {
                item(
                    icon = { Icon(painterResource(it.icon), contentDescription = it.label) },
                    label = { Text(it.label) },
                    selected = it == currentDestination,
                    onClick = { currentDestination = it }
                )
            }
        }
    ) {
        // Cada pestaña muestra la pantalla de su área.
        val modifier = Modifier.fillMaxSize()
        when (currentDestination) {
            AppDestinations.HOY -> HoyScreen(modifier)
            AppDestinations.PLAN -> PlanScreen(modifier)
            AppDestinations.MEDICAMENTOS -> MedicamentosScreen(modifier)
            AppDestinations.PERSONAS -> PersonasScreen(
                modifier = modifier,
                correoUsuario = correoUsuario,
                onCerrarSesion = onCerrarSesion
            )
        }
    }
}