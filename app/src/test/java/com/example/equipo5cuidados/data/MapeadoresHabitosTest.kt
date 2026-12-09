package com.example.equipo5cuidados.data

import com.example.equipo5cuidados.data.remote.dto.TemaDto
import com.example.equipo5cuidados.data.remote.dto.*
import com.example.equipo5cuidados.model.FormatoEntrada
import com.example.equipo5cuidados.model.Frecuencia
import com.example.equipo5cuidados.model.HabitoMedicamento
import com.example.equipo5cuidados.model.HabitoMedicion
import com.example.equipo5cuidados.model.HabitoRutina
import com.example.equipo5cuidados.model.HabitoSeguimiento
import com.example.equipo5cuidados.model.PasoRutina
import com.example.equipo5cuidados.model.Programacion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/**
 * Pruebas de los mapeadores del área 2.
 * "Ida y vuelta": modelo → entidad (lo que guarda Room) → modelo debe dar el MISMO objeto.
 * Si falla, algo se pierde o se cambia al guardar en la base.
 */
class MapeadoresHabitosTest {

    private val inicio = LocalDate.of(2026, 12, 1)

    @Test
    fun rutinaConPasos_idaYVuelta_quedaIgual() {
        val rutina = HabitoRutina(
            id = 102,
            titulo = "Caminata corta",
            descripcion = "Siempre acompañada.",
            fechaInicio = inicio,
            fechaFin = LocalDate.of(2026, 12, 31),
            activo = false,
            programacion = Programacion(
                frecuencia = Frecuencia.DIAS_SEMANA,
                horas = listOf(LocalTime.of(8, 0), LocalTime.of(17, 30)),
                diasSemana = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)
            ),
            categoria = "Movilidad",
            pasos = listOf(PasoRutina(1, "Ponerse zapatos"), PasoRutina(2, "Caminar 10 minutos"))
        )

        val entidad = rutina.aEntidad(planId = 1)
        assertNotNull(entidad)
        assertEquals("RUTINA", entidad!!.tipo)
        assertEquals("08:00,17:30", entidad.horas)
        assertEquals("MONDAY,FRIDAY", entidad.diasSemana)

        val pasos = rutina.pasosAEntidades()
        assertEquals(2, pasos.size)
        assertEquals(102L, pasos.first().habitoId)

        assertEquals(rutina, entidad.aModelo(pasos))
    }

    @Test
    fun medicion_idaYVuelta_quedaIgual() {
        val medicion = HabitoMedicion(
            id = 203,
            titulo = "Temperatura",
            descripcion = "Con termómetro digital.",
            fechaInicio = inicio,
            programacion = Programacion(frecuencia = Frecuencia.CADA_N_DIAS, horas = listOf(LocalTime.of(20, 0)), cadaNDias = 2),
            tipoMedicion = "Temperatura corporal",
            unidad = "°C",
            minimoValido = 34.0,
            maximoValido = 43.5
        )

        val entidad = medicion.aEntidad(planId = 2)!!
        assertEquals("MEDICION", entidad.tipo)
        assertNull(entidad.categoria) // columna de rutina: vacía en una medición

        assertEquals(medicion, entidad.aModelo(emptyList()))
    }

    @Test
    fun seguimiento_idaYVuelta_quedaIgual() {
        val escala = HabitoSeguimiento(
            id = 202,
            titulo = "Dolor",
            descripcion = "",
            fechaInicio = inicio,
            programacion = Programacion(horas = listOf(LocalTime.of(21, 0))),
            pregunta = "¿Cuánto dolor hay? (0 a 10)",
            formato = FormatoEntrada.ESCALA,
            escalaMin = 0,
            escalaMax = 10
        )
        val siNo = escala.copy(id = 204, formato = FormatoEntrada.SI_NO, escalaMin = null, escalaMax = null)

        assertEquals(escala, escala.aEntidad(planId = 2)!!.aModelo(emptyList()))
        assertEquals(siNo, siNo.aEntidad(planId = 2)!!.aModelo(emptyList()))
    }

    @Test
    fun medicamento_noSeGuardaEnLaTablaDelArea2() {
        val medicamento = HabitoMedicamento(
            id = 301,
            titulo = "Losartán 50 mg",
            fechaInicio = inicio,
            programacion = Programacion(horas = listOf(LocalTime.of(8, 0))),
            nombre = "Losartán",
            dosisIndicada = "50 mg",
            cantidadPorToma = 1.0,
            unidad = "tableta",
            colorIdentificacion = "#7E57C2"
        )

        assertNull(medicamento.aEntidad(planId = 1))
    }

    @Test
    fun temaDto_aEntidad_quitaEspaciosDeMas() {
        val tema = TemaDto(
            type = "Topic",
            id = " 327 ",
            title = "Consume suficiente ácido fólico ",
            parentId = "-1",
            translationId = "327"
        )

        val entidad = tema.aEntidad()!!

        assertEquals("327", entidad.id)
        assertEquals("Consume suficiente ácido fólico", entidad.titulo)
    }

    @Test
    fun temaDto_sinTituloOSinId_seDescarta() {
        assertNull(TemaDto("Topic", "25", "   ", "-1", "25").aEntidad())
        assertNull(TemaDto("Topic", null, "Mantenga su corazón sano", "-1", "25").aEntidad())
    }

    @Test
    fun nubeDtoYCuerpoNube_idaYVuelta_rutinaMedicionSeguimiento() {
        val inicio = LocalDate.of(2026, 12, 1)
        val rutina = HabitoRutina(
            id = 101,
            titulo = "Rutina nube",
            descripcion = "Desc",
            fechaInicio = inicio,
            programacion = Programacion(horas = listOf(LocalTime.of(8, 0))),
            categoria = "Bienestar",
            pasos = listOf(PasoRutina(1, "Paso 1"))
        )
        val entidadRutina = rutina.aEntidad(1L)!!
        val cuerpoRutina = entidadRutina.aCuerpoNube(rutina.pasosAEntidades())
        assertEquals(101L, cuerpoRutina.id)
        assertEquals("RUTINA", cuerpoRutina.tipo)
        assertEquals(1, cuerpoRutina.pasos.size)

        val dtoRutina = HabitoNubeDto(
            id = 101,
            planId = 1L,
            tipo = "RUTINA",
            titulo = "Rutina nube",
            descripcion = "Desc",
            fechaInicio = "2026-12-01",
            fechaFin = null,
            activo = 1,
            frecuencia = "DIARIA",
            horas = "08:00",
            diasSemana = "",
            cadaNDias = null,
            categoria = "Bienestar",
            tipoMedicion = null,
            unidad = null,
            minimoValido = null,
            maximoValido = null,
            pregunta = null,
            formato = null,
            escalaMin = null,
            escalaMax = null
        )
        val reconstruido = dtoRutina.aEntidad().aModelo(listOf(com.example.equipo5cuidados.data.local.entity.PasoRutinaEntity(101L, 1, "Paso 1")))
        assertEquals(rutina, reconstruido)
    }
}
