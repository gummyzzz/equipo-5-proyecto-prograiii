package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.model.Usuario
import com.example.equipo5cuidados.util.Resultado
import kotlinx.coroutines.flow.Flow

/**
 * Inicio de sesión de Ayni. Solo la implementación conoce a Firebase:
 * el ViewModel y la pantalla reciben un [Usuario] y un [Resultado].
 */
interface AuthRepository {

    /** Usuario con sesión abierta ahora mismo, o null. Es inmediato: no usa internet. */
    fun usuarioActual(): Usuario?

    /** Emite el usuario cada vez que se entra o se sale (null = sin sesión). */
    fun observarSesion(): Flow<Usuario?>

    /** Entra con [email] y [contrasena]. Si sale bien, [observarSesion] emite el usuario. */
    suspend fun iniciarSesion(email: String, contrasena: String): Resultado<Unit>

    /** Crea una cuenta nueva con [email] y [contrasena] y deja la sesión abierta. */
    suspend fun registrar(email: String, contrasena: String): Resultado<Unit>

    /** Envía a [email] un enlace para restablecer la contraseña. */
    suspend fun enviarCorreoDeRecuperacion(email: String): Resultado<Unit>

    /** Cierra la sesión: [observarSesion] emite null. */
    fun cerrarSesion()
}
