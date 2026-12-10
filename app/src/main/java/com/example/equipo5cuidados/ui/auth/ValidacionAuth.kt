package com.example.equipo5cuidados.ui.auth

/*
 * Validación del inicio de sesión, en funciones puras (sin Android).
 *
 * No se usa `Patterns.EMAIL_ADDRESS` porque es de Android: en las pruebas unitarias
 * de la computadora vale null. Con una expresión regular se puede probar sin teléfono.
 */

/** algo@algo.algo, sin espacios y con una sola arroba. */
private val FORMATO_CORREO = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

/** Largo mínimo que Firebase acepta para una contraseña. */
private const val MINIMO_CONTRASENA = 6

/** true si [email] tiene forma de correo (algo@algo.algo). Ignora espacios al inicio y al final. */
fun esCorreoValido(email: String): Boolean = FORMATO_CORREO.matches(email.trim())

/**
 * Revisa los datos en el teléfono antes de llamar a Firebase (así no se gasta internet).
 *
 * @return el mensaje de error, o null si todo está bien.
 */
fun validarCredenciales(email: String, contrasena: String): String? = when {
    !esCorreoValido(email) -> "Escribe un correo válido."
    contrasena.length < MINIMO_CONTRASENA -> "La contraseña debe tener al menos $MINIMO_CONTRASENA caracteres."
    else -> null
}
