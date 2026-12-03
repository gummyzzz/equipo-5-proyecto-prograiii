package com.example.equipo5cuidados.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/** Pruebas de [Habito.validar] y del polimorfismo de [Habito.aceptaValor]. */
class HabitoTest {

    private val inicio = LocalDate.of(2026, 12, 1)
    private val nueve = Programacion(horas = listOf(LocalTime.of(9, 0)))

    private val rutina = HabitoRutina(
        id = 1, titulo = "Caminata", descripcion = "", fechaInicio = inicio,
        programacion = nueve, categoria = "Movilidad"
    )
    private val temperatura = HabitoMedicion(
        id = 2, titulo = "Temperatura", descripcion = "", fechaInicio = inicio, programacion = nueve,
        tipoMedicion = "Temperatura corporal", unidad = "°C", minimoValido = 34.0, maximoValido = 43.0
    )
    private val dolor = HabitoSeguimiento(
        id = 3, titulo = "Dolor", descripcion = "", fechaInicio = inicio, programacion = nueve,
        pregunta = "¿Cuánto dolor hay?", formato = FormatoEntrada.ESCALA, escalaMin = 0, escalaMax = 10
    )

    // ---------- validar() ----------

    @Test
    fun validar_habitoCorrecto_noTieneErrores() {
        assertTrue(rutina.validar().isEmpty())
    }

    @Test
    fun validar_devuelveTodosLosErroresJuntos() {
        val malo = rutina.copy(
            titulo = "  ",
            fechaFin = inicio.minusDays(1),
            programacion = Programacion(horas = emptyList())
        )

        assertEquals(
            listOf(
                "El título no puede estar vacío",
                "La fecha de fin no puede ser anterior al inicio",
                "Debe tener al menos una hora"
            ),
            malo.validar()
        )
    }

    // ---------- aceptaValor() ----------

    @Test
    fun medicion_aceptaSoloNumerosDentroDelRangoPosible() {
        assertTrue(temperatura.aceptaValor(ValorRegistrado(numero = 37.5)))
        assertTrue(temperatura.aceptaValor(ValorRegistrado(numero = 34.0)))   // límite incluido
        assertFalse(temperatura.aceptaValor(ValorRegistrado(numero = 375.0))) // error de tipeo
        assertFalse(temperatura.aceptaValor(ValorRegistrado(texto = "alta")))
        assertFalse(temperatura.aceptaValor(null))
    }

    @Test
    fun seguimientoEscala_aceptaSoloDentroDeLaEscala() {
        assertTrue(dolor.aceptaValor(ValorRegistrado(numero = 5.0)))
        assertFalse(dolor.aceptaValor(ValorRegistrado(numero = 11.0)))
        assertFalse(dolor.aceptaValor(ValorRegistrado(numero = -1.0)))
    }

    @Test
    fun seguimientoSiNo_necesitaUnSiOUnNo() {
        val siNo = dolor.copy(formato = FormatoEntrada.SI_NO, escalaMin = null, escalaMax = null)

        assertTrue(siNo.aceptaValor(ValorRegistrado(siNo = false)))
        assertFalse(siNo.aceptaValor(ValorRegistrado(numero = 1.0)))
    }

    @Test
    fun seguimientoTexto_noAceptaTextoVacio() {
        val texto = dolor.copy(formato = FormatoEntrada.TEXTO, escalaMin = null, escalaMax = null)

        assertTrue(texto.aceptaValor(ValorRegistrado(texto = "Durmió bien")))
        assertFalse(texto.aceptaValor(ValorRegistrado(texto = "   ")))
    }

    @Test
    fun rutina_noEsperaNingunValor() {
        assertTrue(rutina.aceptaValor(null))
        assertFalse(rutina.aceptaValor(ValorRegistrado(numero = 1.0)))
    }
}
