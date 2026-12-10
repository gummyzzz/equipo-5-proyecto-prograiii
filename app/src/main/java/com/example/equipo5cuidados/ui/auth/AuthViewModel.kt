package com.example.equipo5cuidados.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.equipo5cuidados.data.AuthRepository
import com.example.equipo5cuidados.data.AuthRepositoryImpl
import com.example.equipo5cuidados.model.Usuario
import com.example.equipo5cuidados.util.Resultado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado del formulario de inicio de sesión y registro (lo que se escribe y se muestra).
 *
 * @property email correo escrito; no se borra tras un error.
 * @property contrasena contraseña escrita; se borra al entrar bien.
 * @property modoRegistro true = "Crear cuenta"; false = "Entrar".
 * @property mostrarContrasena true = se ve el texto; false = puntos.
 * @property cargando true mientras se espera a Firebase (los botones se desactivan).
 * @property error mensaje de error para mostrar, o null.
 * @property info mensaje informativo (por ejemplo, "te enviamos un correo"), o null.
 */
data class AuthUiState(
    val email: String = "",
    val contrasena: String = "",
    val modoRegistro: Boolean = false,
    val mostrarContrasena: Boolean = false,
    val cargando: Boolean = false,
    val error: String? = null,
    val info: String? = null
)

/**
 * ViewModel del inicio de sesión. Tiene dos estados distintos:
 * - [uiState]: el formulario (qué se escribe, si carga, si hay error);
 * - [usuario]: la sesión (quién está dentro).
 *
 * No navega: al entrar bien cambia [usuario] y `MainActivity` muestra las pestañas.
 *
 * @param repositorio interfaz de inicio de sesión (en pruebas, uno falso sin Firebase).
 */
class AuthViewModel(private val repositorio: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())

    /** Estado del formulario que dibuja la pantalla de inicio de sesión. */
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    /**
     * Quién está dentro (null = nadie). Empieza en `usuarioActual()`: si ya había sesión,
     * la app abre directo en las pestañas, sin mostrar el login ni un instante.
     */
    val usuario: StateFlow<Usuario?> = repositorio.observarSesion()
        .stateIn(viewModelScope, SharingStarted.Eagerly, repositorio.usuarioActual())

    /** Guarda el correo escrito y borra los mensajes anteriores. */
    fun onEmailCambia(valor: String) =
        _uiState.update { it.copy(email = valor, error = null, info = null) }

    /** Guarda la contraseña escrita y borra los mensajes anteriores. */
    fun onContrasenaCambia(valor: String) =
        _uiState.update { it.copy(contrasena = valor, error = null, info = null) }

    /** Muestra u oculta la contraseña. */
    fun alternarMostrarContrasena() =
        _uiState.update { it.copy(mostrarContrasena = !it.mostrarContrasena) }

    /** Cambia entre "Entrar" y "Crear cuenta" y borra los mensajes. */
    fun alternarModo() =
        _uiState.update { it.copy(modoRegistro = !it.modoRegistro, error = null, info = null) }

    /**
     * Entra o crea la cuenta según el modo.
     *
     * - Si ya hay un envío en curso, no hace nada (evita el doble toque).
     * - Valida en el teléfono antes de llamar a Firebase.
     * - Si sale bien, solo limpia la contraseña: no navega, cambia [usuario].
     * - Si falla, muestra el error y deja el correo escrito.
     */
    fun enviar() {
        val estado = _uiState.value
        if (estado.cargando) return
        val email = estado.email.trim()
        validarCredenciales(email, estado.contrasena)?.let { mensaje ->
            _uiState.update { it.copy(error = mensaje) }
            return
        }
        _uiState.update { it.copy(cargando = true, error = null, info = null) }
        viewModelScope.launch {
            val resultado = if (estado.modoRegistro) {
                repositorio.registrar(email, estado.contrasena)
            } else {
                repositorio.iniciarSesion(email, estado.contrasena)
            }
            _uiState.update {
                when (resultado) {
                    is Resultado.Exito -> it.copy(cargando = false, contrasena = "")
                    is Resultado.Error -> it.copy(cargando = false, error = resultado.mensaje)
                }
            }
        }
    }

    /** Envía el correo para restablecer la contraseña al correo escrito (si es válido). */
    fun recuperarContrasena() {
        if (_uiState.value.cargando) return
        val email = _uiState.value.email.trim()
        if (!esCorreoValido(email)) {
            _uiState.update { it.copy(error = "Escribe tu correo para enviarte el enlace de recuperación.") }
            return
        }
        _uiState.update { it.copy(cargando = true, error = null, info = null) }
        viewModelScope.launch {
            val resultado = repositorio.enviarCorreoDeRecuperacion(email)
            _uiState.update {
                when (resultado) {
                    is Resultado.Exito -> it.copy(
                        cargando = false,
                        info = "Te enviamos un correo para restablecer la contraseña."
                    )
                    is Resultado.Error -> it.copy(cargando = false, error = resultado.mensaje)
                }
            }
        }
    }

    /** Cierra la sesión y limpia el formulario. [usuario] pasa a null y se ve el login. */
    fun cerrarSesion() {
        repositorio.cerrarSesion()
        _uiState.value = AuthUiState()
    }

    companion object {
        /**
         * Fábrica del ViewModel con el repositorio real de Firebase.
         * Uso: `viewModel(factory = AuthViewModel.Factory)`, una sola vez en `MainActivity`.
         */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { AuthViewModel(AuthRepositoryImpl()) }
        }
    }
}
