package com.example.equipo5cuidados.util

/**
 * Resultado de una operación que puede salir bien o mal (por ejemplo, una llamada a una API).
 *
 * En vez de lanzar excepciones hacia el ViewModel, los repositorios devuelven un [Resultado]
 * y el ViewModel decide qué mostrar con un `when`.
 *
 * Es compartido por todas las áreas.
 */
sealed class Resultado<out T> {

    /** La operación salió bien y trae los [datos]. */
    data class Exito<out T>(val datos: T) : Resultado<T>()

    /** La operación falló. [mensaje] es un texto en español listo para mostrar. */
    data class Error(val mensaje: String) : Resultado<Nothing>()
}
