package com.example.equipo5cuidados.model

/**
 * Cuenta con la que se entró a Ayni (Firebase Authentication).
 * Es lo único que la app necesita saber: la pantalla nunca recibe un `FirebaseUser`.
 *
 * @property uid identificador único y permanente que da Firebase (no cambia aunque cambie el correo).
 * @property email correo de la cuenta.
 */
data class Usuario(
    val uid: String,
    val email: String
)
