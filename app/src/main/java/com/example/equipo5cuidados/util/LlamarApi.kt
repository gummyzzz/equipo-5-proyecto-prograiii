package com.example.equipo5cuidados.util

import com.google.gson.JsonParseException
import retrofit2.HttpException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Ejecuta una llamada a una API y convierte los errores comunes en [Resultado.Error].
 *
 * - [IOException]: no hay internet o el servidor no respondió a tiempo.
 * - [HttpException]: el servidor respondió con un código de error (404, 500…).
 * - [JsonParseException]: la respuesta no tiene la forma que esperan los DTO.
 *
 * [CancellationException] se vuelve a lanzar: así una corrutina cancelada
 * (por ejemplo, al cerrar la pantalla) se detiene de verdad y no se muestra como error.
 *
 * Uso: `llamarApi { api.obtenerTemas() }`
 */
suspend fun <T> llamarApi(bloque: suspend () -> T): Resultado<T> =
    try {
        Resultado.Exito(bloque())
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        Resultado.Error("Sin conexión. Revisa tu internet e inténtalo de nuevo.")
    } catch (e: HttpException) {
        Resultado.Error("El servidor respondió con un error (${e.code()}).")
    } catch (e: JsonParseException) {
        Resultado.Error("La respuesta del servidor no tiene el formato esperado.")
    }
