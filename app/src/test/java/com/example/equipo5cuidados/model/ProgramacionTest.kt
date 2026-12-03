package com.example.equipo5cuidados.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** Pruebas de [Programacion.ocurrenciasEn] y [Programacion.descripcion]. */
class ProgramacionTest {

    private val inicio = LocalDate.of(2026, 12, 1)   // martes
    private val jueves = LocalDate.of(2026, 12, 3)
    private val lunes = LocalDate.of(2026, 12, 7)
    private val ocho = LocalTime.of(8, 0)
    private val veinte = LocalTime.of(20, 0)

    @Test
    fun diaria_devuelveTodasLasHorasOrdenadas() {
        val programacion = Programacion(horas = listOf(veinte, ocho))

        assertEquals(
            listOf(jueves.atTime(ocho), jueves.atTime(veinte)),
            programacion.ocurrenciasEn(jueves, inicio)
        )
    }

    @Test
    fun antesDelInicio_noHayOcurrencias() {
        val programacion = Programacion(horas = listOf(ocho))

        assertTrue(programacion.ocurrenciasEn(inicio.minusDays(1), inicio).isEmpty())
    }

    @Test
    fun diasSemana_soloLosDiasElegidos() {
        val programacion = Programacion(
            frecuencia = Frecuencia.DIAS_SEMANA,
            horas = listOf(ocho),
            diasSemana = setOf(DayOfWeek.MONDAY)
        )

        assertEquals(listOf(lunes.atTime(ocho)), programacion.ocurrenciasEn(lunes, inicio))
        assertTrue(programacion.ocurrenciasEn(jueves, inicio).isEmpty())
    }

    @Test
    fun cadaNDias_cuentaDesdeElInicio() {
        val programacion = Programacion(frecuencia = Frecuencia.CADA_N_DIAS, horas = listOf(ocho), cadaNDias = 2)

        assertEquals(1, programacion.ocurrenciasEn(inicio, inicio).size)            // día 0
        assertTrue(programacion.ocurrenciasEn(inicio.plusDays(1), inicio).isEmpty()) // día 1
        assertEquals(1, programacion.ocurrenciasEn(jueves, inicio).size)            // día 2
    }

    @Test
    fun unica_soloElDiaDeInicio() {
        val programacion = Programacion(frecuencia = Frecuencia.UNICA, horas = listOf(ocho))

        assertEquals(1, programacion.ocurrenciasEn(inicio, inicio).size)
        assertTrue(programacion.ocurrenciasEn(jueves, inicio).isEmpty())
    }

    @Test
    fun descripcion_diaria_conDosHoras() {
        val programacion = Programacion(horas = listOf(veinte, ocho))

        assertEquals("Diario · 08:00 y 20:00", programacion.descripcion())
    }

    @Test
    fun descripcion_cadaNDias() {
        val programacion = Programacion(
            frecuencia = Frecuencia.CADA_N_DIAS,
            horas = listOf(LocalTime.of(9, 5)),
            cadaNDias = 3
        )

        assertEquals("Cada 3 días · 09:05", programacion.descripcion())
    }
}
