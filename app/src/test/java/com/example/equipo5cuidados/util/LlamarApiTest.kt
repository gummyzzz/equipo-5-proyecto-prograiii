package com.example.equipo5cuidados.util

import com.google.gson.JsonParseException
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Pruebas de [llamarApi]: cada error común se convierte en [Resultado.Error],
 * pero una cancelación se vuelve a lanzar.
 * `runBlocking` permite llamar a funciones `suspend` dentro de una prueba.
 */
class LlamarApiTest {

    @Test
    fun siTodoSaleBien_devuelveExito() = runBlocking {
        val resultado = llamarApi { 42 }

        assertEquals(Resultado.Exito(42), resultado)
    }

    @Test
    fun sinInternet_IOException_devuelveError() = runBlocking {
        val resultado = llamarApi<Int> { throw IOException("sin red") }

        assertTrue(resultado is Resultado.Error)
        assertTrue((resultado as Resultado.Error).mensaje.contains("Sin conexión"))
    }

    @Test
    fun errorDelServidor_HttpException_devuelveErrorConElCodigo() = runBlocking {
        val respuesta404 = Response.error<Any>(404, "".toResponseBody(null))

        val resultado = llamarApi<Int> { throw HttpException(respuesta404) }

        assertTrue(resultado is Resultado.Error)
        assertTrue((resultado as Resultado.Error).mensaje.contains("404"))
    }

    @Test
    fun jsonInesperado_JsonParseException_devuelveError() = runBlocking {
        val resultado = llamarApi<Int> { throw JsonParseException("forma rara") }

        assertTrue(resultado is Resultado.Error)
        assertTrue((resultado as Resultado.Error).mensaje.contains("formato"))
    }

    @Test
    fun cancelacion_seVuelveALanzar() {
        assertThrows(CancellationException::class.java) {
            runBlocking {
                llamarApi<Int> { throw CancellationException("pantalla cerrada") }
            }
        }
    }
}
