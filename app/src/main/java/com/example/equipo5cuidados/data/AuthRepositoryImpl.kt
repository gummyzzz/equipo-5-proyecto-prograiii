package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.model.Usuario
import com.example.equipo5cuidados.util.Resultado
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * [AuthRepository] con Firebase Authentication (correo y contraseña).
 *
 * @param auth instancia de Firebase; por defecto, la de la app.
 */
class AuthRepositoryImpl(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : AuthRepository {

    /** Firebase guarda la sesión en el teléfono: al abrir la app ya trae el usuario (o null). */
    override fun usuarioActual(): Usuario? = auth.currentUser?.aUsuario()

    /**
     * Convierte el `AuthStateListener` de Firebase (un callback) en un [Flow].
     * Firebase llama al oyente al registrarlo y cada vez que se entra o se sale.
     */
    override fun observarSesion(): Flow<Usuario?> = callbackFlow {
        val oyente = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.aUsuario()) }
        auth.addAuthStateListener(oyente)
        // Cuando nadie escucha, se retira el oyente (no queda "colgado").
        awaitClose { auth.removeAuthStateListener(oyente) }
    }

    override suspend fun iniciarSesion(email: String, contrasena: String): Resultado<Unit> =
        llamar { auth.signInWithEmailAndPassword(email, contrasena).await() }

    override suspend fun registrar(email: String, contrasena: String): Resultado<Unit> =
        llamar { auth.createUserWithEmailAndPassword(email, contrasena).await() }

    override suspend fun enviarCorreoDeRecuperacion(email: String): Resultado<Unit> =
        llamar { auth.sendPasswordResetEmail(email).await() }

    override fun cerrarSesion() = auth.signOut()

    /**
     * Ejecuta la llamada a Firebase y convierte cualquier excepción en [Resultado.Error]
     * con el mensaje en español (el mismo patrón que `llamarApi`).
     */
    private suspend fun llamar(bloque: suspend () -> Unit): Resultado<Unit> =
        try {
            bloque()
            Resultado.Exito(Unit)
        } catch (e: CancellationException) {
            throw e // la cancelación no es un error: debe seguir su camino
        } catch (e: Exception) {
            Resultado.Error(traducir(e))
        }

    /**
     * Traduce cada error de Firebase a un mensaje en español.
     * "Correo no existe" y "contraseña incorrecta" dan el mismo mensaje a propósito:
     * así nadie puede averiguar qué correos están registrados.
     */
    private fun traducir(e: Exception): String = when (e) {
        // WeakPassword hereda de InvalidCredentials: por eso va antes.
        is FirebaseAuthWeakPasswordException -> "La contraseña es muy débil. Usa al menos 6 caracteres."
        is FirebaseAuthUserCollisionException -> "Ya existe una cuenta con ese correo."
        is FirebaseAuthInvalidUserException,
        is FirebaseAuthInvalidCredentialsException -> "Correo o contraseña incorrectos."
        is FirebaseNetworkException -> "No hay conexión a internet. Revisa tu red e inténtalo de nuevo."
        else -> "No se pudo completar la operación. Inténtalo de nuevo."
    }
}

/** Convierte el usuario de Firebase en el [Usuario] de la app. */
private fun FirebaseUser.aUsuario() = Usuario(uid = uid, email = email.orEmpty())
