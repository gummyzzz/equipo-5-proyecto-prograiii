package com.example.equipo5cuidados.ui.habitos

import com.example.equipo5cuidados.model.Frecuencia
import com.example.equipo5cuidados.model.HabitoMedicion
import com.example.equipo5cuidados.model.Recomendacion
import com.example.equipo5cuidados.model.TipoHabito
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Pruebas de [datosDesdeRecomendacion]: el formulario que se abre al tocar
 * "Agregar a mi plan" en una recomendación.
 */
class DatosDesdeRecomendacionTest {

    private val recomendacion = Recomendacion("25", "Mantenga su corazón sano")
    private val hoy = LocalDate.of(2026, 12, 7)

    @Test
    fun datosDesdeRecomendacion_llenaUnaRutinaDiariaALas9() {
        val datos = datosDesdeRecomendacion(recomendacion)

        assertEquals(TipoHabito.RUTINA, datos.tipo)
        assertEquals("Mantenga su corazón sano", datos.titulo)
        assertEquals("Recomendación", datos.categoria)
        assertEquals("09:00", datos.horas)
        assertEquals(Frecuencia.DIARIA, datos.frecuencia)
        assertEquals("Recomendación de salud (MyHealthfinder)", datos.descripcion)

        // Tal como llega, ya se puede guardar sin errores.
        val validacion = construirHabito(datos, id = 1L, hoy = hoy)
        assertTrue("Errores: ${validacion.errores}", validacion.errores.isEmpty())
    }

    @Test
    fun datosDesdeRecomendacion_cambiadoAMedicion_seConstruyeSinErrores() {
        // El cuidador cambia el tipo a Medición y completa sus campos.
        val datos = datosDesdeRecomendacion(recomendacion).copy(
            tipo = TipoHabito.MEDICION,
            tipoMedicion = "Presión sistólica",
            unidad = "mmHg",
            minimoValido = "60",
            maximoValido = "250"
        )

        val validacion = construirHabito(datos, id = 2L, hoy = hoy)

        assertTrue("Errores: ${validacion.errores}", validacion.errores.isEmpty())
        val habito = validacion.habito
        assertTrue(habito is HabitoMedicion)
        habito as HabitoMedicion
        assertEquals("Mantenga su corazón sano", habito.titulo)
        assertEquals("mmHg", habito.unidad)
        assertEquals(60.0, habito.minimoValido, 0.0)
        assertEquals(250.0, habito.maximoValido, 0.0)
    }
}
